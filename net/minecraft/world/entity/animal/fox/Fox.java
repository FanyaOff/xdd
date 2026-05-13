package net.minecraft.world.entity.animal.fox;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.function.IntFunction;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.entity.EntityAttachments;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.LookControl;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.ClimbOnTopOfPowderSnowGoal;
import net.minecraft.world.entity.ai.goal.FleeSunGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.JumpGoal;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.MoveToBlockGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.StrollThroughVillageGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.fish.AbstractFish;
import net.minecraft.world.entity.animal.polarbear.PolarBear;
import net.minecraft.world.entity.animal.turtle.Turtle;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CaveVines;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public class Fox extends Animal {
  private static final EntityDataAccessor<Integer> DATA_TYPE_ID = SynchedEntityData.defineId(Fox.class, EntityDataSerializers.INT);
  
  private static final EntityDataAccessor<Byte> DATA_FLAGS_ID = SynchedEntityData.defineId(Fox.class, EntityDataSerializers.BYTE);
  
  private static final float BABY_SCALE = 0.6F;
  
  private static final int FLAG_SITTING = 1;
  
  public static final int FLAG_CROUCHING = 4;
  
  public static final int FLAG_INTERESTED = 8;
  
  public static final int FLAG_POUNCING = 16;
  
  private static final int FLAG_SLEEPING = 32;
  
  private static final int FLAG_FACEPLANTED = 64;
  
  private static final int FLAG_DEFENDING = 128;
  
  private static final EntityDataAccessor<Optional<EntityReference<LivingEntity>>> DATA_TRUSTED_ID_0 = SynchedEntityData.defineId(Fox.class, EntityDataSerializers.OPTIONAL_LIVING_ENTITY_REFERENCE);
  
  private static final EntityDataAccessor<Optional<EntityReference<LivingEntity>>> DATA_TRUSTED_ID_1 = SynchedEntityData.defineId(Fox.class, EntityDataSerializers.OPTIONAL_LIVING_ENTITY_REFERENCE);
  
  private static final Predicate<ItemEntity> ALLOWED_ITEMS = e -> (!e.hasPickUpDelay() && e.isAlive());
  
  private static final Predicate<Entity> TRUSTED_TARGET_SELECTOR;
  
  static {
    TRUSTED_TARGET_SELECTOR = (entity -> {
        if (entity instanceof LivingEntity) {
          LivingEntity livingEntity = (LivingEntity)entity;
          return (livingEntity.getLastHurtMob() != null && livingEntity.getLastHurtMobTimestamp() < livingEntity.tickCount + 600);
        } 
        return false;
      });
  }
  
  private static final Predicate<Entity> STALKABLE_PREY = entity -> (entity instanceof net.minecraft.world.entity.animal.chicken.Chicken || entity instanceof net.minecraft.world.entity.animal.rabbit.Rabbit);
  
  private static final Predicate<Entity> AVOID_PLAYERS = entity -> (!entity.isDiscrete() && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(entity));
  
  private static final int MIN_TICKS_BEFORE_EAT = 600;
  
  private static final EntityDimensions BABY_DIMENSIONS = EntityTypes.FOX.getDimensions().scale(0.6F)
    .withEyeHeight(0.34375F)
    .withAttachments(EntityAttachments.builder()
      .attach(EntityAttachment.PASSENGER, 0.0F, 0.375F, 0.0F));
  
  private static final Codec<List<EntityReference<LivingEntity>>> TRUSTED_LIST_CODEC = EntityReference.codec().listOf();
  
  private static final boolean DEFAULT_SLEEPING = false;
  
  private static final boolean DEFAULT_SITTING = false;
  
  private static final boolean DEFAULT_CROUCHING = false;
  
  private Goal landTargetGoal;
  
  private Goal turtleEggTargetGoal;
  
  private Goal fishTargetGoal;
  
  private float interestedAngle;
  
  private float interestedAngleO;
  
  private float crouchAmount;
  
  private float crouchAmountO;
  
  private static final float MAX_CROUCH_AMOUNT = 5.0F;
  
  private int ticksSinceEaten;
  
  public enum Variant implements StringRepresentable {
    RED(0, "red"),
    SNOW(1, "snow");
    
    public static final Variant DEFAULT = RED;
    
    public static final Codec<Variant> CODEC = StringRepresentable.fromEnum(Variant::values);
    
    private static final IntFunction<Variant> BY_ID = ByIdMap.continuous(Variant::getId, values(), ByIdMap.OutOfBoundsStrategy.ZERO);
    
    public static final StreamCodec<ByteBuf, Variant> STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, Variant::getId);
    
    private final int id;
    
    private final String name;
    
    Variant(int id, String name) {
      this.id = id;
      this.name = name;
    }
    
    public String getSerializedName() {
      return this.name;
    }
    
    public int getId() {
      return this.id;
    }
    
    public static Variant byId(int id) {
      return BY_ID.apply(id);
    }
    
    public static Variant byBiome(Holder<Biome> biome) {
      return biome.is(BiomeTags.SPAWNS_SNOW_FOXES) ? SNOW : RED;
    }
  }
  
  public Fox(EntityType<? extends Fox> type, Level level) {
    super((EntityType)type, level);
    this.lookControl = new FoxLookControl();
    this.moveControl = new FoxMoveControl(this);
    setPathfindingMalus(PathType.DAMAGING_IN_NEIGHBOR, 0.0F);
    setPathfindingMalus(PathType.DAMAGING, 0.0F);
    setCanPickUpLoot(true);
    getNavigation().setRequiredPathLength(32.0F);
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    super.defineSynchedData(entityData);
    entityData.define(DATA_TRUSTED_ID_0, Optional.empty());
    entityData.define(DATA_TRUSTED_ID_1, Optional.empty());
    entityData.define(DATA_TYPE_ID, Integer.valueOf(Variant.DEFAULT.getId()));
    entityData.define(DATA_FLAGS_ID, Byte.valueOf((byte)0));
  }
  
  protected void registerGoals() {
    this.landTargetGoal = new NearestAttackableTargetGoal<>(this, Animal.class, 10, false, false, (target, level) -> (target instanceof net.minecraft.world.entity.animal.chicken.Chicken || target instanceof net.minecraft.world.entity.animal.rabbit.Rabbit));
    this.turtleEggTargetGoal = new NearestAttackableTargetGoal<>(this, Turtle.class, 10, false, false, Turtle.BABY_ON_LAND_SELECTOR);
    this.fishTargetGoal = new NearestAttackableTargetGoal<>(this, AbstractFish.class, 20, false, false, (target, level) -> target instanceof net.minecraft.world.entity.animal.fish.AbstractSchoolingFish);
    this.goalSelector.addGoal(0, new FoxFloatGoal());
    this.goalSelector.addGoal(0, new ClimbOnTopOfPowderSnowGoal(this, level()));
    this.goalSelector.addGoal(1, new FaceplantGoal());
    this.goalSelector.addGoal(2, new FoxPanicGoal(2.2D));
    this.goalSelector.addGoal(3, new FoxBreedGoal(this, 1.0D));
    this.goalSelector.addGoal(4, new AvoidEntityGoal<>(this, Player.class, 16.0F, 1.6D, 1.4D, entity -> (AVOID_PLAYERS.test(entity) && !trusts(entity) && !isDefending())));
    this.goalSelector.addGoal(4, new AvoidEntityGoal<>(this, Wolf.class, 8.0F, 1.6D, 1.4D, entity -> (!((Wolf)entity).isTame() && !isDefending())));
    this.goalSelector.addGoal(4, new AvoidEntityGoal<>(this, PolarBear.class, 8.0F, 1.6D, 1.4D, entity -> !isDefending()));
    this.goalSelector.addGoal(5, new StalkPreyGoal());
    this.goalSelector.addGoal(6, new FoxPounceGoal());
    this.goalSelector.addGoal(6, new SeekShelterGoal(1.25D));
    this.goalSelector.addGoal(7, new FoxMeleeAttackGoal(1.2000000476837158D, true));
    this.goalSelector.addGoal(7, new SleepGoal());
    this.goalSelector.addGoal(8, new FoxFollowParentGoal(this, 1.25D));
    this.goalSelector.addGoal(9, new FoxStrollThroughVillageGoal(32, 200));
    this.goalSelector.addGoal(10, new FoxEatBerriesGoal(1.2000000476837158D, 12, 1));
    this.goalSelector.addGoal(10, new LeapAtTargetGoal(this, 0.4F));
    this.goalSelector.addGoal(11, new WaterAvoidingRandomStrollGoal(this, 1.0D));
    this.goalSelector.addGoal(11, new FoxSearchForItemsGoal());
    this.goalSelector.addGoal(12, new FoxLookAtPlayerGoal(this, Player.class, 24.0F));
    this.goalSelector.addGoal(13, new PerchAndSearchGoal());
    this.targetSelector.addGoal(3, new DefendTrustedTargetGoal(LivingEntity.class, false, false, (target, level) -> (TRUSTED_TARGET_SELECTOR.test(target) && !trusts(target))));
  }
  
  public void aiStep() {
    if (!level().isClientSide() && isAlive() && isEffectiveAi()) {
      this.ticksSinceEaten++;
      ItemStack itemInMouth = getItemBySlot(EquipmentSlot.MAINHAND);
      if (canEat(itemInMouth))
        if (this.ticksSinceEaten > 600) {
          ItemStack remainingFood = itemInMouth.finishUsingItem(level(), this);
          if (!remainingFood.isEmpty())
            setItemSlot(EquipmentSlot.MAINHAND, remainingFood); 
          this.ticksSinceEaten = 0;
        } else if (this.ticksSinceEaten > 560 && 
          this.random.nextFloat() < 0.1F) {
          playEatingSound();
          level().broadcastEntityEvent(this, (byte)45);
        }  
      LivingEntity target = getTarget();
      if (target == null || !target.isAlive()) {
        setIsCrouching(false);
        setIsInterested(false);
      } 
    } 
    if (isSleeping() || isImmobile()) {
      this.jumping = false;
      this.xxa = 0.0F;
      this.zza = 0.0F;
    } 
    super.aiStep();
    if (isDefending() && this.random.nextFloat() < 0.05F)
      playSound(SoundEvents.FOX_AGGRO, 1.0F, 1.0F); 
  }
  
  protected boolean isImmobile() {
    return isDeadOrDying();
  }
  
  private boolean canEat(ItemStack itemInMouth) {
    return (isConsumableFood(itemInMouth) && getTarget() == null && onGround() && !isSleeping());
  }
  
  private boolean isConsumableFood(ItemStack itemStack) {
    return (itemStack.has(DataComponents.FOOD) && itemStack.has(DataComponents.CONSUMABLE));
  }
  
  protected void populateDefaultEquipmentSlots(RandomSource random, DifficultyInstance difficulty) {
    if (random.nextFloat() < 0.2F) {
      ItemStack heldInMouth;
      float odds = random.nextFloat();
      if (odds < 0.05F) {
        heldInMouth = new ItemStack(Items.EMERALD);
      } else if (odds < 0.2F) {
        heldInMouth = new ItemStack(Items.EGG);
      } else if (odds < 0.4F) {
        heldInMouth = random.nextBoolean() ? new ItemStack(Items.RABBIT_FOOT) : new ItemStack(Items.RABBIT_HIDE);
      } else if (odds < 0.6F) {
        heldInMouth = new ItemStack(Items.WHEAT);
      } else if (odds < 0.8F) {
        heldInMouth = new ItemStack(Items.LEATHER);
      } else {
        heldInMouth = new ItemStack(Items.FEATHER);
      } 
      setItemSlot(EquipmentSlot.MAINHAND, heldInMouth);
    } 
  }
  
  public void handleEntityEvent(byte id) {
    if (id == 45) {
      ItemStack mouthItem = getItemBySlot(EquipmentSlot.MAINHAND);
      if (!mouthItem.isEmpty()) {
        ItemParticleOption breakParticle = new ItemParticleOption(ParticleTypes.ITEM, ItemStackTemplate.fromNonEmptyStack(mouthItem));
        for (int i = 0; i < 8; i++) {
          Vec3 direction = new Vec3(((double)this.random.nextFloat() - 0.5D) * 0.1D, (double)this.random.nextFloat() * 0.1D + 0.1D, 0.0D)
            .xRot(-getXRot() * 0.017453292F)
            .yRot(-getYRot() * 0.017453292F);
          level().addParticle(breakParticle, getX() + (getLookAngle()).x / 2.0D, getY(), getZ() + (getLookAngle()).z / 2.0D, direction.x, direction.y + 0.05D, direction.z);
        } 
      } 
    } else {
      super.handleEntityEvent(id);
    } 
  }
  
  public static AttributeSupplier.Builder createAttributes() {
    return Animal.createAnimalAttributes()
      .add(Attributes.MOVEMENT_SPEED, 0.30000001192092896D)
      .add(Attributes.MAX_HEALTH, 10.0D)
      .add(Attributes.ATTACK_DAMAGE, 2.0D)
      .add(Attributes.SAFE_FALL_DISTANCE, 5.0D)
      .add(Attributes.FOLLOW_RANGE, 32.0D);
  }
  
  public Fox getBreedOffspring(ServerLevel level, AgeableMob partner) {
    Fox baby = EntityTypes.FOX.create(level, EntitySpawnReason.BREEDING);
    if (baby != null)
      baby.setVariant(this.random.nextBoolean() ? getVariant() : ((Fox)partner).getVariant()); 
    return baby;
  }
  
  public static boolean checkFoxSpawnRules(EntityType<Fox> type, LevelAccessor level, EntitySpawnReason spawnReason, BlockPos pos, RandomSource random) {
    return (level.getBlockState(pos.below()).is(BlockTags.FOXES_SPAWNABLE_ON) && 
      isBrightEnoughToSpawn(level, pos));
  }
  
  public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason, SpawnGroupData groupData) {
    Holder<Biome> biome = level.getBiome(blockPosition());
    Variant variant = Variant.byBiome(biome);
    boolean isBaby = false;
    if (groupData instanceof FoxGroupData) {
      FoxGroupData foxGroupData = (FoxGroupData)groupData;
      variant = foxGroupData.variant;
      if (foxGroupData.getGroupSize() >= 2)
        isBaby = true; 
    } else {
      groupData = new FoxGroupData(variant);
    } 
    setVariant(variant);
    if (isBaby)
      setAge(-24000); 
    if (level instanceof ServerLevel)
      setTargetGoals(); 
    populateDefaultEquipmentSlots(level.getRandom(), difficulty);
    return super.finalizeSpawn(level, difficulty, spawnReason, groupData);
  }
  
  private void setTargetGoals() {
    if (getVariant() == Variant.RED) {
      this.targetSelector.addGoal(4, this.landTargetGoal);
      this.targetSelector.addGoal(4, this.turtleEggTargetGoal);
      this.targetSelector.addGoal(6, this.fishTargetGoal);
    } else {
      this.targetSelector.addGoal(4, this.fishTargetGoal);
      this.targetSelector.addGoal(6, this.landTargetGoal);
      this.targetSelector.addGoal(6, this.turtleEggTargetGoal);
    } 
  }
  
  protected void playEatingSound() {
    playSound(SoundEvents.FOX_EAT, 1.0F, 1.0F);
  }
  
  public EntityDimensions getDefaultDimensions(Pose pose) {
    return isBaby() ? BABY_DIMENSIONS : super.getDefaultDimensions(pose);
  }
  
  public Variant getVariant() {
    return Variant.byId(this.entityData.get(DATA_TYPE_ID).intValue());
  }
  
  private void setVariant(Variant variant) {
    this.entityData.set(DATA_TYPE_ID, Integer.valueOf(variant.getId()));
  }
  
  public <T> T get(DataComponentType<? extends T> type) {
    if (type == DataComponents.FOX_VARIANT)
      return castComponentValue(type, getVariant()); 
    return super.get(type);
  }
  
  protected void applyImplicitComponents(DataComponentGetter components) {
    applyImplicitComponentIfPresent(components, DataComponents.FOX_VARIANT);
    super.applyImplicitComponents(components);
  }
  
  protected <T> boolean applyImplicitComponent(DataComponentType<T> type, T value) {
    if (type == DataComponents.FOX_VARIANT) {
      setVariant(Fox.<Variant>castComponentValue(DataComponents.FOX_VARIANT, value));
      return true;
    } 
    return super.applyImplicitComponent(type, value);
  }
  
  private Stream<EntityReference<LivingEntity>> getTrustedEntities() {
    return Stream.concat(this.entityData.<Optional<EntityReference<LivingEntity>>>get(DATA_TRUSTED_ID_0).stream(), this.entityData.<Optional<EntityReference<LivingEntity>>>get(DATA_TRUSTED_ID_1).stream());
  }
  
  private void addTrustedEntity(LivingEntity entity) {
    addTrustedEntity(EntityReference.of(entity));
  }
  
  private void addTrustedEntity(EntityReference<LivingEntity> reference) {
    if (this.entityData.<Optional<EntityReference<LivingEntity>>>get(DATA_TRUSTED_ID_0).isPresent()) {
      this.entityData.set(DATA_TRUSTED_ID_1, Optional.of(reference));
    } else {
      this.entityData.set(DATA_TRUSTED_ID_0, Optional.of(reference));
    } 
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    output.store("Trusted", TRUSTED_LIST_CODEC, getTrustedEntities().toList());
    output.putBoolean("Sleeping", isSleeping());
    output.store("Type", Variant.CODEC, getVariant());
    output.putBoolean("Sitting", isSitting());
    output.putBoolean("Crouching", isCrouching());
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    clearTrusted();
    input.<List>read("Trusted", (Codec)TRUSTED_LIST_CODEC).orElse(List.of())
      .forEach(this::addTrustedEntity);
    setSleeping(input.getBooleanOr("Sleeping", false));
    setVariant(input.<Variant>read("Type", Variant.CODEC).orElse(Variant.DEFAULT));
    setSitting(input.getBooleanOr("Sitting", false));
    setIsCrouching(input.getBooleanOr("Crouching", false));
    if (level() instanceof ServerLevel)
      setTargetGoals(); 
  }
  
  private void clearTrusted() {
    this.entityData.set(DATA_TRUSTED_ID_0, Optional.empty());
    this.entityData.set(DATA_TRUSTED_ID_1, Optional.empty());
  }
  
  public boolean isSitting() {
    return getFlag(1);
  }
  
  public void setSitting(boolean value) {
    setFlag(1, value);
  }
  
  public boolean isFaceplanted() {
    return getFlag(64);
  }
  
  private void setFaceplanted(boolean faceplanted) {
    setFlag(64, faceplanted);
  }
  
  private boolean isDefending() {
    return getFlag(128);
  }
  
  private void setDefending(boolean defending) {
    setFlag(128, defending);
  }
  
  public boolean isSleeping() {
    return getFlag(32);
  }
  
  private void setSleeping(boolean sleeping) {
    setFlag(32, sleeping);
  }
  
  private void setFlag(int flag, boolean value) {
    if (value) {
      this.entityData.set(DATA_FLAGS_ID, Byte.valueOf((byte)(this.entityData.get(DATA_FLAGS_ID) | flag)));
    } else {
      this.entityData.set(DATA_FLAGS_ID, Byte.valueOf((byte)(this.entityData.get(DATA_FLAGS_ID) & (flag ^ 0xFFFFFFFF))));
    } 
  }
  
  private boolean getFlag(int flag) {
    return ((this.entityData.get(DATA_FLAGS_ID) & flag) != 0);
  }
  
  protected boolean canDispenserEquipIntoSlot(EquipmentSlot slot) {
    return (slot == EquipmentSlot.MAINHAND && canPickUpLoot());
  }
  
  public boolean canHoldItem(ItemStack itemStack) {
    ItemStack heldItemStack = getItemBySlot(EquipmentSlot.MAINHAND);
    return (heldItemStack.isEmpty() || (this.ticksSinceEaten > 0 && isConsumableFood(itemStack) && !isConsumableFood(heldItemStack)));
  }
  
  private void spitOutItem(ItemStack itemStack) {
    if (itemStack.isEmpty() || level().isClientSide())
      return; 
    ItemEntity thrownItem = new ItemEntity(level(), getX() + (getLookAngle()).x, getY() + 1.0D, getZ() + (getLookAngle()).z, itemStack);
    thrownItem.setPickUpDelay(40);
    thrownItem.setThrower(this);
    playSound(SoundEvents.FOX_SPIT, 1.0F, 1.0F);
    level().addFreshEntity(thrownItem);
  }
  
  private void dropItemStack(ItemStack itemStack) {
    ItemEntity itemEntity = new ItemEntity(level(), getX(), getY(), getZ(), itemStack);
    level().addFreshEntity(itemEntity);
  }
  
  protected void pickUpItem(ServerLevel level, ItemEntity entity) {
    ItemStack itemStack = entity.getItem();
    if (canHoldItem(itemStack)) {
      int count = itemStack.getCount();
      if (count > 1)
        dropItemStack(itemStack.split(count - 1)); 
      spitOutItem(getItemBySlot(EquipmentSlot.MAINHAND));
      onItemPickup(entity);
      setItemSlot(EquipmentSlot.MAINHAND, itemStack.split(1));
      setGuaranteedDrop(EquipmentSlot.MAINHAND);
      take(entity, itemStack.getCount());
      entity.discard();
      this.ticksSinceEaten = 0;
    } 
  }
  
  public void tick() {
    super.tick();
    if (isEffectiveAi()) {
      boolean inWater = isInWater();
      if (inWater || getTarget() != null || level().isThundering())
        wakeUp(); 
      if (inWater || isSleeping())
        setSitting(false); 
      if (isFaceplanted() && level().getRandom().nextFloat() < 0.2F) {
        BlockPos pos = blockPosition();
        BlockState state = level().getBlockState(pos);
        level().levelEvent(2001, pos, Block.getId(state));
      } 
    } 
    this.interestedAngleO = this.interestedAngle;
    if (isInterested()) {
      this.interestedAngle += (1.0F - this.interestedAngle) * 0.4F;
    } else {
      this.interestedAngle += (0.0F - this.interestedAngle) * 0.4F;
    } 
    this.crouchAmountO = this.crouchAmount;
    if (isCrouching()) {
      this.crouchAmount += 0.2F;
      if (this.crouchAmount > 5.0F)
        this.crouchAmount = 5.0F; 
    } else {
      this.crouchAmount = 0.0F;
    } 
  }
  
  public boolean isFood(ItemStack itemStack) {
    return itemStack.is(ItemTags.FOX_FOOD);
  }
  
  protected void onOffspringSpawnedFromEgg(Player spawner, Mob offspring) {
    ((Fox)offspring).addTrustedEntity(spawner);
  }
  
  public boolean isPouncing() {
    return getFlag(16);
  }
  
  public void setIsPouncing(boolean pouncing) {
    setFlag(16, pouncing);
  }
  
  public boolean isFullyCrouched() {
    return (this.crouchAmount == 5.0F);
  }
  
  public void setIsCrouching(boolean isCrouching) {
    setFlag(4, isCrouching);
  }
  
  public boolean isCrouching() {
    return getFlag(4);
  }
  
  public void setIsInterested(boolean value) {
    setFlag(8, value);
  }
  
  public boolean isInterested() {
    return getFlag(8);
  }
  
  public float getHeadRollAngle(float a) {
    return Mth.lerp(a, this.interestedAngleO, this.interestedAngle) * 0.11F * 3.1415927F;
  }
  
  public float getCrouchAmount(float a) {
    return Mth.lerp(a, this.crouchAmountO, this.crouchAmount);
  }
  
  public void setTarget(LivingEntity target) {
    if (isDefending() && target == null)
      setDefending(false); 
    super.setTarget(target);
  }
  
  private void wakeUp() {
    setSleeping(false);
  }
  
  private void clearStates() {
    setIsInterested(false);
    setIsCrouching(false);
    setSitting(false);
    setSleeping(false);
    setDefending(false);
    setFaceplanted(false);
  }
  
  public boolean canMove() {
    return (!isSleeping() && !isSitting() && !isFaceplanted());
  }
  
  public void playAmbientSound() {
    SoundEvent ambient = getAmbientSound();
    if (ambient == SoundEvents.FOX_SCREECH) {
      playSound(ambient, 2.0F, getVoicePitch());
    } else {
      super.playAmbientSound();
    } 
  }
  
  protected SoundEvent getAmbientSound() {
    if (isSleeping())
      return SoundEvents.FOX_SLEEP; 
    if (!level().isBrightOutside() && this.random.nextFloat() < 0.1F) {
      List<Player> nearbyEntities = (List)level().getEntitiesOfClass((Class)Player.class, getBoundingBox().inflate(16.0D, 16.0D, 16.0D), EntitySelector.NO_SPECTATORS);
      if (nearbyEntities.isEmpty())
        return SoundEvents.FOX_SCREECH; 
    } 
    return SoundEvents.FOX_AMBIENT;
  }
  
  protected SoundEvent getHurtSound(DamageSource source) {
    return SoundEvents.FOX_HURT;
  }
  
  protected SoundEvent getDeathSound() {
    return SoundEvents.FOX_DEATH;
  }
  
  private boolean trusts(LivingEntity entity) {
    return getTrustedEntities().anyMatch(trusted -> trusted.matches(entity));
  }
  
  protected void dropAllDeathLoot(ServerLevel level, DamageSource source) {
    ItemStack itemStack = getItemBySlot(EquipmentSlot.MAINHAND);
    if (!itemStack.isEmpty()) {
      spawnAtLocation(level, itemStack);
      setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
    } 
    super.dropAllDeathLoot(level, source);
  }
  
  public static boolean isPathClear(Fox fox, LivingEntity target) {
    double zdiff = target.getZ() - fox.getZ();
    double xdiff = target.getX() - fox.getX();
    double slope = zdiff / xdiff;
    int increments = 6;
    for (int i = 0; i < 6; i++) {
      double z = (slope == 0.0D) ? 0.0D : (zdiff * (double)((float)i / 6.0F));
      double x = (slope == 0.0D) ? (xdiff * (double)((float)i / 6.0F)) : (z / slope);
      for (int j = 1; j < 4; j++) {
        if (!fox.level().getBlockState(BlockPos.containing(fox.getX() + x, fox.getY() + (double)j, fox.getZ() + z)).canBeReplaced())
          return false; 
      } 
    } 
    return true;
  }
  
  private class FoxSearchForItemsGoal extends Goal {
    public FoxSearchForItemsGoal() {
      setFlags(EnumSet.of(Goal.Flag.MOVE));
    }
    
    public boolean canUse() {
      if (!Fox.this.getItemBySlot(EquipmentSlot.MAINHAND).isEmpty())
        return false; 
      if (Fox.this.getTarget() != null || Fox.this.getLastHurtByMob() != null)
        return false; 
      if (!Fox.this.canMove())
        return false; 
      if (Fox.this.getRandom().nextInt(reducedTickDelay(10)) != 0)
        return false; 
      List<ItemEntity> items = Fox.this.level().getEntitiesOfClass(ItemEntity.class, Fox.this.getBoundingBox().inflate(8.0D, 8.0D, 8.0D), Fox.ALLOWED_ITEMS);
      return (!items.isEmpty() && Fox.this.getItemBySlot(EquipmentSlot.MAINHAND).isEmpty());
    }
    
    public void tick() {
      List<ItemEntity> items = Fox.this.level().getEntitiesOfClass(ItemEntity.class, Fox.this.getBoundingBox().inflate(8.0D, 8.0D, 8.0D), Fox.ALLOWED_ITEMS);
      ItemStack itemStack = Fox.this.getItemBySlot(EquipmentSlot.MAINHAND);
      if (itemStack.isEmpty() && !items.isEmpty())
        Fox.this.getNavigation().moveTo(items.get(0), 1.2000000476837158D); 
    }
    
    public void start() {
      List<ItemEntity> items = Fox.this.level().getEntitiesOfClass(ItemEntity.class, Fox.this.getBoundingBox().inflate(8.0D, 8.0D, 8.0D), Fox.ALLOWED_ITEMS);
      if (!items.isEmpty())
        Fox.this.getNavigation().moveTo(items.get(0), 1.2000000476837158D); 
    }
  }
  
  private static class FoxMoveControl<T extends Fox> extends MoveControl<T> {
    public FoxMoveControl(T fox) {
      super(fox);
    }
    
    public void tick() {
      if (((Fox)this.mob).canMove())
        super.tick(); 
    }
  }
  
  private class StalkPreyGoal extends Goal {
    public StalkPreyGoal() {
      setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }
    
    public boolean canUse() {
      if (Fox.this.isSleeping())
        return false; 
      LivingEntity target = Fox.this.getTarget();
      return (target != null && target.isAlive() && Fox.STALKABLE_PREY.test(target) && Fox.this.distanceToSqr(target) > 36.0D && !Fox.this.isCrouching() && !Fox.this.isInterested() && !Fox.this.jumping);
    }
    
    public void start() {
      Fox.this.setSitting(false);
      Fox.this.setFaceplanted(false);
    }
    
    public void stop() {
      LivingEntity target = Fox.this.getTarget();
      if (target != null && Fox.isPathClear(Fox.this, target)) {
        Fox.this.setIsInterested(true);
        Fox.this.setIsCrouching(true);
        Fox.this.getNavigation().stop();
        Fox.this.getLookControl().setLookAt(target, (float)Fox.this.getMaxHeadYRot(), (float)Fox.this.getMaxHeadXRot());
      } else {
        Fox.this.setIsInterested(false);
        Fox.this.setIsCrouching(false);
      } 
    }
    
    public void tick() {
      LivingEntity target = Fox.this.getTarget();
      if (target == null)
        return; 
      Fox.this.getLookControl().setLookAt(target, (float)Fox.this.getMaxHeadYRot(), (float)Fox.this.getMaxHeadXRot());
      if (Fox.this.distanceToSqr(target) <= 36.0D) {
        Fox.this.setIsInterested(true);
        Fox.this.setIsCrouching(true);
        Fox.this.getNavigation().stop();
      } else {
        Fox.this.getNavigation().moveTo(target, 1.5D);
      } 
    }
  }
  
  private class FoxMeleeAttackGoal extends MeleeAttackGoal {
    public FoxMeleeAttackGoal(double speedModifier, boolean trackTarget) {
      super(Fox.this, speedModifier, trackTarget);
    }
    
    protected void checkAndPerformAttack(LivingEntity target) {
      if (canPerformAttack(target)) {
        resetAttackCooldown();
        this.mob.doHurtTarget(getServerLevel(this.mob), target);
        Fox.this.playSound(SoundEvents.FOX_BITE, 1.0F, 1.0F);
      } 
    }
    
    public void start() {
      Fox.this.setIsInterested(false);
      super.start();
    }
    
    public boolean canUse() {
      return (!Fox.this.isSitting() && !Fox.this.isSleeping() && !Fox.this.isCrouching() && !Fox.this.isFaceplanted() && super.canUse());
    }
  }
  
  private class FoxBreedGoal extends BreedGoal {
    public FoxBreedGoal(Fox this$0, double speedModifier) {
      super(this$0, speedModifier);
    }
    
    public void start() {
      ((Fox)this.animal).clearStates();
      ((Fox)this.partner).clearStates();
      super.start();
    }
    
    protected void breed() {
      Fox offspring = (Fox)this.animal.getBreedOffspring(this.level, this.partner);
      if (offspring == null)
        return; 
      ServerPlayer animalLoveCause = this.animal.getLoveCause();
      ServerPlayer partnerLoveCause = this.partner.getLoveCause();
      ServerPlayer loveCause = animalLoveCause;
      if (animalLoveCause != null) {
        offspring.addTrustedEntity(animalLoveCause);
      } else {
        loveCause = partnerLoveCause;
      } 
      if (partnerLoveCause != null && animalLoveCause != partnerLoveCause)
        offspring.addTrustedEntity(partnerLoveCause); 
      if (loveCause != null) {
        loveCause.awardStat(Stats.ANIMALS_BRED);
        CriteriaTriggers.BRED_ANIMALS.trigger(loveCause, this.animal, this.partner, offspring);
      } 
      this.animal.setAge(6000);
      this.partner.setAge(6000);
      this.animal.resetLove();
      this.partner.resetLove();
      offspring.setAge(-24000);
      offspring.snapTo(this.animal.getX(), this.animal.getY(), this.animal.getZ(), 0.0F, 0.0F);
      this.level.addFreshEntityWithPassengers(offspring);
      this.level.broadcastEntityEvent(this.animal, (byte)18);
      if (this.level.getGameRules().get(GameRules.MOB_DROPS))
        this.level.addFreshEntity(new ExperienceOrb(this.level, this.animal.getX(), this.animal.getY(), this.animal.getZ(), this.animal.getRandom().nextInt(7) + 1)); 
    }
  }
  
  private class DefendTrustedTargetGoal extends NearestAttackableTargetGoal<LivingEntity> {
    private LivingEntity trustedLastHurtBy;
    
    private LivingEntity trustedLastHurt;
    
    private int timestamp;
    
    public DefendTrustedTargetGoal(Class<LivingEntity> targetType, boolean mustSee, boolean mustReach, TargetingConditions.Selector subselector) {
      super(Fox.this, targetType, 10, mustSee, mustReach, subselector);
    }
    
    public boolean canUse() {
      if (this.randomInterval > 0 && this.mob.getRandom().nextInt(this.randomInterval) != 0)
        return false; 
      ServerLevel level = getServerLevel(Fox.this.level());
      for (EntityReference<LivingEntity> trustedReference : Fox.this.getTrustedEntities().toList()) {
        LivingEntity trustedEntity = trustedReference.getEntity(level, LivingEntity.class);
        if (trustedEntity != null) {
          this.trustedLastHurt = trustedEntity;
          this.trustedLastHurtBy = trustedEntity.getLastHurtByMob();
          int timestamp = trustedEntity.getLastHurtByMobTimestamp();
          return (timestamp != this.timestamp && canAttack(this.trustedLastHurtBy, this.targetConditions));
        } 
      } 
      return false;
    }
    
    public void start() {
      setTarget(this.trustedLastHurtBy);
      this.target = this.trustedLastHurtBy;
      if (this.trustedLastHurt != null)
        this.timestamp = this.trustedLastHurt.getLastHurtByMobTimestamp(); 
      Fox.this.playSound(SoundEvents.FOX_AGGRO, 1.0F, 1.0F);
      Fox.this.setDefending(true);
      Fox.this.wakeUp();
      super.start();
    }
  }
  
  private class SeekShelterGoal extends FleeSunGoal {
    private int interval;
    
    public SeekShelterGoal(double speedModifier) {
      super(Fox.this, speedModifier);
      this.interval = reducedTickDelay(100);
    }
    
    public boolean canUse() {
      if (Fox.this.isSleeping() || this.mob.getTarget() != null)
        return false; 
      if (Fox.this.level().isThundering() && Fox.this.level().canSeeSky(this.mob.blockPosition()))
        return setWantedPos(); 
      if (this.interval > 0) {
        this.interval--;
        return false;
      } 
      this.interval = 100;
      BlockPos pos = this.mob.blockPosition();
      return (Fox.this.level().isBrightOutside() && 
        Fox.this.level().canSeeSky(pos) && 
        !((ServerLevel)Fox.this.level()).isVillage(pos) && 
        setWantedPos());
    }
    
    public void start() {
      Fox.this.clearStates();
      super.start();
    }
  }
  
  public class FoxAlertableEntitiesSelector implements TargetingConditions.Selector {
    public boolean test(LivingEntity target, ServerLevel level) {
      if (target instanceof Fox)
        return false; 
      if (target instanceof net.minecraft.world.entity.animal.chicken.Chicken || target instanceof net.minecraft.world.entity.animal.rabbit.Rabbit || target instanceof net.minecraft.world.entity.monster.Monster)
        return true; 
      if (target instanceof TamableAnimal) {
        TamableAnimal tamableAnimal = (TamableAnimal)target;
        return !tamableAnimal.isTame();
      } 
      if (target instanceof Player) {
        Player player = (Player)target;
        if (player.isSpectator() || player.isCreative())
          return false; 
      } 
      if (Fox.this.trusts(target))
        return false; 
      return (!target.isSleeping() && !target.isDiscrete());
    }
  }
  
  private abstract class FoxBehaviorGoal extends Goal {
    private final TargetingConditions alertableTargeting;
    
    private FoxBehaviorGoal() {
      this.alertableTargeting = TargetingConditions.forCombat().range(12.0D).ignoreLineOfSight().selector(new Fox.FoxAlertableEntitiesSelector());
    }
    
    protected boolean hasShelter() {
      BlockPos foxPos = BlockPos.containing(Fox.this.getX(), (Fox.this.getBoundingBox()).maxY, Fox.this.getZ());
      return (!Fox.this.level().canSeeSky(foxPos) && Fox.this.getWalkTargetValue(foxPos) >= 0.0F);
    }
    
    protected boolean alertable() {
      return !getServerLevel(Fox.this.level()).<LivingEntity>getNearbyEntities(LivingEntity.class, this.alertableTargeting, Fox.this, Fox.this.getBoundingBox().inflate(12.0D, 6.0D, 12.0D)).isEmpty();
    }
  }
  
  private class SleepGoal extends FoxBehaviorGoal {
    private static final int WAIT_TIME_BEFORE_SLEEP = reducedTickDelay(140);
    
    private int countdown;
    
    public SleepGoal() {
      this.countdown = Fox.this.random.nextInt(WAIT_TIME_BEFORE_SLEEP);
      setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK, Goal.Flag.JUMP));
    }
    
    public boolean canUse() {
      if (Fox.this.xxa != 0.0F || Fox.this.yya != 0.0F || Fox.this.zza != 0.0F)
        return false; 
      return (canSleep() || Fox.this.isSleeping());
    }
    
    public boolean canContinueToUse() {
      return canSleep();
    }
    
    private boolean canSleep() {
      if (this.countdown > 0) {
        this.countdown--;
        return false;
      } 
      return (Fox.this.level().isBrightOutside() && hasShelter() && !alertable() && !Fox.this.isInPowderSnow);
    }
    
    public void stop() {
      this.countdown = Fox.this.random.nextInt(WAIT_TIME_BEFORE_SLEEP);
      Fox.this.clearStates();
    }
    
    public void start() {
      Fox.this.setSitting(false);
      Fox.this.setIsCrouching(false);
      Fox.this.setIsInterested(false);
      Fox.this.setJumping(false);
      Fox.this.setSleeping(true);
      Fox.this.getNavigation().stop();
      Fox.this.getMoveControl().setWantedPosition(Fox.this.getX(), Fox.this.getY(), Fox.this.getZ(), 0.0D);
    }
  }
  
  private class PerchAndSearchGoal extends FoxBehaviorGoal {
    private double relX;
    
    private double relZ;
    
    private int lookTime;
    
    private int looksRemaining;
    
    public PerchAndSearchGoal() {
      setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }
    
    public boolean canUse() {
      return (Fox.this.getLastHurtByMob() == null && Fox.this.getRandom().nextFloat() < 0.02F && !Fox.this.isSleeping() && Fox.this.getTarget() == null && Fox.this.getNavigation().isDone() && !alertable() && !Fox.this.isPouncing() && !Fox.this.isCrouching());
    }
    
    public boolean canContinueToUse() {
      return (this.looksRemaining > 0);
    }
    
    public void start() {
      resetLook();
      this.looksRemaining = 2 + Fox.this.getRandom().nextInt(3);
      Fox.this.setSitting(true);
      Fox.this.getNavigation().stop();
    }
    
    public void stop() {
      Fox.this.setSitting(false);
    }
    
    public void tick() {
      this.lookTime--;
      if (this.lookTime <= 0) {
        this.looksRemaining--;
        resetLook();
      } 
      Fox.this.getLookControl().setLookAt(Fox.this.getX() + this.relX, Fox.this.getEyeY(), Fox.this.getZ() + this.relZ, (float)Fox.this.getMaxHeadYRot(), (float)Fox.this.getMaxHeadXRot());
    }
    
    private void resetLook() {
      double rnd = 6.283185307179586D * Fox.this.getRandom().nextDouble();
      this.relX = Math.cos(rnd);
      this.relZ = Math.sin(rnd);
      this.lookTime = adjustedTickDelay(80 + Fox.this.getRandom().nextInt(20));
    }
  }
  
  public class FoxEatBerriesGoal extends MoveToBlockGoal {
    private static final int WAIT_TICKS = 40;
    
    protected int ticksWaited;
    
    public FoxEatBerriesGoal(double speedModifier, int searchRange, int verticalSearchRange) {
      super(Fox.this, speedModifier, searchRange, verticalSearchRange);
    }
    
    public double acceptedDistance() {
      return 2.0D;
    }
    
    public boolean shouldRecalculatePath() {
      return (this.tryTicks % 100 == 0);
    }
    
    protected boolean isValidTarget(LevelReader level, BlockPos pos) {
      BlockState blockState = level.getBlockState(pos);
      return ((blockState.is(Blocks.SWEET_BERRY_BUSH) && (Integer)blockState.getValue(SweetBerryBushBlock.AGE) >= 2) || 
        CaveVines.hasGlowBerries(blockState));
    }
    
    public void tick() {
      if (isReachedTarget()) {
        if (this.ticksWaited >= 40) {
          onReachedTarget();
        } else {
          this.ticksWaited++;
        } 
      } else if (!isReachedTarget() && Fox.this.random.nextFloat() < 0.05F) {
        Fox.this.playSound(SoundEvents.FOX_SNIFF, 1.0F, 1.0F);
      } 
      super.tick();
    }
    
    protected void onReachedTarget() {
      if (!getServerLevel(Fox.this.level()).getGameRules().get(GameRules.MOB_GRIEFING))
        return; 
      BlockState state = Fox.this.level().getBlockState(this.blockPos);
      if (state.is(Blocks.SWEET_BERRY_BUSH)) {
        pickSweetBerries(state);
      } else if (CaveVines.hasGlowBerries(state)) {
        pickGlowBerry(state);
      } 
    }
    
    private void pickGlowBerry(BlockState state) {
      CaveVines.use(Fox.this, state, Fox.this.level(), this.blockPos);
    }
    
    private void pickSweetBerries(BlockState state) {
      int age = (Integer)state.getValue(SweetBerryBushBlock.AGE);
      state.setValue(SweetBerryBushBlock.AGE, Integer.valueOf(1));
      int count = 1 + Fox.this.level().getRandom().nextInt(2) + ((age == 3) ? 1 : 0);
      ItemStack heldItem = Fox.this.getItemBySlot(EquipmentSlot.MAINHAND);
      if (heldItem.isEmpty()) {
        Fox.this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.SWEET_BERRIES));
        count--;
      } 
      if (count > 0)
        Block.popResource(Fox.this.level(), this.blockPos, new ItemStack(Items.SWEET_BERRIES, count)); 
      Fox.this.playSound(SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, 1.0F, 1.0F);
      Fox.this.level().setBlock(this.blockPos, state.setValue(SweetBerryBushBlock.AGE, Integer.valueOf(1)), 2);
      Fox.this.level().gameEvent(GameEvent.BLOCK_CHANGE, this.blockPos, GameEvent.Context.of(Fox.this));
    }
    
    public boolean canUse() {
      return (!Fox.this.isSleeping() && super.canUse());
    }
    
    public void start() {
      this.ticksWaited = 0;
      Fox.this.setSitting(false);
      super.start();
    }
  }
  
  public static class FoxGroupData extends AgeableMob.AgeableMobGroupData {
    public final Fox.Variant variant;
    
    public FoxGroupData(Fox.Variant variant) {
      super(false);
      this.variant = variant;
    }
  }
  
  private class FaceplantGoal extends Goal {
    private int countdown;
    
    public FaceplantGoal() {
      setFlags(EnumSet.of(Goal.Flag.LOOK, Goal.Flag.JUMP, Goal.Flag.MOVE));
    }
    
    public boolean canUse() {
      return Fox.this.isFaceplanted();
    }
    
    public boolean canContinueToUse() {
      return (canUse() && this.countdown > 0);
    }
    
    public void start() {
      this.countdown = adjustedTickDelay(40);
    }
    
    public void stop() {
      Fox.this.setFaceplanted(false);
    }
    
    public void tick() {
      this.countdown--;
    }
  }
  
  private class FoxPanicGoal extends PanicGoal {
    public FoxPanicGoal(double speedModifier) {
      super(Fox.this, speedModifier);
    }
    
    public boolean shouldPanic() {
      return (!Fox.this.isDefending() && super.shouldPanic());
    }
  }
  
  private class FoxStrollThroughVillageGoal extends StrollThroughVillageGoal {
    public FoxStrollThroughVillageGoal(int searchRadius, int interval) {
      super(Fox.this, interval);
    }
    
    public void start() {
      Fox.this.clearStates();
      super.start();
    }
    
    public boolean canUse() {
      return (super.canUse() && canFoxMove());
    }
    
    public boolean canContinueToUse() {
      return (super.canContinueToUse() && canFoxMove());
    }
    
    private boolean canFoxMove() {
      return (!Fox.this.isSleeping() && !Fox.this.isSitting() && !Fox.this.isDefending() && Fox.this.getTarget() == null);
    }
  }
  
  private class FoxFloatGoal extends FloatGoal {
    public FoxFloatGoal() {
      super(Fox.this);
    }
    
    public void start() {
      super.start();
      Fox.this.clearStates();
    }
    
    public boolean canUse() {
      return ((Fox.this.isInWater() && Fox.this.getFluidHeight(FluidTags.WATER) > 0.25D) || Fox.this.isInLava());
    }
  }
  
  public class FoxPounceGoal extends JumpGoal {
    public boolean canUse() {
      if (!Fox.this.isFullyCrouched())
        return false; 
      LivingEntity target = Fox.this.getTarget();
      if (target == null || !target.isAlive())
        return false; 
      if (target.getMotionDirection() != target.getDirection())
        return false; 
      boolean hasClearPath = Fox.isPathClear(Fox.this, target);
      if (!hasClearPath) {
        Fox.this.getNavigation().createPath(target, 0);
        Fox.this.setIsCrouching(false);
        Fox.this.setIsInterested(false);
      } 
      return hasClearPath;
    }
    
    public boolean canContinueToUse() {
      LivingEntity target = Fox.this.getTarget();
      if (target == null || !target.isAlive())
        return false; 
      double yd = (Fox.this.getDeltaMovement()).y;
      return ((yd * yd >= 0.05000000074505806D || Math.abs(Fox.this.getXRot()) >= 15.0F || !Fox.this.onGround()) && !Fox.this.isFaceplanted());
    }
    
    public boolean isInterruptable() {
      return false;
    }
    
    public void start() {
      Fox.this.setJumping(true);
      Fox.this.setIsPouncing(true);
      Fox.this.setIsInterested(false);
      LivingEntity target = Fox.this.getTarget();
      if (target != null) {
        Fox.this.getLookControl().setLookAt(target, 60.0F, 30.0F);
        Vec3 uv = new Vec3(target.getX() - Fox.this.getX(), target.getY() - Fox.this.getY(), target.getZ() - Fox.this.getZ()).normalize();
        Fox.this.setDeltaMovement(Fox.this.getDeltaMovement().add(uv.x * 0.8D, 0.9D, uv.z * 0.8D));
      } 
      Fox.this.getNavigation().stop();
    }
    
    public void stop() {
      Fox.this.setIsCrouching(false);
      Fox.this.crouchAmount = 0.0F;
      Fox.this.crouchAmountO = 0.0F;
      Fox.this.setIsInterested(false);
      Fox.this.setIsPouncing(false);
    }
    
    public void tick() {
      LivingEntity target = Fox.this.getTarget();
      if (target != null)
        Fox.this.getLookControl().setLookAt(target, 60.0F, 30.0F); 
      if (!Fox.this.isFaceplanted()) {
        Vec3 movement = Fox.this.getDeltaMovement();
        if (movement.y * movement.y < 0.029999999329447746D && Fox.this.getXRot() != 0.0F) {
          Fox.this.setXRot(Mth.rotLerp(0.2F, Fox.this.getXRot(), 0.0F));
        } else {
          double direction = movement.horizontalDistance();
          float upwardsBias = (Fox.this.jumping && movement.y > 0.0D) ? 6.5F : 1.0F;
          double biasedY = movement.y * (double)upwardsBias;
          double len = Math.sqrt(direction * direction + biasedY * biasedY);
          if (len > 9.999999747378752E-6D) {
            double rotation = Math.signum(-biasedY) * Math.acos(direction / len) * 57.2957763671875D;
            Fox.this.setXRot((float)rotation);
          } 
        } 
      } 
      if (target != null && Fox.this.distanceTo(target) <= 2.0F) {
        Fox.this.doHurtTarget(getServerLevel(Fox.this.level()), target);
      } else if (Fox.this.getXRot() > 0.0F && Fox.this.onGround() && (float)(Fox.this.getDeltaMovement()).y != 0.0F && 
        Fox.this.level().getBlockState(Fox.this.blockPosition()).is(Blocks.SNOW)) {
        Fox.this.setXRot(60.0F);
        Fox.this.setTarget(null);
        Fox.this.setFaceplanted(true);
      } 
    }
  }
  
  public Vec3 getLeashOffset() {
    return new Vec3(0.0D, (double)(0.55F * getEyeHeight()), (double)(getBbWidth() * 0.4F));
  }
  
  public class FoxLookControl extends LookControl {
    public FoxLookControl() {
      super(Fox.this);
    }
    
    public void tick() {
      if (!Fox.this.isSleeping())
        super.tick(); 
    }
    
    protected boolean resetXRotOnTick() {
      return (!Fox.this.isPouncing() && !Fox.this.isCrouching() && !Fox.this.isInterested() && !Fox.this.isFaceplanted());
    }
  }
  
  private static class FoxFollowParentGoal extends FollowParentGoal {
    private final Fox fox;
    
    public FoxFollowParentGoal(Fox fox, double speedModifier) {
      super(fox, speedModifier);
      this.fox = fox;
    }
    
    public boolean canUse() {
      return (!this.fox.isDefending() && super.canUse());
    }
    
    public boolean canContinueToUse() {
      return (!this.fox.isDefending() && super.canContinueToUse());
    }
    
    public void start() {
      this.fox.clearStates();
      super.start();
    }
  }
  
  private class FoxLookAtPlayerGoal extends LookAtPlayerGoal {
    public FoxLookAtPlayerGoal(Mob mob, Class<? extends LivingEntity> lookAtType, float lookDistance) {
      super(mob, lookAtType, lookDistance);
    }
    
    public boolean canUse() {
      return (super.canUse() && !Fox.this.isFaceplanted() && !Fox.this.isInterested());
    }
    
    public boolean canContinueToUse() {
      return (super.canContinueToUse() && !Fox.this.isFaceplanted() && !Fox.this.isInterested());
    }
  }
}
