package net.minecraft.world.entity.animal.axolotl;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.UnmodifiableIterator;
import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.IntFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.BinaryAnimator;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.EasingType;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.util.Util;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.Bucketable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.entity.EntityAttachments;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.SmoothSwimmingLookControl;
import net.minecraft.world.entity.ai.control.SmoothSwimmingMoveControl;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.navigation.AmphibiousPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.sensing.SensorType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public class Axolotl extends Animal implements Bucketable {
  public static final int TOTAL_PLAYDEAD_TIME = 200;
  
  private static final int POSE_ANIMATION_TICKS = 10;
  
  private static final Brain.Provider<Axolotl> BRAIN_PROVIDER = Brain.provider(
      (Collection)List.of(SensorType.NEAREST_LIVING_ENTITIES, SensorType.NEAREST_ADULT, SensorType.HURT_BY, SensorType.AXOLOTL_ATTACKABLES, SensorType.FOOD_TEMPTATIONS), paramAxolotl -> 





      
      AxolotlAi.getActivities());
  
  private static final EntityDataAccessor<Integer> DATA_VARIANT = SynchedEntityData.defineId(Axolotl.class, EntityDataSerializers.INT);
  
  private static final EntityDataAccessor<Boolean> DATA_PLAYING_DEAD = SynchedEntityData.defineId(Axolotl.class, EntityDataSerializers.BOOLEAN);
  
  private static final EntityDataAccessor<Boolean> FROM_BUCKET = SynchedEntityData.defineId(Axolotl.class, EntityDataSerializers.BOOLEAN);
  
  public static final double PLAYER_REGEN_DETECTION_RANGE = 20.0D;
  
  public static final int RARE_VARIANT_CHANCE = 1200;
  
  private static final int AXOLOTL_TOTAL_AIR_SUPPLY = 6000;
  
  public static final String VARIANT_TAG = "Variant";
  
  private static final int REHYDRATE_AIR_SUPPLY = 1800;
  
  private static final int REGEN_BUFF_MAX_DURATION = 2400;
  
  private static final boolean DEFAULT_FROM_BUCKET = false;
  
  public final BinaryAnimator playingDeadAnimator = new BinaryAnimator(10, EasingType.IN_OUT_SINE);
  
  public final BinaryAnimator inWaterAnimator = new BinaryAnimator(10, EasingType.IN_OUT_SINE);
  
  public final BinaryAnimator onGroundAnimator = new BinaryAnimator(10, EasingType.IN_OUT_SINE);
  
  public final BinaryAnimator movingAnimator = new BinaryAnimator(10, EasingType.IN_OUT_SINE);
  
  public final AnimationState swimAnimationState = new AnimationState();
  
  public final AnimationState walkAnimationState = new AnimationState();
  
  public final AnimationState walkUnderWaterAnimationState = new AnimationState();
  
  public final AnimationState idleUnderWaterAnimationState = new AnimationState();
  
  public final AnimationState idleUnderWaterOnGroundAnimationState = new AnimationState();
  
  public final AnimationState idleOnGroundAnimationState = new AnimationState();
  
  public final AnimationState playDeadAnimationState = new AnimationState();
  
  private final ImmutableList<AnimationState> ALL_ANIMATIONS = ImmutableList.of(this.swimAnimationState, this.walkAnimationState, this.walkUnderWaterAnimationState, this.idleUnderWaterAnimationState, this.idleUnderWaterOnGroundAnimationState, this.idleOnGroundAnimationState, this.playDeadAnimationState);
  
  private static final EntityDimensions BABY_DIMENSIONS = EntityDimensions.scalable(0.375F, 0.21F)
    .withEyeHeight(0.09375F)
    .withAttachments(EntityAttachments.builder()
      .attach(EntityAttachment.PASSENGER, 0.0F, 0.1875F, 0.0F));
  
  private static final int REGEN_BUFF_BASE_DURATION = 100;
  
  public enum Variant implements StringRepresentable {
    LUCY(0, "lucy", true),
    WILD(1, "wild", true),
    GOLD(2, "gold", true),
    CYAN(3, "cyan", true),
    BLUE(4, "blue", false);
    
    public static final Variant DEFAULT = LUCY;
    
    private static final IntFunction<Variant> BY_ID = ByIdMap.continuous(Variant::getId, values(), ByIdMap.OutOfBoundsStrategy.ZERO);
    
    public static final StreamCodec<ByteBuf, Variant> STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, Variant::getId);
    
    public static final Codec<Variant> CODEC = StringRepresentable.fromEnum(Variant::values);
    
    @Deprecated
    public static final Codec<Variant> LEGACY_CODEC = Codec.INT.xmap(BY_ID::apply, Variant::getId);
    
    private final int id;
    
    private final String name;
    
    private final boolean common;
    
    static {
      Objects.requireNonNull(BY_ID);
    }
    
    Variant(int id, String name, boolean common) {
      this.id = id;
      this.name = name;
      this.common = common;
    }
    
    public int getId() {
      return this.id;
    }
    
    public String getName() {
      return this.name;
    }
    
    public String getSerializedName() {
      return this.name;
    }
    
    public static Variant byId(int id) {
      return BY_ID.apply(id);
    }
    
    public static Variant getCommonSpawnVariant(RandomSource random) {
      return getSpawnVariant(random, true);
    }
    
    public static Variant getRareSpawnVariant(RandomSource random) {
      return getSpawnVariant(random, false);
    }
    
    private static Variant getSpawnVariant(RandomSource random, boolean common) {
      Variant[] validVariants = (Variant[])Arrays.<Variant>stream(values()).filter(v -> (v.common == common)).toArray(x$0 -> new Variant[x$0]);
      return Util.<Variant>getRandom(validVariants, random);
    }
  }
  
  public Axolotl(EntityType<? extends Axolotl> type, Level level) {
    super((EntityType)type, level);
    setPathfindingMalus(PathType.WATER, 0.0F);
    this.moveControl = new AxolotlMoveControl(this);
    this.lookControl = new AxolotlLookControl(this, 20);
  }
  
  public float getWalkTargetValue(BlockPos pos, LevelReader level) {
    return 0.0F;
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    super.defineSynchedData(entityData);
    entityData.define(DATA_VARIANT, Integer.valueOf(0));
    entityData.define(DATA_PLAYING_DEAD, Boolean.valueOf(false));
    entityData.define(FROM_BUCKET, Boolean.valueOf(false));
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    output.store("Variant", Variant.LEGACY_CODEC, getVariant());
    output.putBoolean("FromBucket", fromBucket());
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    setVariant(input.<Variant>read("Variant", Variant.LEGACY_CODEC).orElse(Variant.DEFAULT));
    setFromBucket(input.getBooleanOr("FromBucket", false));
  }
  
  public void playAmbientSound() {
    if (isPlayingDead())
      return; 
    super.playAmbientSound();
  }
  
  public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason, SpawnGroupData groupData) {
    boolean isBaby = false;
    if (spawnReason == EntitySpawnReason.BUCKET)
      return groupData; 
    RandomSource random = level.getRandom();
    if (groupData instanceof AxolotlGroupData) {
      if (((AxolotlGroupData)groupData).getGroupSize() >= 2)
        isBaby = true; 
    } else {
      groupData = new AxolotlGroupData(new Variant[] { Variant.getCommonSpawnVariant(random), Variant.getCommonSpawnVariant(random) });
    } 
    setVariant(((AxolotlGroupData)groupData).getVariant(random));
    if (isBaby)
      setAge(-24000); 
    return super.finalizeSpawn(level, difficulty, spawnReason, groupData);
  }
  
  public void baseTick() {
    int airSupply = getAirSupply();
    super.baseTick();
    if (!isNoAi()) {
      Level level = level();
      if (level instanceof ServerLevel) {
        ServerLevel serverLevel = (ServerLevel)level;
        handleAirSupply(serverLevel, airSupply);
      } 
    } 
    if (level().isClientSide())
      if (isBaby()) {
        tickBabyAnimations();
      } else {
        tickAdultAnimations();
      }  
  }
  
  private void tickBabyAnimations() {
    boolean isPlayingDead = isPlayingDead();
    boolean isInWater = isInWater();
    boolean onGround = onGround();
    boolean isMoving = (this.walkAnimation.isMoving() || getXRot() != this.xRotO || getYRot() != this.yRotO);
    this.movingAnimator.tick(isMoving);
    if (isPlayingDead) {
      soloAnimation(this.playDeadAnimationState);
      return;
    } 
    if (isMoving) {
      if (isInWater && !onGround) {
        soloAnimation(this.swimAnimationState);
      } else if (!isInWater && onGround) {
        soloAnimation(this.walkAnimationState);
      } else {
        soloAnimation(this.walkUnderWaterAnimationState);
      } 
    } else if (isInWater && !onGround) {
      soloAnimation(this.idleUnderWaterAnimationState);
    } else if (isInWater && onGround) {
      soloAnimation(this.idleUnderWaterOnGroundAnimationState);
    } else {
      soloAnimation(this.idleOnGroundAnimationState);
    } 
  }
  
  private void soloAnimation(AnimationState toStart) {
    for (UnmodifiableIterator<AnimationState> unmodifiableIterator = this.ALL_ANIMATIONS.iterator(); unmodifiableIterator.hasNext(); ) {
      AnimationState animation = unmodifiableIterator.next();
      if (animation == toStart) {
        animation.startIfStopped(this.tickCount);
        continue;
      } 
      animation.stop();
    } 
  }
  
  private void tickAdultAnimations() {
    AxolotlAnimationState animationState;
    if (isPlayingDead()) {
      animationState = AxolotlAnimationState.PLAYING_DEAD;
    } else if (isInWater()) {
      animationState = AxolotlAnimationState.IN_WATER;
    } else if (onGround()) {
      animationState = AxolotlAnimationState.ON_GROUND;
    } else {
      animationState = AxolotlAnimationState.IN_AIR;
    } 
    this.playingDeadAnimator.tick((animationState == AxolotlAnimationState.PLAYING_DEAD));
    this.inWaterAnimator.tick((animationState == AxolotlAnimationState.IN_WATER));
    this.onGroundAnimator.tick((animationState == AxolotlAnimationState.ON_GROUND));
    boolean isMoving = (this.walkAnimation.isMoving() || 
      getXRot() != this.xRotO || 
      getYRot() != this.yRotO);
    this.movingAnimator.tick(isMoving);
  }
  
  protected void handleAirSupply(ServerLevel level, int preTickAirSupply) {
    if (isAlive() && !isInWaterOrRain()) {
      setAirSupply(preTickAirSupply - 1);
      if (shouldTakeDrowningDamage()) {
        setAirSupply(0);
        hurtServer(level, damageSources().dryOut(), 2.0F);
      } 
    } else {
      setAirSupply(getMaxAirSupply());
    } 
  }
  
  public void rehydrate() {
    int newAirSupply = getAirSupply() + 1800;
    setAirSupply(Math.min(newAirSupply, getMaxAirSupply()));
  }
  
  public int getMaxAirSupply() {
    return 6000;
  }
  
  public Variant getVariant() {
    return Variant.byId(this.entityData.get(DATA_VARIANT).intValue());
  }
  
  private void setVariant(Variant variant) {
    this.entityData.set(DATA_VARIANT, Integer.valueOf(variant.getId()));
  }
  
  public <T> T get(DataComponentType<? extends T> type) {
    if (type == DataComponents.AXOLOTL_VARIANT)
      return castComponentValue(type, getVariant()); 
    return super.get(type);
  }
  
  protected void applyImplicitComponents(DataComponentGetter components) {
    applyImplicitComponentIfPresent(components, DataComponents.AXOLOTL_VARIANT);
    super.applyImplicitComponents(components);
  }
  
  protected <T> boolean applyImplicitComponent(DataComponentType<T> type, T value) {
    if (type == DataComponents.AXOLOTL_VARIANT) {
      setVariant(Axolotl.<Variant>castComponentValue(DataComponents.AXOLOTL_VARIANT, value));
      return true;
    } 
    return super.applyImplicitComponent(type, value);
  }
  
  private static boolean useRareVariant(RandomSource random) {
    return (random.nextInt(1200) == 0);
  }
  
  public boolean checkSpawnObstruction(LevelReader level) {
    return level.isUnobstructed(this);
  }
  
  public boolean isPushedByFluid() {
    return false;
  }
  
  public void setPlayingDead(boolean playingDead) {
    this.entityData.set(DATA_PLAYING_DEAD, Boolean.valueOf(playingDead));
  }
  
  public boolean isPlayingDead() {
    return this.entityData.get(DATA_PLAYING_DEAD);
  }
  
  public boolean fromBucket() {
    return this.entityData.get(FROM_BUCKET);
  }
  
  public void setFromBucket(boolean fromBucket) {
    this.entityData.set(FROM_BUCKET, Boolean.valueOf(fromBucket));
  }
  
  public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
    Axolotl baby = EntityTypes.AXOLOTL.create(level, EntitySpawnReason.BREEDING);
    if (baby != null) {
      Variant variant;
      if (useRareVariant(this.random)) {
        variant = Variant.getRareSpawnVariant(this.random);
      } else {
        variant = this.random.nextBoolean() ? getVariant() : ((Axolotl)partner).getVariant();
      } 
      baby.setVariant(variant);
      baby.setPersistenceRequired();
    } 
    return baby;
  }
  
  public boolean isFood(ItemStack itemStack) {
    return itemStack.is(ItemTags.AXOLOTL_FOOD);
  }
  
  public boolean canBeLeashed() {
    return true;
  }
  
  protected void customServerAiStep(ServerLevel level) {
    ProfilerFiller profiler = Profiler.get();
    profiler.push("axolotlBrain");
    getBrain().tick(level, this);
    profiler.pop();
    profiler.push("axolotlActivityUpdate");
    AxolotlAi.updateActivity(this);
    profiler.pop();
    if (!isNoAi()) {
      Optional<Integer> playDeadTicks = getBrain().getMemory(MemoryModuleType.PLAY_DEAD_TICKS);
      setPlayingDead((playDeadTicks.isPresent() && playDeadTicks.get() > 0));
    } 
  }
  
  public static AttributeSupplier.Builder createAttributes() {
    return Animal.createAnimalAttributes()
      .add(Attributes.MAX_HEALTH, 14.0D)
      .add(Attributes.MOVEMENT_SPEED, 1.0D)
      .add(Attributes.ATTACK_DAMAGE, 2.0D)
      .add(Attributes.STEP_HEIGHT, 1.0D);
  }
  
  protected PathNavigation createNavigation(Level level) {
    return new AmphibiousPathNavigation(this, level);
  }
  
  public void playAttackSound() {
    playSound(SoundEvents.AXOLOTL_ATTACK, 1.0F, 1.0F);
  }
  
  public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
    float currentHealth = getHealth();
    if (!isNoAi() && 
      this.random.nextInt(3) == 0 && (
      (float)this.random.nextInt(3) < damage || currentHealth / getMaxHealth() < 0.5F) && damage < currentHealth && 
      
      isInWater() && (
      source.getEntity() != null || source.getDirectEntity() != null) && 
      !isPlayingDead())
      this.brain.setMemory(MemoryModuleType.PLAY_DEAD_TICKS, Integer.valueOf(200)); 
    return super.hurtServer(level, source, damage);
  }
  
  public int getMaxHeadXRot() {
    return 1;
  }
  
  public int getMaxHeadYRot() {
    return 1;
  }
  
  public InteractionResult mobInteract(Player player, InteractionHand hand) {
    return Bucketable.bucketMobPickup(player, hand, this).orElse(super.mobInteract(player, hand));
  }
  
  public void saveToBucketTag(ItemStack bucket) {
    Bucketable.saveDefaultDataToBucketTag(this, bucket);
    bucket.copyFrom(DataComponents.AXOLOTL_VARIANT, this);
    CustomData.update(DataComponents.BUCKET_ENTITY_DATA, bucket, tag -> {
          tag.putInt("Age", getAge());
          tag.putBoolean("AgeLocked", isAgeLocked());
          Brain<?> brain = getBrain();
          if (brain.hasMemoryValue(MemoryModuleType.HAS_HUNTING_COOLDOWN))
            tag.putLong("HuntingCooldown", brain.getTimeUntilExpiry(MemoryModuleType.HAS_HUNTING_COOLDOWN)); 
        });
  }
  
  public void loadFromBucketTag(CompoundTag tag) {
    Bucketable.loadDefaultDataFromBucketTag(this, tag);
    setAge(tag.getIntOr("Age", 0));
    setAgeLocked(tag.getBooleanOr("AgeLocked", false));
    tag.getLong("HuntingCooldown").ifPresentOrElse(huntingCooldown -> 
        getBrain().setMemoryWithExpiry(MemoryModuleType.HAS_HUNTING_COOLDOWN, Boolean.valueOf(true), tag.getLongOr("HuntingCooldown", 0L)), () -> 
        getBrain().setMemory(MemoryModuleType.HAS_HUNTING_COOLDOWN, Optional.empty()));
  }
  
  public ItemStack getBucketItemStack() {
    return new ItemStack(Items.AXOLOTL_BUCKET);
  }
  
  public SoundEvent getPickupSound() {
    return SoundEvents.BUCKET_FILL_AXOLOTL;
  }
  
  public boolean canBeSeenAsEnemy() {
    return (!isPlayingDead() && super.canBeSeenAsEnemy());
  }
  
  public static void onStopAttacking(ServerLevel level, Axolotl body, LivingEntity target) {
    if (target.isDeadOrDying()) {
      DamageSource lastDamageSource = target.getLastDamageSource();
      if (lastDamageSource != null) {
        Entity entity = lastDamageSource.getEntity();
        if (entity instanceof Player) {
          Player player = (Player)entity;
          List<Player> playersInRange = level.getEntitiesOfClass(Player.class, body.getBoundingBox().inflate(20.0D));
          if (playersInRange.contains(player))
            body.applySupportingEffects(player); 
        } 
      } 
    } 
  }
  
  public void applySupportingEffects(Player player) {
    MobEffectInstance regenEffect = player.getEffect(MobEffects.REGENERATION);
    if (regenEffect == null || regenEffect.endsWithin(2399)) {
      int previousDuration = (regenEffect != null) ? regenEffect.getDuration() : 0;
      int regenDuration = Math.min(2400, 100 + previousDuration);
      player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, regenDuration, 0), this);
    } 
    player.removeEffect(MobEffects.MINING_FATIGUE);
  }
  
  public boolean requiresCustomPersistence() {
    return (super.requiresCustomPersistence() || fromBucket());
  }
  
  protected SoundEvent getHurtSound(DamageSource source) {
    return SoundEvents.AXOLOTL_HURT;
  }
  
  protected SoundEvent getDeathSound() {
    return SoundEvents.AXOLOTL_DEATH;
  }
  
  protected SoundEvent getAmbientSound() {
    return isInWater() ? SoundEvents.AXOLOTL_IDLE_WATER : SoundEvents.AXOLOTL_IDLE_AIR;
  }
  
  protected SoundEvent getSwimSplashSound() {
    return SoundEvents.AXOLOTL_SPLASH;
  }
  
  protected SoundEvent getSwimSound() {
    return SoundEvents.AXOLOTL_SWIM;
  }
  
  protected Brain<Axolotl> makeBrain(Brain.Packed packedBrain) {
    return BRAIN_PROVIDER.makeBrain(this, packedBrain);
  }
  
  public Brain<Axolotl> getBrain() {
    return (Brain)super.getBrain();
  }
  
  protected void travelInWater(Vec3 input, double baseGravity, boolean isFalling, double oldY) {
    moveRelative(getSpeed(), input);
    move(MoverType.SELF, getDeltaMovement());
    setDeltaMovement(getDeltaMovement().scale(0.9D));
  }
  
  protected void usePlayerItem(Player player, InteractionHand hand, ItemStack itemStack) {
    if (itemStack.is(Items.TROPICAL_FISH_BUCKET)) {
      player.setItemInHand(hand, ItemUtils.createFilledResult(itemStack, player, new ItemStack(Items.WATER_BUCKET)));
    } else {
      super.usePlayerItem(player, hand, itemStack);
    } 
  }
  
  public boolean removeWhenFarAway(double distSqr) {
    return (!fromBucket() && !hasCustomName());
  }
  
  public LivingEntity getTarget() {
    return getTargetFromBrain();
  }
  
  public static boolean checkAxolotlSpawnRules(EntityType<? extends LivingEntity> type, ServerLevelAccessor level, EntitySpawnReason spawnReason, BlockPos pos, RandomSource random) {
    return level.getBlockState(pos.below()).is(BlockTags.AXOLOTLS_SPAWNABLE_ON);
  }
  
  private static class AxolotlMoveControl<T extends Axolotl> extends SmoothSwimmingMoveControl<T> {
    public AxolotlMoveControl(T axolotl) {
      super(axolotl, 85, 10, 0.1F, 0.5F, false);
    }
    
    public void tick() {
      if (!((Axolotl)this.mob).isPlayingDead())
        super.tick(); 
    }
  }
  
  private class AxolotlLookControl extends SmoothSwimmingLookControl {
    public AxolotlLookControl(Axolotl axolotl, int maxYRotFromCenter) {
      super(axolotl, maxYRotFromCenter);
    }
    
    public void tick() {
      if (!Axolotl.this.isPlayingDead())
        super.tick(); 
    }
  }
  
  public static class AxolotlGroupData extends AgeableMob.AgeableMobGroupData {
    public final Axolotl.Variant[] types;
    
    public AxolotlGroupData(Axolotl.Variant... types) {
      super(false);
      this.types = types;
    }
    
    public Axolotl.Variant getVariant(RandomSource random) {
      return this.types[random.nextInt(this.types.length)];
    }
  }
  
  public EntityDimensions getDefaultDimensions(Pose pose) {
    return isBaby() ? BABY_DIMENSIONS : super.getDefaultDimensions(pose);
  }
  
  public enum AxolotlAnimationState {
    PLAYING_DEAD, IN_WATER, ON_GROUND, IN_AIR;
  }
}
