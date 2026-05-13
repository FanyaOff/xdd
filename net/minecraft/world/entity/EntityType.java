package net.minecraft.world.entity;

import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.DependantName;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.ProblemReporter;
import net.minecraft.util.Util;
import net.minecraft.util.datafix.fixes.References;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureElement;
import net.minecraft.world.flag.FeatureFlag;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.pathfinder.NodeEvaluator;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.slf4j.Logger;

public class EntityType<T extends Entity> implements EntityTypeTest<Entity, T>, FeatureElement {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  private final Holder.Reference<EntityType<?>> builtInRegistryHolder = BuiltInRegistries.ENTITY_TYPE.createIntrusiveHolder(this);
  
  public static final Codec<EntityType<?>> CODEC = BuiltInRegistries.ENTITY_TYPE.byNameCodec();
  
  public static final StreamCodec<RegistryFriendlyByteBuf, EntityType<?>> STREAM_CODEC = ByteBufCodecs.registry(Registries.ENTITY_TYPE);
  
  private final EntityFactory<T> factory;
  
  private final MobCategory category;
  
  private final TagKey<Block> immuneTo;
  
  private final boolean serialize;
  
  private final boolean summon;
  
  private final boolean fireImmune;
  
  private final boolean canSpawnFarFromPlayer;
  
  private final int clientTrackingRange;
  
  private final int updateInterval;
  
  private final String descriptionId;
  
  private Component description;
  
  private final Optional<ResourceKey<LootTable>> lootTable;
  
  private final EntityDimensions dimensions;
  
  private final float spawnDimensionsScale;
  
  private final FeatureFlagSet requiredFeatures;
  
  private final boolean allowedInPeaceful;
  
  public static Identifier getKey(EntityType<?> type) {
    return BuiltInRegistries.ENTITY_TYPE.getKey(type);
  }
  
  public EntityType(EntityFactory<T> factory, MobCategory category, boolean serialize, boolean summon, boolean fireImmune, boolean canSpawnFarFromPlayer, TagKey<Block> immuneTo, EntityDimensions dimensions, float spawnDimensionsScale, int clientTrackingRange, int updateInterval, String descriptionId, Optional<ResourceKey<LootTable>> lootTable, FeatureFlagSet requiredFeatures, boolean allowedInPeaceful) {
    this.factory = factory;
    this.category = category;
    this.canSpawnFarFromPlayer = canSpawnFarFromPlayer;
    this.serialize = serialize;
    this.summon = summon;
    this.fireImmune = fireImmune;
    this.immuneTo = immuneTo;
    this.dimensions = dimensions;
    this.spawnDimensionsScale = spawnDimensionsScale;
    this.clientTrackingRange = clientTrackingRange;
    this.updateInterval = updateInterval;
    this.descriptionId = descriptionId;
    this.lootTable = lootTable;
    this.requiredFeatures = requiredFeatures;
    this.allowedInPeaceful = allowedInPeaceful;
  }
  
  public T spawn(ServerLevel level, ItemStack itemStack, LivingEntity user, BlockPos spawnPos, EntitySpawnReason spawnReason, boolean tryMoveDown, boolean movedUp) {
    Consumer<T> postSpawnConfig;
    if (itemStack != null) {
      postSpawnConfig = createDefaultStackConfig(level, itemStack, user);
    } else {
      postSpawnConfig = (entity -> {
        
        });
    } 
    return spawn(level, postSpawnConfig, spawnPos, spawnReason, tryMoveDown, movedUp);
  }
  
  public static <T extends Entity> Consumer<T> createDefaultStackConfig(Level level, ItemStack itemStack, LivingEntity user) {
    return appendDefaultStackConfig(entity -> {
        
        }, level, itemStack, user);
  }
  
  public static <T extends Entity> Consumer<T> appendDefaultStackConfig(Consumer<T> initialConfig, Level level, ItemStack itemStack, LivingEntity user) {
    return appendCustomEntityStackConfig(appendComponentsConfig(initialConfig, itemStack), level, itemStack, user);
  }
  
  public static <T extends Entity> Consumer<T> appendComponentsConfig(Consumer<T> initialConfig, ItemStack itemStack) {
    return initialConfig.andThen(entity -> entity.applyComponentsFromItemStack(itemStack));
  }
  
  public static <T extends Entity> Consumer<T> appendCustomEntityStackConfig(Consumer<T> initialConfig, Level level, ItemStack itemStack, LivingEntity user) {
    TypedEntityData<EntityType<?>> entityData = itemStack.<TypedEntityData<EntityType<?>>>get(DataComponents.ENTITY_DATA);
    if (entityData != null)
      return initialConfig.andThen(entity -> updateCustomEntityTag(level, user, entity, entityData)); 
    return initialConfig;
  }
  
  public T spawn(ServerLevel level, BlockPos spawnPos, EntitySpawnReason spawnReason) {
    return spawn(level, null, spawnPos, spawnReason, false, false);
  }
  
  public T spawn(ServerLevel level, Consumer<T> postSpawnConfig, BlockPos spawnPos, EntitySpawnReason spawnReason, boolean tryMoveDown, boolean movedUp) {
    T entity = create(level, postSpawnConfig, spawnPos, spawnReason, tryMoveDown, movedUp);
    if (entity != null) {
      level.addFreshEntityWithPassengers(entity);
      if (entity instanceof Mob) {
        Mob mob = (Mob)entity;
        mob.playAmbientSound();
      } 
    } 
    return entity;
  }
  
  public T create(ServerLevel level, Consumer<T> postSpawnConfig, BlockPos spawnPos, EntitySpawnReason spawnReason, boolean tryMoveDown, boolean movedUp) {
    double yOff;
    T entity = create(level, spawnReason);
    if (entity == null)
      return null; 
    if (tryMoveDown) {
      entity.setPos((double)spawnPos.getX() + 0.5D, (double)(spawnPos.getY() + 1), (double)spawnPos.getZ() + 0.5D);
      yOff = getYOffset(level, spawnPos, movedUp, entity.getBoundingBox());
    } else {
      yOff = 0.0D;
    } 
    entity.snapTo((double)spawnPos.getX() + 0.5D, (double)spawnPos.getY() + yOff, (double)spawnPos.getZ() + 0.5D, Mth.wrapDegrees(level.getRandom().nextFloat() * 360.0F), 0.0F);
    if (entity instanceof Mob) {
      Mob mob = (Mob)entity;
      mob.yHeadRot = mob.getYRot();
      mob.yBodyRot = mob.getYRot();
      mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), spawnReason, null);
    } 
    if (postSpawnConfig != null)
      postSpawnConfig.accept(entity); 
    return entity;
  }
  
  protected static double getYOffset(LevelReader level, BlockPos spawnPos, boolean movedUp, AABB entityBox) {
    AABB aabb = new AABB(spawnPos);
    if (movedUp)
      aabb = aabb.expandTowards(0.0D, -1.0D, 0.0D); 
    Iterable<VoxelShape> shapes = level.getCollisions(null, aabb);
    return 1.0D + Shapes.collide(Direction.Axis.Y, entityBox, shapes, movedUp ? -2.0D : -1.0D);
  }
  
  public static void updateCustomEntityTag(Level level, LivingEntity user, Entity entity, TypedEntityData<EntityType<?>> entityData) {
    MinecraftServer server = level.getServer();
    if (server == null || entity == null)
      return; 
    if (entity.getType() != entityData.type())
      return; 
    if (!level.isClientSide() && entity.getType().onlyOpCanSetNbt())
      if (user instanceof Player) {
        Player player = (Player)user;
        if (!server.getPlayerList().isOp(player.nameAndId()))
          return; 
      } else {
        return;
      }  
    entityData.loadInto(entity);
  }
  
  public boolean canSerialize() {
    return this.serialize;
  }
  
  public boolean canSummon() {
    return this.summon;
  }
  
  public boolean fireImmune() {
    return this.fireImmune;
  }
  
  public boolean canSpawnFarFromPlayer() {
    return this.canSpawnFarFromPlayer;
  }
  
  public MobCategory getCategory() {
    return this.category;
  }
  
  public String getDescriptionId() {
    return this.descriptionId;
  }
  
  public Component getDescription() {
    if (this.description == null)
      this.description = Component.translatable(getDescriptionId()); 
    return this.description;
  }
  
  public String toString() {
    return getDescriptionId();
  }
  
  public String toShortString() {
    int dot = getDescriptionId().lastIndexOf('.');
    return (dot == -1) ? getDescriptionId() : getDescriptionId().substring(dot + 1);
  }
  
  public Optional<ResourceKey<LootTable>> getDefaultLootTable() {
    return this.lootTable;
  }
  
  public float getWidth() {
    return this.dimensions.width();
  }
  
  public float getHeight() {
    return this.dimensions.height();
  }
  
  public FeatureFlagSet requiredFeatures() {
    return this.requiredFeatures;
  }
  
  public boolean canSpawn(Level level) {
    if (!isEnabled(level.enabledFeatures()))
      return false; 
    if (!isAllowedInPeaceful() && level.getDifficulty() == Difficulty.PEACEFUL)
      return false; 
    return true;
  }
  
  public T create(Level level, EntitySpawnReason reason) {
    if (!canSpawn(level))
      return null; 
    return this.factory.create(this, level);
  }
  
  public static Optional<Entity> create(ValueInput input, Level level, EntitySpawnReason reason) {
    return Util.ifElse(by(input).map(type -> type.create(level, reason)), entity -> 
        entity.load(input), () -> 
        LOGGER.warn("Skipping Entity with id {}", input.getStringOr("id", "[invalid]")));
  }
  
  public static Optional<Entity> create(EntityType<?> type, ValueInput input, Level level, EntitySpawnReason reason) {
    Optional<Entity> entity = Optional.ofNullable((Entity)type.create(level, reason));
    entity.ifPresent(e -> e.load(input));
    return entity;
  }
  
  public AABB getSpawnAABB(double x, double y, double z) {
    float halfWidth = this.spawnDimensionsScale * getWidth() / 2.0F;
    float height = this.spawnDimensionsScale * getHeight();
    return new AABB(x - (double)halfWidth, y, z - (double)halfWidth, x + (double)halfWidth, y + (double)height, z + (double)halfWidth);
  }
  
  public boolean isBlockDangerous(BlockState state) {
    if (state.is(this.immuneTo))
      return false; 
    if (!this.fireImmune && NodeEvaluator.isBurningBlock(state))
      return true; 
    return (state.is(Blocks.WITHER_ROSE) || state.is(Blocks.SWEET_BERRY_BUSH) || state.is(Blocks.CACTUS) || state.is(Blocks.POWDER_SNOW));
  }
  
  public EntityDimensions getDimensions() {
    return this.dimensions;
  }
  
  public static Optional<EntityType<?>> by(ValueInput input) {
    return input.read("id", CODEC);
  }
  
  public static Entity loadEntityRecursive(CompoundTag tag, Level level, EntitySpawnReason reason, EntityProcessor postLoad) {
    try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(LOGGER)) {
      return loadEntityRecursive(TagValueInput.create(reporter, level.registryAccess(), tag), level, reason, postLoad);
    } 
  }
  
  public static Entity loadEntityRecursive(EntityType<?> type, CompoundTag tag, Level level, EntitySpawnReason reason, EntityProcessor postLoad) {
    try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(LOGGER)) {
      return loadEntityRecursive(type, TagValueInput.create(reporter, level.registryAccess(), tag), level, reason, postLoad);
    } 
  }
  
  public static Entity loadEntityRecursive(ValueInput input, Level level, EntitySpawnReason reason, EntityProcessor postLoad) {
    Objects.requireNonNull(postLoad);
    return loadStaticEntity(input, level, reason).map(postLoad::process)
      .map(entity -> loadPassengersRecursive(entity, input, level, reason, postLoad))
      .orElse(null);
  }
  
  public static Entity loadEntityRecursive(EntityType<?> type, ValueInput input, Level level, EntitySpawnReason reason, EntityProcessor postLoad) {
    Objects.requireNonNull(postLoad);
    return loadStaticEntity(type, input, level, reason).map(postLoad::process)
      .map(entity -> loadPassengersRecursive(entity, input, level, reason, postLoad))
      .orElse(null);
  }
  
  private static Entity loadPassengersRecursive(Entity entity, ValueInput input, Level level, EntitySpawnReason reason, EntityProcessor postLoad) {
    for (ValueInput passengerTag : (Iterable<ValueInput>)input.childrenListOrEmpty("Passengers")) {
      Entity passenger = loadEntityRecursive(passengerTag, level, reason, postLoad);
      if (passenger != null)
        passenger.startRiding(entity, true, false); 
    } 
    return entity;
  }
  
  public static Stream<Entity> loadEntitiesRecursive(ValueInput.ValueInputList entities, Level level, EntitySpawnReason reason) {
    return entities.stream()
      .mapMulti((tag, output) -> 
        loadEntityRecursive(tag, level, reason, entity -> {
            output.accept(entity);
            return entity;
          }));
  }
  
  private static Optional<Entity> loadStaticEntity(ValueInput input, Level level, EntitySpawnReason reason) {
    try {
      return create(input, level, reason);
    } catch (RuntimeException e) {
      LOGGER.warn("Exception loading entity: ", (Throwable)e);
      return Optional.empty();
    } 
  }
  
  private static Optional<Entity> loadStaticEntity(EntityType<?> type, ValueInput input, Level level, EntitySpawnReason reason) {
    try {
      return create(type, input, level, reason);
    } catch (RuntimeException e) {
      LOGGER.warn("Exception loading entity: ", (Throwable)e);
      return Optional.empty();
    } 
  }
  
  public int clientTrackingRange() {
    return this.clientTrackingRange;
  }
  
  public int updateInterval() {
    return this.updateInterval;
  }
  
  public boolean trackDeltas() {
    return (this != EntityTypes.PLAYER && this != EntityTypes.LLAMA_SPIT && this != EntityTypes.WITHER && this != EntityTypes.BAT && this != EntityTypes.ITEM_FRAME && this != EntityTypes.GLOW_ITEM_FRAME && this != EntityTypes.LEASH_KNOT && this != EntityTypes.PAINTING && this != EntityTypes.END_CRYSTAL && this != EntityTypes.EVOKER_FANGS);
  }
  
  public T tryCast(Entity entity) {
    return (entity.getType() == this) ? (T)entity : null;
  }
  
  public Class<? extends Entity> getBaseClass() {
    return Entity.class;
  }
  
  @Deprecated
  public Holder.Reference<EntityType<?>> builtInRegistryHolder() {
    return this.builtInRegistryHolder;
  }
  
  public boolean isAllowedInPeaceful() {
    return this.allowedInPeaceful;
  }
  
  @FunctionalInterface
  public static interface EntityFactory<T extends Entity> {
    T create(EntityType<T> param1EntityType, Level param1Level);
  }
  
  public static class Builder<T extends Entity> {
    private final EntityType.EntityFactory<T> factory;
    
    private final MobCategory category;
    
    private TagKey<Block> immuneTo = BlockTags.DEFAULT_IMMUNE_TO;
    
    private boolean serialize = true;
    
    private boolean summon = true;
    
    private boolean fireImmune;
    
    private boolean canSpawnFarFromPlayer;
    
    private int clientTrackingRange = 5;
    
    private int updateInterval = 3;
    
    private EntityDimensions dimensions = EntityDimensions.scalable(0.6F, 1.8F);
    
    private float spawnDimensionsScale = 1.0F;
    
    private EntityAttachments.Builder attachments = EntityAttachments.builder();
    
    private FeatureFlagSet requiredFeatures = FeatureFlags.VANILLA_SET;
    
    private DependantName<EntityType<?>, Optional<ResourceKey<LootTable>>> lootTable;
    
    private final DependantName<EntityType<?>, String> descriptionId;
    
    private boolean allowedInPeaceful;
    
    private Builder(EntityType.EntityFactory<T> factory, MobCategory category) {
      this.lootTable = (id -> Optional.of(ResourceKey.create(Registries.LOOT_TABLE, id.identifier().withPrefix("entities/"))));
      this.descriptionId = (id -> Util.makeDescriptionId("entity", id.identifier()));
      this.allowedInPeaceful = true;
      this.factory = factory;
      this.category = category;
      this.canSpawnFarFromPlayer = (category == MobCategory.CREATURE || category == MobCategory.MISC);
    }
    
    public static <T extends Entity> Builder<T> of(EntityType.EntityFactory<T> factory, MobCategory category) {
      return new Builder<>(factory, category);
    }
    
    public static <T extends Entity> Builder<T> createNothing(MobCategory category) {
      return new Builder<>((t, l) -> null, category);
    }
    
    public Builder<T> sized(float width, float height) {
      this.dimensions = EntityDimensions.scalable(width, height);
      return this;
    }
    
    public Builder<T> spawnDimensionsScale(float scale) {
      this.spawnDimensionsScale = scale;
      return this;
    }
    
    public Builder<T> eyeHeight(float eyeHeight) {
      this.dimensions = this.dimensions.withEyeHeight(eyeHeight);
      return this;
    }
    
    public Builder<T> passengerAttachments(float... offsetYs) {
      for (float offsetY : offsetYs)
        this.attachments = this.attachments.attach(EntityAttachment.PASSENGER, 0.0F, offsetY, 0.0F); 
      return this;
    }
    
    public Builder<T> passengerAttachments(Vec3... points) {
      for (Vec3 point : points)
        this.attachments = this.attachments.attach(EntityAttachment.PASSENGER, point); 
      return this;
    }
    
    public Builder<T> vehicleAttachment(Vec3 point) {
      return attach(EntityAttachment.VEHICLE, point);
    }
    
    public Builder<T> ridingOffset(float ridingOffset) {
      return attach(EntityAttachment.VEHICLE, 0.0F, -ridingOffset, 0.0F);
    }
    
    public Builder<T> nameTagOffset(float nameTagOffset) {
      return attach(EntityAttachment.NAME_TAG, 0.0F, nameTagOffset, 0.0F);
    }
    
    public Builder<T> attach(EntityAttachment attachment, float x, float y, float z) {
      this.attachments = this.attachments.attach(attachment, x, y, z);
      return this;
    }
    
    public Builder<T> attach(EntityAttachment attachment, Vec3 point) {
      this.attachments = this.attachments.attach(attachment, point);
      return this;
    }
    
    public Builder<T> noSummon() {
      this.summon = false;
      return this;
    }
    
    public Builder<T> noSave() {
      this.serialize = false;
      return this;
    }
    
    public Builder<T> fireImmune() {
      this.fireImmune = true;
      return this;
    }
    
    public Builder<T> immuneTo(TagKey<Block> tag) {
      this.immuneTo = tag;
      return this;
    }
    
    public Builder<T> canSpawnFarFromPlayer() {
      this.canSpawnFarFromPlayer = true;
      return this;
    }
    
    public Builder<T> clientTrackingRange(int clientChunkRange) {
      this.clientTrackingRange = clientChunkRange;
      return this;
    }
    
    public Builder<T> updateInterval(int updateInterval) {
      this.updateInterval = updateInterval;
      return this;
    }
    
    public Builder<T> requiredFeatures(FeatureFlag... flags) {
      this.requiredFeatures = FeatureFlags.REGISTRY.subset(flags);
      return this;
    }
    
    public Builder<T> noLootTable() {
      this.lootTable = DependantName.fixed(Optional.empty());
      return this;
    }
    
    public Builder<T> notInPeaceful() {
      this.allowedInPeaceful = false;
      return this;
    }
    
    public EntityType<T> build(ResourceKey<EntityType<?>> name) {
      if (this.serialize)
        Util.fetchChoiceType(References.ENTITY_TREE, name.identifier().toString()); 
      return new EntityType<>(this.factory, this.category, this.serialize, this.summon, this.fireImmune, this.canSpawnFarFromPlayer, this.immuneTo, this.dimensions.withAttachments(this.attachments), this.spawnDimensionsScale, this.clientTrackingRange, this.updateInterval, this.descriptionId.get(name), this.lootTable.get(name), this.requiredFeatures, this.allowedInPeaceful);
    }
  }
  
  public boolean onlyOpCanSetNbt() {
    return EntityTypes.OP_ONLY_CUSTOM_DATA.contains(this);
  }
}
