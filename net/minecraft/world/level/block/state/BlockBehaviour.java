package net.minecraft.world.level.block.state;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.TypedInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.DependantName;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.flag.FeatureElement;
import net.minecraft.world.flag.FeatureFlag;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.SupportType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public abstract class BlockBehaviour implements FeatureElement {
  protected static final Direction[] UPDATE_SHAPE_ORDER = new Direction[] { Direction.WEST, Direction.EAST, Direction.NORTH, Direction.SOUTH, Direction.DOWN, Direction.UP };
  
  protected final boolean hasCollision;
  
  protected final float explosionResistance;
  
  protected final boolean isRandomlyTicking;
  
  protected final SoundType soundType;
  
  protected final float friction;
  
  protected final float speedFactor;
  
  protected final float jumpFactor;
  
  protected final float bounceRestitution;
  
  protected final boolean dynamicShape;
  
  protected final FeatureFlagSet requiredFeatures;
  
  protected final Properties properties;
  
  protected final Optional<ResourceKey<LootTable>> drops;
  
  protected final String descriptionId;
  
  public BlockBehaviour(Properties properties) {
    this.hasCollision = properties.hasCollision;
    this.drops = properties.effectiveDrops();
    this.descriptionId = properties.effectiveDescriptionId();
    this.explosionResistance = properties.explosionResistance;
    this.isRandomlyTicking = properties.isRandomlyTicking;
    this.soundType = properties.soundType;
    this.friction = properties.friction;
    this.speedFactor = properties.speedFactor;
    this.jumpFactor = properties.jumpFactor;
    this.bounceRestitution = properties.bounceRestitution;
    this.dynamicShape = properties.dynamicShape;
    this.requiredFeatures = properties.requiredFeatures;
    this.properties = properties;
  }
  
  public Properties properties() {
    return this.properties;
  }
  
  protected static <B extends Block> RecordCodecBuilder<B, Properties> propertiesCodec() {
    return Properties.CODEC.fieldOf("properties").forGetter(BlockBehaviour::properties);
  }
  
  public static <B extends Block> MapCodec<B> simpleCodec(Function<Properties, B> constructor) {
    return RecordCodecBuilder.mapCodec(i -> i.group((App)propertiesCodec()).apply((Applicative)i, constructor));
  }
  
  protected void updateIndirectNeighbourShapes(BlockState state, LevelAccessor level, BlockPos pos, int updateFlags, int updateLimit) {}
  
  protected boolean isPathfindable(BlockState state, PathComputationType type) {
    switch (type) {
      case LAND:
        return !state.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
      case WATER:
      
      case AIR:
        return !state.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
      default:
        break;
    } 
    return false;
  }
  
  protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
    return state;
  }
  
  protected boolean skipRendering(BlockState state, BlockState neighborState, Direction direction) {
    return false;
  }
  
  protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, Orientation orientation, boolean movedByPiston) {}
  
  protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {}
  
  protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {}
  
  protected void onExplosionHit(BlockState state, ServerLevel level, BlockPos pos, Explosion explosion, BiConsumer<ItemStack, BlockPos> onHit) {
    if (state.isAir() || explosion.getBlockInteraction() == Explosion.BlockInteraction.TRIGGER_BLOCK)
      return; 
    Block block = state.getBlock();
    boolean doDropExperienceHack = explosion.getIndirectSourceEntity() instanceof Player;
    if (block.dropFromExplosion(explosion)) {
      BlockEntity blockEntity = state.hasBlockEntity() ? level.getBlockEntity(pos) : null;
      LootParams.Builder params = new LootParams.Builder(level)
        .<Vec3>withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos))
        .<ItemInstance>withParameter(LootContextParams.TOOL, ItemStack.EMPTY)
        .<BlockEntity>withOptionalParameter(LootContextParams.BLOCK_ENTITY, blockEntity)
        .withOptionalParameter(LootContextParams.THIS_ENTITY, explosion.getDirectSourceEntity());
      if (explosion.getBlockInteraction() == Explosion.BlockInteraction.DESTROY_WITH_DECAY)
        params.withParameter(LootContextParams.EXPLOSION_RADIUS, Float.valueOf(explosion.radius())); 
      state.spawnAfterBreak(level, pos, ItemStack.EMPTY, doDropExperienceHack);
      state.getDrops(params).forEach(stack -> onHit.accept(stack, pos));
    } 
    level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
    block.wasExploded(level, pos, explosion);
  }
  
  protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
    return InteractionResult.PASS;
  }
  
  protected InteractionResult useItemOn(ItemStack itemStack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
    return InteractionResult.TRY_WITH_EMPTY_HAND;
  }
  
  protected boolean triggerEvent(BlockState state, Level level, BlockPos pos, int b0, int b1) {
    return false;
  }
  
  protected RenderShape getRenderShape(BlockState state) {
    return RenderShape.MODEL;
  }
  
  protected boolean useShapeForLightOcclusion(BlockState state) {
    return false;
  }
  
  protected FluidState getFluidState(BlockState state) {
    return Fluids.EMPTY.defaultFluidState();
  }
  
  protected boolean hasAnalogOutputSignal(BlockState state) {
    return false;
  }
  
  protected float getMaxHorizontalOffset() {
    return 0.25F;
  }
  
  protected float getMaxVerticalOffset() {
    return 0.2F;
  }
  
  public FeatureFlagSet requiredFeatures() {
    return this.requiredFeatures;
  }
  
  protected boolean shouldChangedStateKeepBlockEntity(BlockState oldState) {
    return false;
  }
  
  protected BlockState rotate(BlockState state, Rotation rotation) {
    return state;
  }
  
  protected BlockState mirror(BlockState state, Mirror mirror) {
    return state;
  }
  
  protected boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
    return (state.canBeReplaced() && (context.getItemInHand().isEmpty() || !context.getItemInHand().is(asItem())));
  }
  
  protected boolean canBeReplaced(BlockState state, Fluid fluid) {
    return (state.canBeReplaced() || !state.isSolid());
  }
  
  protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
    if (this.drops.isEmpty())
      return Collections.emptyList(); 
    LootParams lootParams = params.<BlockState>withParameter(LootContextParams.BLOCK_STATE, state).create(LootContextParamSets.BLOCK);
    ServerLevel level = lootParams.getLevel();
    LootTable table = level.getServer().reloadableRegistries().getLootTable(this.drops.get());
    return (List<ItemStack>)table.getRandomItems(lootParams);
  }
  
  protected long getSeed(BlockState state, BlockPos pos) {
    return Mth.getSeed(pos);
  }
  
  protected VoxelShape getOcclusionShape(BlockState state) {
    return state.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
  }
  
  protected VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) {
    return getCollisionShape(state, level, pos, CollisionContext.empty());
  }
  
  protected VoxelShape getInteractionShape(BlockState state, BlockGetter level, BlockPos pos) {
    return Shapes.empty();
  }
  
  protected int getLightDampening(BlockState state) {
    if (state.isSolidRender())
      return 15; 
    return state.propagatesSkylightDown() ? 0 : 1;
  }
  
  protected MenuProvider getMenuProvider(BlockState state, Level level, BlockPos pos) {
    return null;
  }
  
  protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
    return true;
  }
  
  protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
    return state.isCollisionShapeFullBlock(level, pos) ? 0.2F : 1.0F;
  }
  
  protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
    return 0;
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return Shapes.block();
  }
  
  protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return this.hasCollision ? state.getShape(level, pos) : Shapes.empty();
  }
  
  protected VoxelShape getEntityInsideCollisionShape(BlockState state, BlockGetter level, BlockPos pos, Entity entity) {
    return Shapes.block();
  }
  
  protected boolean isCollisionShapeFullBlock(BlockState state, BlockGetter level, BlockPos pos) {
    return Block.isShapeFullBlock(state.getCollisionShape(level, pos));
  }
  
  protected VoxelShape getVisualShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return getCollisionShape(state, level, pos, context);
  }
  
  protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {}
  
  protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {}
  
  protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
    float destroySpeed = state.getDestroySpeed(level, pos);
    if (destroySpeed == -1.0F)
      return 0.0F; 
    int modifier = player.hasCorrectToolForDrops(state) ? 30 : 100;
    return player.getDestroySpeed(state) / destroySpeed / (float)modifier;
  }
  
  protected void spawnAfterBreak(BlockState state, ServerLevel level, BlockPos pos, ItemStack tool, boolean dropExperience) {}
  
  protected void attack(BlockState state, Level level, BlockPos pos, Player player) {}
  
  protected boolean isSignalSource(BlockState state) {
    return false;
  }
  
  protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
    return ownSignal(state, level, pos);
  }
  
  protected int ownSignal(BlockState state, BlockGetter level, BlockPos pos) {
    return 0;
  }
  
  protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effectApplier, boolean isPrecise) {}
  
  protected int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
    return 0;
  }
  
  public final Optional<ResourceKey<LootTable>> getLootTable() {
    return this.drops;
  }
  
  public final String getDescriptionId() {
    return this.descriptionId;
  }
  
  protected void onProjectileHit(Level level, BlockState state, BlockHitResult blockHit, Projectile projectile) {}
  
  protected boolean propagatesSkylightDown(BlockState state) {
    return (!Block.isShapeFullBlock(state.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO)) && state.getFluidState().isEmpty());
  }
  
  protected boolean isRandomlyTicking(BlockState state) {
    return this.isRandomlyTicking;
  }
  
  protected SoundType getSoundType(BlockState state) {
    return this.soundType;
  }
  
  protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
    return new ItemStack(asItem());
  }
  
  public enum OffsetType {
    NONE, XZ, XYZ;
  }
  
  public MapColor defaultMapColor() {
    return this.properties.mapColor.apply(asBlock().defaultBlockState());
  }
  
  public float defaultDestroyTime() {
    return this.properties.destroyTime;
  }
  
  protected abstract MapCodec<? extends Block> codec();
  
  public abstract Item asItem();
  
  protected abstract Block asBlock();
  
  public static class Properties {
    public static final Codec<Properties> CODEC = MapCodec.unitCodec(() -> of());
    
    private Function<BlockState, MapColor> mapColor = state -> MapColor.NONE;
    
    private boolean hasCollision = true;
    
    private SoundType soundType = SoundType.STONE;
    
    private ToIntFunction<BlockState> lightEmission = state -> 0;
    
    private float explosionResistance;
    
    private float destroyTime;
    
    private boolean requiresCorrectToolForDrops;
    
    private boolean isRandomlyTicking;
    
    private float friction = 0.6F;
    
    private float speedFactor = 1.0F;
    
    private float jumpFactor = 1.0F;
    
    private float bounceRestitution;
    
    private ResourceKey<Block> id;
    
    private DependantName<Block, Optional<ResourceKey<LootTable>>> drops;
    
    private DependantName<Block, String> descriptionId;
    
    private boolean canOcclude;
    
    private boolean isAir;
    
    private boolean ignitedByLava;
    
    @Deprecated
    private boolean liquid;
    
    @Deprecated
    private boolean forceSolidOff;
    
    private boolean forceSolidOn;
    
    private PushReaction pushReaction;
    
    private boolean spawnTerrainParticles;
    
    private NoteBlockInstrument instrument;
    
    private boolean replaceable;
    
    private BlockBehaviour.StateArgumentPredicate<EntityType<?>> isValidSpawn;
    
    private BlockBehaviour.StatePredicate isRedstoneConductor;
    
    private BlockBehaviour.StatePredicate isSuffocating;
    
    private BlockBehaviour.StatePredicate isViewBlocking;
    
    private BlockBehaviour.PostProcess postProcess;
    
    private Predicate<BlockState> emissiveRendering;
    
    private boolean dynamicShape;
    
    private FeatureFlagSet requiredFeatures;
    
    private BlockBehaviour.OffsetFunction offsetFunction;
    
    private Properties() {
      this.drops = (id -> Optional.of(ResourceKey.create(Registries.LOOT_TABLE, id.identifier().withPrefix("blocks/"))));
      this.descriptionId = (id -> Util.makeDescriptionId("block", id.identifier()));
      this.canOcclude = true;
      this.pushReaction = PushReaction.NORMAL;
      this.spawnTerrainParticles = true;
      this.instrument = NoteBlockInstrument.HARP;
      this.isValidSpawn = ((state, level, pos, entityType) -> 
        (state.isFaceSturdy(level, pos, Direction.UP) && state.getLightEmission() < 14));
      this.isRedstoneConductor = BlockBehaviour.BlockStateBase::isCollisionShapeFullBlock;
      this.isSuffocating = ((state, level, pos) -> 
        (state.blocksMotion() && state.isCollisionShapeFullBlock(level, pos)));
      this.isViewBlocking = this.isSuffocating;
      this.postProcess = ((state, level, pos) -> null);
      this.emissiveRendering = (param1BlockState -> false);
      this.requiredFeatures = FeatureFlags.VANILLA_SET;
    }
    
    public static Properties of() {
      return new Properties();
    }
    
    public static Properties ofFullCopy(BlockBehaviour block) {
      Properties copyTo = ofLegacyCopy(block);
      Properties copyFrom = block.properties;
      copyTo.jumpFactor = copyFrom.jumpFactor;
      copyTo.isRedstoneConductor = copyFrom.isRedstoneConductor;
      copyTo.isValidSpawn = copyFrom.isValidSpawn;
      copyTo.postProcess = copyFrom.postProcess;
      copyTo.isSuffocating = copyFrom.isSuffocating;
      copyTo.isViewBlocking = copyFrom.isViewBlocking;
      copyTo.drops = copyFrom.drops;
      copyTo.descriptionId = copyFrom.descriptionId;
      return copyTo;
    }
    
    @Deprecated
    public static Properties ofLegacyCopy(BlockBehaviour block) {
      Properties copyTo = new Properties();
      Properties copyFrom = block.properties;
      copyTo.destroyTime = copyFrom.destroyTime;
      copyTo.explosionResistance = copyFrom.explosionResistance;
      copyTo.hasCollision = copyFrom.hasCollision;
      copyTo.isRandomlyTicking = copyFrom.isRandomlyTicking;
      copyTo.lightEmission = copyFrom.lightEmission;
      copyTo.mapColor = copyFrom.mapColor;
      copyTo.soundType = copyFrom.soundType;
      copyTo.friction = copyFrom.friction;
      copyTo.speedFactor = copyFrom.speedFactor;
      copyTo.bounceRestitution = copyFrom.bounceRestitution;
      copyTo.dynamicShape = copyFrom.dynamicShape;
      copyTo.canOcclude = copyFrom.canOcclude;
      copyTo.isAir = copyFrom.isAir;
      copyTo.ignitedByLava = copyFrom.ignitedByLava;
      copyTo.liquid = copyFrom.liquid;
      copyTo.forceSolidOff = copyFrom.forceSolidOff;
      copyTo.forceSolidOn = copyFrom.forceSolidOn;
      copyTo.pushReaction = copyFrom.pushReaction;
      copyTo.requiresCorrectToolForDrops = copyFrom.requiresCorrectToolForDrops;
      copyTo.offsetFunction = copyFrom.offsetFunction;
      copyTo.spawnTerrainParticles = copyFrom.spawnTerrainParticles;
      copyTo.requiredFeatures = copyFrom.requiredFeatures;
      copyTo.emissiveRendering = copyFrom.emissiveRendering;
      copyTo.instrument = copyFrom.instrument;
      copyTo.replaceable = copyFrom.replaceable;
      return copyTo;
    }
    
    public Properties mapColor(DyeColor dyeColor) {
      this.mapColor = (state -> dyeColor.getMapColor());
      return this;
    }
    
    public Properties mapColor(MapColor mapColor) {
      this.mapColor = (state -> mapColor);
      return this;
    }
    
    public Properties mapColor(Function<BlockState, MapColor> mapColor) {
      this.mapColor = mapColor;
      return this;
    }
    
    public Properties noCollision() {
      this.hasCollision = false;
      this.canOcclude = false;
      return this;
    }
    
    public Properties noOcclusion() {
      this.canOcclude = false;
      return this;
    }
    
    public Properties friction(float friction) {
      this.friction = friction;
      return this;
    }
    
    public Properties speedFactor(float speedFactor) {
      this.speedFactor = speedFactor;
      return this;
    }
    
    public Properties jumpFactor(float jumpFactor) {
      this.jumpFactor = jumpFactor;
      return this;
    }
    
    public Properties bounceRestitution(float bounceRestitution) {
      this.bounceRestitution = bounceRestitution;
      return this;
    }
    
    public Properties sound(SoundType soundType) {
      this.soundType = soundType;
      return this;
    }
    
    public Properties lightLevel(ToIntFunction<BlockState> lightEmission) {
      this.lightEmission = lightEmission;
      return this;
    }
    
    public Properties strength(float destroyTime, float explosionResistance) {
      return destroyTime(destroyTime).explosionResistance(explosionResistance);
    }
    
    public Properties instabreak() {
      return strength(0.0F);
    }
    
    public Properties strength(float destroyTime) {
      strength(destroyTime, destroyTime);
      return this;
    }
    
    public Properties randomTicks() {
      this.isRandomlyTicking = true;
      return this;
    }
    
    public Properties dynamicShape() {
      this.dynamicShape = true;
      return this;
    }
    
    public Properties noLootTable() {
      this.drops = DependantName.fixed(Optional.empty());
      return this;
    }
    
    public Properties overrideLootTable(Optional<ResourceKey<LootTable>> table) {
      this.drops = DependantName.fixed(table);
      return this;
    }
    
    protected Optional<ResourceKey<LootTable>> effectiveDrops() {
      return this.drops.get(Objects.<ResourceKey<Block>>requireNonNull(this.id, "Block id not set"));
    }
    
    public Properties ignitedByLava() {
      this.ignitedByLava = true;
      return this;
    }
    
    public Properties liquid() {
      this.liquid = true;
      return this;
    }
    
    public Properties forceSolidOn() {
      this.forceSolidOn = true;
      return this;
    }
    
    @Deprecated
    public Properties forceSolidOff() {
      this.forceSolidOff = true;
      return this;
    }
    
    public Properties pushReaction(PushReaction pushReaction) {
      this.pushReaction = pushReaction;
      return this;
    }
    
    public Properties air() {
      this.isAir = true;
      return this;
    }
    
    public Properties isValidSpawn(BlockBehaviour.StateArgumentPredicate<EntityType<?>> isValidSpawn) {
      this.isValidSpawn = isValidSpawn;
      return this;
    }
    
    public Properties isRedstoneConductor(BlockBehaviour.StatePredicate isRedstoneConductor) {
      this.isRedstoneConductor = isRedstoneConductor;
      return this;
    }
    
    public Properties isSuffocating(BlockBehaviour.StatePredicate isSuffocating) {
      this.isSuffocating = isSuffocating;
      return this;
    }
    
    public Properties isViewBlocking(BlockBehaviour.StatePredicate isViewBlocking) {
      this.isViewBlocking = isViewBlocking;
      return this;
    }
    
    public Properties postProcess(BlockBehaviour.PostProcess postProcess) {
      this.postProcess = postProcess;
      return this;
    }
    
    public Properties emissiveRendering(Predicate<BlockState> emissiveRendering) {
      this.emissiveRendering = emissiveRendering;
      return this;
    }
    
    public Properties requiresCorrectToolForDrops() {
      this.requiresCorrectToolForDrops = true;
      return this;
    }
    
    public Properties destroyTime(float destroyTime) {
      this.destroyTime = destroyTime;
      return this;
    }
    
    public Properties explosionResistance(float explosionResistance) {
      this.explosionResistance = Math.max(0.0F, explosionResistance);
      return this;
    }
    
    public Properties offsetType(BlockBehaviour.OffsetType offsetType) {
      switch (offsetType.ordinal()) {
        default:
          throw new MatchException(null, null);
        case 0:
        
        case 2:
        
        case 1:
          break;
      } 
      this.offsetFunction = ((state, pos) -> {
          Block block = state.getBlock();
          long seed = Mth.getSeed(pos.getX(), 0, pos.getZ());
          float maxHorizontalOffset = block.getMaxHorizontalOffset();
          double x = Mth.clamp(((double)((float)(seed & 0xFL) / 15.0F) - 0.5D) * 0.5D, (double)-maxHorizontalOffset, (double)maxHorizontalOffset);
          double z = Mth.clamp(((double)((float)(seed >> 8L & 0xFL) / 15.0F) - 0.5D) * 0.5D, (double)-maxHorizontalOffset, (double)maxHorizontalOffset);
          return new Vec3(x, 0.0D, z);
        });
      return this;
    }
    
    public Properties noTerrainParticles() {
      this.spawnTerrainParticles = false;
      return this;
    }
    
    public Properties requiredFeatures(FeatureFlag... flags) {
      this.requiredFeatures = FeatureFlags.REGISTRY.subset(flags);
      return this;
    }
    
    public Properties instrument(NoteBlockInstrument instrument) {
      this.instrument = instrument;
      return this;
    }
    
    public Properties replaceable() {
      this.replaceable = true;
      return this;
    }
    
    public Properties setId(ResourceKey<Block> id) {
      this.id = id;
      return this;
    }
    
    public Properties overrideDescription(String descriptionId) {
      this.descriptionId = DependantName.fixed(descriptionId);
      return this;
    }
    
    protected String effectiveDescriptionId() {
      return this.descriptionId.get(Objects.<ResourceKey<Block>>requireNonNull(this.id, "Block id not set"));
    }
  }
  
  public static abstract class BlockStateBase extends StateHolder<Block, BlockState> implements TypedInstance<Block> {
    private static final Direction[] DIRECTIONS = Direction.values();
    
    private static final VoxelShape[] EMPTY_OCCLUSION_SHAPES = Util.<VoxelShape[]>make(new VoxelShape[DIRECTIONS.length], s -> Arrays.fill(s, Shapes.empty()));
    
    private static final VoxelShape[] FULL_BLOCK_OCCLUSION_SHAPES = Util.<VoxelShape[]>make(new VoxelShape[DIRECTIONS.length], s -> Arrays.fill(s, Shapes.block()));
    
    private final int lightEmission;
    
    private final boolean useShapeForLightOcclusion;
    
    private final boolean isAir;
    
    private final boolean ignitedByLava;
    
    @Deprecated
    private final boolean liquid;
    
    @Deprecated
    private boolean legacySolid;
    
    private final PushReaction pushReaction;
    
    private final MapColor mapColor;
    
    private final float destroySpeed;
    
    private final boolean requiresCorrectToolForDrops;
    
    private final boolean canOcclude;
    
    private final BlockBehaviour.StatePredicate isRedstoneConductor;
    
    private final BlockBehaviour.StatePredicate isSuffocating;
    
    private final BlockBehaviour.StatePredicate isViewBlocking;
    
    private final BlockBehaviour.PostProcess postProcess;
    
    private final Predicate<BlockState> emissiveRendering;
    
    private final BlockBehaviour.OffsetFunction offsetFunction;
    
    private final boolean spawnTerrainParticles;
    
    private final NoteBlockInstrument instrument;
    
    private final boolean replaceable;
    
    private Cache cache;
    
    private FluidState fluidState = Fluids.EMPTY.defaultFluidState();
    
    private boolean isRandomlyTicking;
    
    private boolean solidRender;
    
    private VoxelShape occlusionShape;
    
    private VoxelShape[] occlusionShapesByFace;
    
    private boolean propagatesSkylightDown;
    
    private int lightDampening;
    
    protected BlockStateBase(Block owner, Property<?>[] propertyKeys, Comparable<?>[] propertyValues) {
      super(owner, propertyKeys, propertyValues);
      BlockBehaviour.Properties properties = owner.properties;
      this.lightEmission = properties.lightEmission.applyAsInt(asState());
      this.useShapeForLightOcclusion = owner.useShapeForLightOcclusion(asState());
      this.isAir = properties.isAir;
      this.ignitedByLava = properties.ignitedByLava;
      this.liquid = properties.liquid;
      this.pushReaction = properties.pushReaction;
      this.mapColor = properties.mapColor.apply(asState());
      this.destroySpeed = properties.destroyTime;
      this.requiresCorrectToolForDrops = properties.requiresCorrectToolForDrops;
      this.canOcclude = properties.canOcclude;
      this.isRedstoneConductor = properties.isRedstoneConductor;
      this.isSuffocating = properties.isSuffocating;
      this.isViewBlocking = properties.isViewBlocking;
      this.postProcess = properties.postProcess;
      this.emissiveRendering = properties.emissiveRendering;
      this.offsetFunction = properties.offsetFunction;
      this.spawnTerrainParticles = properties.spawnTerrainParticles;
      this.instrument = properties.instrument;
      this.replaceable = properties.replaceable;
    }
    
    private boolean calculateSolid() {
      if (this.owner.properties.forceSolidOn)
        return true; 
      if (this.owner.properties.forceSolidOff)
        return false; 
      if (this.cache == null)
        return false; 
      VoxelShape shape = this.cache.collisionShape;
      if (shape.isEmpty())
        return false; 
      AABB bounds = shape.bounds();
      if (bounds.getSize() >= 0.7291666666666666D)
        return true; 
      if (bounds.getYsize() >= 1.0D)
        return true; 
      return false;
    }
    
    public void initCache() {
      this.fluidState = this.owner.getFluidState(asState());
      this.isRandomlyTicking = this.owner.isRandomlyTicking(asState());
      if (!getBlock().hasDynamicShape())
        this.cache = new Cache(asState()); 
      this.legacySolid = calculateSolid();
      this.occlusionShape = this.canOcclude ? this.owner.getOcclusionShape(asState()) : Shapes.empty();
      this.solidRender = Block.isShapeFullBlock(this.occlusionShape);
      if (this.occlusionShape.isEmpty()) {
        this.occlusionShapesByFace = EMPTY_OCCLUSION_SHAPES;
      } else if (this.solidRender) {
        this.occlusionShapesByFace = FULL_BLOCK_OCCLUSION_SHAPES;
      } else {
        this.occlusionShapesByFace = new VoxelShape[DIRECTIONS.length];
        for (Direction direction : DIRECTIONS)
          this.occlusionShapesByFace[direction.ordinal()] = this.occlusionShape.getFaceShape(direction); 
      } 
      this.propagatesSkylightDown = this.owner.propagatesSkylightDown(asState());
      this.lightDampening = this.owner.getLightDampening(asState());
    }
    
    public Block getBlock() {
      return this.owner;
    }
    
    public Holder<Block> typeHolder() {
      return getBlock().builtInRegistryHolder();
    }
    
    @Deprecated
    public boolean blocksMotion() {
      Block block = getBlock();
      return (block != Blocks.COBWEB && block != Blocks.BAMBOO_SAPLING && isSolid());
    }
    
    @Deprecated
    public boolean isSolid() {
      return this.legacySolid;
    }
    
    public boolean isValidSpawn(BlockGetter level, BlockPos pos, EntityType<?> type) {
      return (getBlock()).properties.isValidSpawn.test(asState(), level, pos, type);
    }
    
    public boolean propagatesSkylightDown() {
      return this.propagatesSkylightDown;
    }
    
    public int getLightDampening() {
      return this.lightDampening;
    }
    
    public VoxelShape getFaceOcclusionShape(Direction direction) {
      return this.occlusionShapesByFace[direction.ordinal()];
    }
    
    public VoxelShape getOcclusionShape() {
      return this.occlusionShape;
    }
    
    public boolean hasLargeCollisionShape() {
      return (this.cache == null || this.cache.largeCollisionShape);
    }
    
    public boolean useShapeForLightOcclusion() {
      return this.useShapeForLightOcclusion;
    }
    
    public int getLightEmission() {
      return this.lightEmission;
    }
    
    public boolean isAir() {
      return this.isAir;
    }
    
    public boolean ignitedByLava() {
      return this.ignitedByLava;
    }
    
    @Deprecated
    public boolean liquid() {
      return this.liquid;
    }
    
    public MapColor getMapColor(BlockGetter level, BlockPos pos) {
      return this.mapColor;
    }
    
    public BlockState rotate(Rotation rotation) {
      return getBlock().rotate(asState(), rotation);
    }
    
    public BlockState mirror(Mirror mirror) {
      return getBlock().mirror(asState(), mirror);
    }
    
    public RenderShape getRenderShape() {
      return getBlock().getRenderShape(asState());
    }
    
    public boolean emissiveRendering() {
      return this.emissiveRendering.test(asState());
    }
    
    public float getShadeBrightness(BlockGetter level, BlockPos pos) {
      return getBlock().getShadeBrightness(asState(), level, pos);
    }
    
    public boolean isRedstoneConductor(BlockGetter level, BlockPos pos) {
      return this.isRedstoneConductor.test(asState(), level, pos);
    }
    
    public boolean isSignalSource() {
      return getBlock().isSignalSource(asState());
    }
    
    public int getOwnSignal(BlockGetter level, BlockPos pos) {
      return getBlock().ownSignal(asState(), level, pos);
    }
    
    public int getSignal(BlockGetter level, BlockPos pos, Direction direction) {
      return getBlock().getSignal(asState(), level, pos, direction);
    }
    
    public boolean hasAnalogOutputSignal() {
      return getBlock().hasAnalogOutputSignal(asState());
    }
    
    public int getAnalogOutputSignal(Level level, BlockPos pos, Direction direction) {
      return getBlock().getAnalogOutputSignal(asState(), level, pos, direction);
    }
    
    public float getDestroySpeed(BlockGetter level, BlockPos pos) {
      return this.destroySpeed;
    }
    
    public float getDestroyProgress(Player player, BlockGetter level, BlockPos pos) {
      return getBlock().getDestroyProgress(asState(), player, level, pos);
    }
    
    public int getDirectSignal(BlockGetter level, BlockPos pos, Direction direction) {
      return getBlock().getDirectSignal(asState(), level, pos, direction);
    }
    
    public PushReaction getPistonPushReaction() {
      return this.pushReaction;
    }
    
    public boolean isSolidRender() {
      return this.solidRender;
    }
    
    public boolean canOcclude() {
      return this.canOcclude;
    }
    
    public boolean skipRendering(BlockState neighborState, Direction direction) {
      return getBlock().skipRendering(asState(), neighborState, direction);
    }
    
    public VoxelShape getShape(BlockGetter level, BlockPos pos) {
      return getShape(level, pos, CollisionContext.empty());
    }
    
    public VoxelShape getShape(BlockGetter level, BlockPos pos, CollisionContext context) {
      return getBlock().getShape(asState(), level, pos, context);
    }
    
    public VoxelShape getCollisionShape(BlockGetter level, BlockPos pos) {
      if (this.cache != null)
        return this.cache.collisionShape; 
      return getCollisionShape(level, pos, CollisionContext.empty());
    }
    
    public VoxelShape getCollisionShape(BlockGetter level, BlockPos pos, CollisionContext context) {
      return getBlock().getCollisionShape(asState(), level, pos, context);
    }
    
    public VoxelShape getEntityInsideCollisionShape(BlockGetter level, BlockPos pos, Entity entity) {
      return getBlock().getEntityInsideCollisionShape(asState(), level, pos, entity);
    }
    
    public VoxelShape getBlockSupportShape(BlockGetter level, BlockPos pos) {
      return getBlock().getBlockSupportShape(asState(), level, pos);
    }
    
    public VoxelShape getVisualShape(BlockGetter level, BlockPos pos, CollisionContext context) {
      return getBlock().getVisualShape(asState(), level, pos, context);
    }
    
    public VoxelShape getInteractionShape(BlockGetter level, BlockPos pos) {
      return getBlock().getInteractionShape(asState(), level, pos);
    }
    
    public final boolean entityCanStandOn(BlockGetter level, BlockPos pos, Entity entity) {
      return entityCanStandOnFace(level, pos, entity, Direction.UP);
    }
    
    public final boolean entityCanStandOnFace(BlockGetter level, BlockPos pos, Entity entity, Direction faceDirection) {
      return Block.isFaceFull(getCollisionShape(level, pos, CollisionContext.of(entity)), faceDirection);
    }
    
    public Vec3 getOffset(BlockPos pos) {
      BlockBehaviour.OffsetFunction function = this.offsetFunction;
      if (function != null)
        return function.evaluate(asState(), pos); 
      return Vec3.ZERO;
    }
    
    public boolean hasOffsetFunction() {
      return (this.offsetFunction != null);
    }
    
    public boolean triggerEvent(Level level, BlockPos pos, int b0, int b1) {
      return getBlock().triggerEvent(asState(), level, pos, b0, b1);
    }
    
    public void handleNeighborChanged(Level level, BlockPos pos, Block block, Orientation orientation, boolean movedByPiston) {
      getBlock().neighborChanged(asState(), level, pos, block, orientation, movedByPiston);
    }
    
    public final void updateNeighbourShapes(LevelAccessor level, BlockPos pos, int updateFlags) {
      updateNeighbourShapes(level, pos, updateFlags, 512);
    }
    
    public final void updateNeighbourShapes(LevelAccessor level, BlockPos pos, int updateFlags, int updateLimit) {
      BlockPos.MutableBlockPos blockPos = new BlockPos.MutableBlockPos();
      for (Direction direction : BlockBehaviour.UPDATE_SHAPE_ORDER) {
        blockPos.setWithOffset(pos, direction);
        level.neighborShapeChanged(direction.getOpposite(), blockPos, pos, asState(), updateFlags, updateLimit);
      } 
    }
    
    public final void updateIndirectNeighbourShapes(LevelAccessor level, BlockPos pos, int updateFlags) {
      updateIndirectNeighbourShapes(level, pos, updateFlags, 512);
    }
    
    public void updateIndirectNeighbourShapes(LevelAccessor level, BlockPos pos, int updateFlags, int updateLimit) {
      getBlock().updateIndirectNeighbourShapes(asState(), level, pos, updateFlags, updateLimit);
    }
    
    public void onPlace(Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
      getBlock().onPlace(asState(), level, pos, oldState, movedByPiston);
    }
    
    public void affectNeighborsAfterRemoval(ServerLevel level, BlockPos pos, boolean movedByPiston) {
      getBlock().affectNeighborsAfterRemoval(asState(), level, pos, movedByPiston);
    }
    
    public void onExplosionHit(ServerLevel level, BlockPos pos, Explosion explosion, BiConsumer<ItemStack, BlockPos> onHit) {
      getBlock().onExplosionHit(asState(), level, pos, explosion, onHit);
    }
    
    public void tick(ServerLevel level, BlockPos pos, RandomSource random) {
      getBlock().tick(asState(), level, pos, random);
    }
    
    public void randomTick(ServerLevel level, BlockPos pos, RandomSource random) {
      getBlock().randomTick(asState(), level, pos, random);
    }
    
    public void entityInside(Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effectApplier, boolean isPrecise) {
      getBlock().entityInside(asState(), level, pos, entity, effectApplier, isPrecise);
    }
    
    public void spawnAfterBreak(ServerLevel level, BlockPos pos, ItemStack tool, boolean dropExperience) {
      getBlock().spawnAfterBreak(asState(), level, pos, tool, dropExperience);
    }
    
    public List<ItemStack> getDrops(LootParams.Builder params) {
      return getBlock().getDrops(asState(), params);
    }
    
    public InteractionResult useItemOn(ItemStack itemStack, Level level, Player player, InteractionHand hand, BlockHitResult hitResult) {
      return getBlock().useItemOn(itemStack, asState(), level, hitResult.getBlockPos(), player, hand, hitResult);
    }
    
    public InteractionResult useWithoutItem(Level level, Player player, BlockHitResult hitResult) {
      return getBlock().useWithoutItem(asState(), level, hitResult.getBlockPos(), player, hitResult);
    }
    
    public void attack(Level level, BlockPos pos, Player player) {
      getBlock().attack(asState(), level, pos, player);
    }
    
    public boolean isSuffocating(BlockGetter level, BlockPos pos) {
      return this.isSuffocating.test(asState(), level, pos);
    }
    
    public boolean isViewBlocking(BlockGetter level, BlockPos pos) {
      return this.isViewBlocking.test(asState(), level, pos);
    }
    
    public BlockState updateShape(LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
      return getBlock().updateShape(asState(), level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
    }
    
    public boolean isPathfindable(PathComputationType type) {
      return getBlock().isPathfindable(asState(), type);
    }
    
    public boolean canBeReplaced(BlockPlaceContext context) {
      return getBlock().canBeReplaced(asState(), context);
    }
    
    public boolean canBeReplaced(Fluid fluid) {
      return getBlock().canBeReplaced(asState(), fluid);
    }
    
    public boolean canBeReplaced() {
      return this.replaceable;
    }
    
    public boolean canSurvive(LevelReader level, BlockPos pos) {
      return getBlock().canSurvive(asState(), level, pos);
    }
    
    public BlockPos getPostProcessPos(BlockGetter level, BlockPos pos) {
      return this.postProcess.getPostProcessPos(asState(), level, pos);
    }
    
    public MenuProvider getMenuProvider(Level level, BlockPos pos) {
      return getBlock().getMenuProvider(asState(), level, pos);
    }
    
    public boolean is(TagKey<Block> tag, Predicate<BlockStateBase> predicate) {
      return (is(tag) && predicate.test(this));
    }
    
    public boolean hasBlockEntity() {
      return getBlock() instanceof EntityBlock;
    }
    
    public boolean shouldChangedStateKeepBlockEntity(BlockState oldState) {
      return getBlock().shouldChangedStateKeepBlockEntity(oldState);
    }
    
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockEntityType<T> type) {
      if (getBlock() instanceof EntityBlock)
        return ((EntityBlock)getBlock()).getTicker(level, asState(), type); 
      return null;
    }
    
    public FluidState getFluidState() {
      return this.fluidState;
    }
    
    public boolean isRandomlyTicking() {
      return this.isRandomlyTicking;
    }
    
    public long getSeed(BlockPos pos) {
      return getBlock().getSeed(asState(), pos);
    }
    
    public SoundType getSoundType() {
      return getBlock().getSoundType(asState());
    }
    
    public void onProjectileHit(Level level, BlockState state, BlockHitResult blockHit, Projectile entity) {
      getBlock().onProjectileHit(level, state, blockHit, entity);
    }
    
    public boolean isFaceSturdy(BlockGetter level, BlockPos pos, Direction direction) {
      return isFaceSturdy(level, pos, direction, SupportType.FULL);
    }
    
    public boolean isFaceSturdy(BlockGetter level, BlockPos pos, Direction direction, SupportType supportType) {
      if (this.cache != null)
        return this.cache.isFaceSturdy(direction, supportType); 
      return supportType.isSupporting(asState(), level, pos, direction);
    }
    
    public boolean isCollisionShapeFullBlock(BlockGetter level, BlockPos pos) {
      if (this.cache != null)
        return this.cache.isCollisionShapeFullBlock; 
      return getBlock().isCollisionShapeFullBlock(asState(), level, pos);
    }
    
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, boolean includeData) {
      return getBlock().getCloneItemStack(level, pos, asState(), includeData);
    }
    
    public boolean requiresCorrectToolForDrops() {
      return this.requiresCorrectToolForDrops;
    }
    
    public boolean shouldSpawnTerrainParticles() {
      return this.spawnTerrainParticles;
    }
    
    public NoteBlockInstrument instrument() {
      return this.instrument;
    }
    
    protected abstract BlockState asState();
    
    private static final class Cache {
      private static final Direction[] DIRECTIONS = Direction.values();
      
      private static final int SUPPORT_TYPE_COUNT = (SupportType.values()).length;
      
      public final VoxelShape collisionShape;
      
      public final boolean largeCollisionShape;
      
      private final boolean[] faceSturdy;
      
      public final boolean isCollisionShapeFullBlock;
      
      private Cache(BlockState state) {
        Block block = state.getBlock();
        this.collisionShape = block.getCollisionShape(state, EmptyBlockGetter.INSTANCE, BlockPos.ZERO, CollisionContext.empty());
        if (!this.collisionShape.isEmpty() && state.hasOffsetFunction())
          throw new IllegalStateException(String.format(Locale.ROOT, "%s has a collision shape and an offset type, but is not marked as dynamicShape in its properties.", BuiltInRegistries.BLOCK.getKey(block))); 
        this.largeCollisionShape = Arrays.<Direction.Axis>stream(Direction.Axis.values()).anyMatch(axis -> (this.collisionShape.min(axis) < 0.0D || this.collisionShape.max(axis) > 1.0D));
        this.faceSturdy = new boolean[DIRECTIONS.length * SUPPORT_TYPE_COUNT];
        for (Direction direction : DIRECTIONS) {
          for (SupportType type : SupportType.values())
            this.faceSturdy[getFaceSupportIndex(direction, type)] = type.isSupporting(state, EmptyBlockGetter.INSTANCE, BlockPos.ZERO, direction); 
        } 
        this.isCollisionShapeFullBlock = Block.isShapeFullBlock(state.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO));
      }
      
      public boolean isFaceSturdy(Direction direction, SupportType supportType) {
        return this.faceSturdy[getFaceSupportIndex(direction, supportType)];
      }
      
      private static int getFaceSupportIndex(Direction direction, SupportType supportType) {
        return direction.ordinal() * SUPPORT_TYPE_COUNT + supportType.ordinal();
      }
    }
  }
  
  private static final class Cache {
    private static final Direction[] DIRECTIONS = Direction.values();
    
    private static final int SUPPORT_TYPE_COUNT = (SupportType.values()).length;
    
    public final VoxelShape collisionShape;
    
    public final boolean largeCollisionShape;
    
    private final boolean[] faceSturdy;
    
    public final boolean isCollisionShapeFullBlock;
    
    private Cache(BlockState state) {
      Block block = state.getBlock();
      this.collisionShape = block.getCollisionShape(state, EmptyBlockGetter.INSTANCE, BlockPos.ZERO, CollisionContext.empty());
      if (!this.collisionShape.isEmpty() && state.hasOffsetFunction())
        throw new IllegalStateException(String.format(Locale.ROOT, "%s has a collision shape and an offset type, but is not marked as dynamicShape in its properties.", BuiltInRegistries.BLOCK.getKey(block))); 
      this.largeCollisionShape = Arrays.<Direction.Axis>stream(Direction.Axis.values()).anyMatch(axis -> (this.collisionShape.min(axis) < 0.0D || this.collisionShape.max(axis) > 1.0D));
      this.faceSturdy = new boolean[DIRECTIONS.length * SUPPORT_TYPE_COUNT];
      for (Direction direction : DIRECTIONS) {
        for (SupportType type : SupportType.values())
          this.faceSturdy[getFaceSupportIndex(direction, type)] = type.isSupporting(state, EmptyBlockGetter.INSTANCE, BlockPos.ZERO, direction); 
      } 
      this.isCollisionShapeFullBlock = Block.isShapeFullBlock(state.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO));
    }
    
    public boolean isFaceSturdy(Direction direction, SupportType supportType) {
      return this.faceSturdy[getFaceSupportIndex(direction, supportType)];
    }
    
    private static int getFaceSupportIndex(Direction direction, SupportType supportType) {
      return direction.ordinal() * SUPPORT_TYPE_COUNT + supportType.ordinal();
    }
  }
  
  @FunctionalInterface
  public static interface PostProcess {
    BlockPos getPostProcessPos(BlockState param1BlockState, BlockGetter param1BlockGetter, BlockPos param1BlockPos);
  }
  
  @FunctionalInterface
  public static interface StateArgumentPredicate<A> {
    boolean test(BlockState param1BlockState, BlockGetter param1BlockGetter, BlockPos param1BlockPos, A param1A);
  }
  
  @FunctionalInterface
  public static interface OffsetFunction {
    Vec3 evaluate(BlockState param1BlockState, BlockPos param1BlockPos);
  }
  
  @FunctionalInterface
  public static interface StatePredicate {
    boolean test(BlockState param1BlockState, BlockGetter param1BlockGetter, BlockPos param1BlockPos);
  }
}
