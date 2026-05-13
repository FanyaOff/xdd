package net.minecraft.world.entity.animal.camel;

import com.google.common.annotations.VisibleForTesting;
import java.util.Collection;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.ai.control.LookControl;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.sensing.SensorType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

public class Camel extends AbstractHorse {
  public static final float BABY_SCALE = 0.6F;
  
  public static final int DASH_COOLDOWN_TICKS = 55;
  
  public static final int MAX_HEAD_Y_ROT = 30;
  
  private static final float RUNNING_SPEED_BONUS = 0.1F;
  
  private static final float DASH_VERTICAL_MOMENTUM = 1.4285F;
  
  private static final float DASH_HORIZONTAL_MOMENTUM = 22.2222F;
  
  private static final int DASH_MINIMUM_DURATION_TICKS = 5;
  
  private static final int SITDOWN_DURATION_TICKS = 40;
  
  private static final int STANDUP_DURATION_TICKS = 52;
  
  private static final int IDLE_MINIMAL_DURATION_TICKS = 80;
  
  private static final float SITTING_HEIGHT_DIFFERENCE = 1.43F;
  
  private static final long DEFAULT_LAST_POSE_CHANGE_TICK = 0L;
  
  private static final Brain.Provider<Camel> BRAIN_PROVIDER = Brain.provider(
      (Collection)List.of(SensorType.NEAREST_LIVING_ENTITIES, SensorType.HURT_BY, SensorType.FOOD_TEMPTATIONS, SensorType.NEAREST_ADULT), paramCamel -> 




      
      CamelAi.getActivities());
  
  public static final EntityDataAccessor<Boolean> DASH = SynchedEntityData.defineId(Camel.class, EntityDataSerializers.BOOLEAN);
  
  public static final EntityDataAccessor<Long> LAST_POSE_CHANGE_TICK = SynchedEntityData.defineId(Camel.class, EntityDataSerializers.LONG);
  
  public final AnimationState sitAnimationState = new AnimationState();
  
  public final AnimationState sitPoseAnimationState = new AnimationState();
  
  public final AnimationState sitUpAnimationState = new AnimationState();
  
  public final AnimationState idleAnimationState = new AnimationState();
  
  public final AnimationState dashAnimationState = new AnimationState();
  
  private static final EntityDimensions BABY_STANDING_DIMENSIONS = EntityDimensions.scalable(0.95F, 1.4F).withEyeHeight(1.38F);
  
  private static final EntityDimensions BABY_SITTING_DIMENSIONS = EntityDimensions.scalable(0.95F, 0.425F).withEyeHeight(0.41F);
  
  private static final EntityDimensions ADULT_SITTING_DIMENSIONS = EntityDimensions.scalable(EntityTypes.CAMEL.getWidth(), EntityTypes.CAMEL.getHeight() - 1.43F).withEyeHeight(0.845F);
  
  private int dashCooldown = 0;
  
  private int idleAnimationTimeout = 0;
  
  public Camel(EntityType<? extends Camel> type, Level level) {
    super((EntityType)type, level);
    this.moveControl = new CamelMoveControl(this);
    this.lookControl = new CamelLookControl();
    GroundPathNavigation navigation = (GroundPathNavigation)getNavigation();
    navigation.setCanFloat(true);
    navigation.setCanWalkOverFences(true);
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    output.putLong("LastPoseTick", this.entityData.get(LAST_POSE_CHANGE_TICK).longValue());
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    long poseTick = input.getLongOr("LastPoseTick", 0L);
    if (poseTick < 0L)
      setPose(Pose.SITTING); 
    resetLastPoseChangeTick(poseTick);
  }
  
  public static AttributeSupplier.Builder createAttributes() {
    return createBaseHorseAttributes()
      .add(Attributes.MAX_HEALTH, 32.0D)
      .add(Attributes.MOVEMENT_SPEED, 0.09000000357627869D)
      .add(Attributes.JUMP_STRENGTH, 0.41999998688697815D)
      .add(Attributes.STEP_HEIGHT, 1.5D);
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    super.defineSynchedData(entityData);
    entityData.define(DASH, Boolean.valueOf(false));
    entityData.define(LAST_POSE_CHANGE_TICK, Long.valueOf(0L));
  }
  
  public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason, SpawnGroupData groupData) {
    CamelAi.initMemories(this, level.getRandom());
    resetLastPoseChangeTickToFullStand(level.getLevel().getGameTime());
    return super.finalizeSpawn(level, difficulty, spawnReason, groupData);
  }
  
  public static boolean checkCamelSpawnRules(EntityType<Camel> type, LevelAccessor level, EntitySpawnReason spawnReason, BlockPos pos, RandomSource random) {
    return (level.getBlockState(pos.below()).is(BlockTags.CAMELS_SPAWNABLE_ON) && isBrightEnoughToSpawn(level, pos));
  }
  
  protected Brain<Camel> makeBrain(Brain.Packed packedBrain) {
    return BRAIN_PROVIDER.makeBrain(this, packedBrain);
  }
  
  public Brain<Camel> getBrain() {
    return (Brain)super.getBrain();
  }
  
  protected void registerGoals() {}
  
  public EntityDimensions getDefaultDimensions(Pose pose) {
    return (pose == Pose.SITTING) ? (isBaby() ? BABY_SITTING_DIMENSIONS : ADULT_SITTING_DIMENSIONS) : (isBaby() ? BABY_STANDING_DIMENSIONS : super.getDefaultDimensions(pose));
  }
  
  protected void customServerAiStep(ServerLevel level) {
    ProfilerFiller profiler = Profiler.get();
    profiler.push("camelBrain");
    Brain<Camel> brain = getBrain();
    brain.tick(level, this);
    profiler.pop();
    profiler.push("camelActivityUpdate");
    CamelAi.updateActivity(this);
    profiler.pop();
    super.customServerAiStep(level);
  }
  
  public void tick() {
    super.tick();
    if (isDashing() && this.dashCooldown < 50 && (onGround() || isInLiquid() || isPassenger()))
      setDashing(false); 
    if (this.dashCooldown > 0) {
      this.dashCooldown--;
      if (this.dashCooldown == 0)
        level().playSound(null, blockPosition(), getDashReadySound(), SoundSource.NEUTRAL, 1.0F, 1.0F); 
    } 
    if (level().isClientSide())
      setupAnimationStates(); 
    if (refuseToMove())
      clampHeadRotationToBody(); 
    if (isCamelSitting() && isInWater())
      standUpInstantly(); 
  }
  
  private void setupAnimationStates() {
    if (this.idleAnimationTimeout <= 0) {
      this.idleAnimationTimeout = this.random.nextInt(40) + 80;
      this.idleAnimationState.start(this.tickCount);
    } else {
      this.idleAnimationTimeout--;
    } 
    if (isCamelVisuallySitting()) {
      this.sitUpAnimationState.stop();
      this.dashAnimationState.stop();
      if (isVisuallySittingDown()) {
        this.sitAnimationState.startIfStopped(this.tickCount);
        this.sitPoseAnimationState.stop();
      } else {
        this.sitAnimationState.stop();
        this.sitPoseAnimationState.startIfStopped(this.tickCount);
      } 
    } else {
      this.sitAnimationState.stop();
      this.sitPoseAnimationState.stop();
      this.dashAnimationState.animateWhen(isDashing(), this.tickCount);
      this.sitUpAnimationState.animateWhen((isInPoseTransition() && getPoseTime() >= 0L), this.tickCount);
    } 
  }
  
  protected void updateWalkAnimation(float distance) {
    float targetSpeed;
    if (getPose() == Pose.STANDING && !this.dashAnimationState.isStarted()) {
      targetSpeed = Math.min(distance * 6.0F, 1.0F);
    } else {
      targetSpeed = 0.0F;
    } 
    this.walkAnimation.update(targetSpeed, 0.2F, isBaby() ? 3.0F : 1.0F);
  }
  
  public void travel(Vec3 input) {
    if (refuseToMove() && onGround()) {
      setDeltaMovement(getDeltaMovement().multiply(0.0D, 1.0D, 0.0D));
      input = input.multiply(0.0D, 1.0D, 0.0D);
    } 
    super.travel(input);
  }
  
  protected void tickRidden(Player controller, Vec3 riddenInput) {
    super.tickRidden(controller, riddenInput);
    if (controller.zza > 0.0F && 
      isCamelSitting() && !isInPoseTransition())
      standUp(); 
  }
  
  public boolean refuseToMove() {
    return (isCamelSitting() || isInPoseTransition());
  }
  
  protected float getRiddenSpeed(Player controller) {
    float movementBonus = (controller.isSprinting() && getJumpCooldown() == 0) ? 0.1F : 0.0F;
    return (float)getAttributeValue(Attributes.MOVEMENT_SPEED) + movementBonus;
  }
  
  protected Vec2 getRiddenRotation(LivingEntity controller) {
    if (refuseToMove())
      return new Vec2(getXRot(), getYRot()); 
    return super.getRiddenRotation(controller);
  }
  
  protected Vec3 getRiddenInput(Player controller, Vec3 selfInput) {
    if (refuseToMove())
      return Vec3.ZERO; 
    return super.getRiddenInput(controller, selfInput);
  }
  
  public boolean canJump() {
    return (!refuseToMove() && super.canJump());
  }
  
  public void onPlayerJump(int jumpAmount) {
    if (!isSaddled() || this.dashCooldown > 0 || !onGround())
      return; 
    super.onPlayerJump(jumpAmount);
  }
  
  public boolean canSprint() {
    return true;
  }
  
  protected void executeRidersJump(float amount, Vec3 input) {
    double jumpMomentum = (double)getJumpPower();
    addDeltaMovement(getLookAngle().multiply(1.0D, 0.0D, 1.0D).normalize()
        .scale((double)(22.2222F * amount) * getAttributeValue(Attributes.MOVEMENT_SPEED) * (double)getBlockSpeedFactor())
        .add(0.0D, (double)(1.4285F * amount) * jumpMomentum, 0.0D));
    this.dashCooldown = 55;
    setDashing(true);
    this.needsSync = true;
  }
  
  public boolean isDashing() {
    return this.entityData.get(DASH);
  }
  
  public void setDashing(boolean isDashing) {
    this.entityData.set(DASH, Boolean.valueOf(isDashing));
  }
  
  public void handleStartJump(int jumpScale) {
    makeSound(getDashingSound());
    gameEvent(GameEvent.ENTITY_ACTION);
    setDashing(true);
  }
  
  protected SoundEvent getDashingSound() {
    return SoundEvents.CAMEL_DASH;
  }
  
  protected SoundEvent getDashReadySound() {
    return SoundEvents.CAMEL_DASH_READY;
  }
  
  public void handleStopJump() {}
  
  public int getJumpCooldown() {
    return this.dashCooldown;
  }
  
  protected SoundEvent getAmbientSound() {
    return SoundEvents.CAMEL_AMBIENT;
  }
  
  protected SoundEvent getDeathSound() {
    return SoundEvents.CAMEL_DEATH;
  }
  
  protected SoundEvent getHurtSound(DamageSource source) {
    return SoundEvents.CAMEL_HURT;
  }
  
  protected void playStepSound(BlockPos pos, BlockState blockState) {
    if (blockState.is(BlockTags.CAMEL_SAND_STEP_SOUND_BLOCKS)) {
      playSound(SoundEvents.CAMEL_STEP_SAND, 1.0F, 1.0F);
    } else {
      playSound(SoundEvents.CAMEL_STEP, 1.0F, 1.0F);
    } 
  }
  
  public boolean isFood(ItemStack itemStack) {
    return itemStack.is(ItemTags.CAMEL_FOOD);
  }
  
  public InteractionResult mobInteract(Player player, InteractionHand hand) {
    ItemStack itemStack = player.getItemInHand(hand);
    if (player.isSecondaryUseActive() && !isBaby()) {
      openCustomInventoryScreen(player);
      return InteractionResult.SUCCESS;
    } 
    InteractionResult interactionResult = itemStack.interactLivingEntity(player, this, hand);
    if (interactionResult.consumesAction())
      return interactionResult; 
    if (isFood(itemStack))
      return fedFood(player, itemStack); 
    if (getPassengers().size() < 2 && !isBaby())
      doPlayerRide(player); 
    if (isBaby() && player.isHolding(Items.GOLDEN_DANDELION))
      return super.mobInteract(player, hand); 
    return InteractionResult.CONSUME;
  }
  
  public void onElasticLeashPull() {
    super.onElasticLeashPull();
    if (isCamelSitting() && !isInPoseTransition() && canCamelChangePose())
      standUp(); 
  }
  
  public Vec3[] getQuadLeashOffsets() {
    return Leashable.createQuadLeashOffsets(this, 0.02D, 0.48D, 0.25D, 0.82D);
  }
  
  public boolean canCamelChangePose() {
    return wouldNotSuffocateAtTargetPose(isCamelSitting() ? Pose.STANDING : Pose.SITTING);
  }
  
  protected boolean handleEating(Player player, ItemStack itemStack) {
    if (!isFood(itemStack))
      return false; 
    boolean couldHeal = (getHealth() < getMaxHealth());
    if (couldHeal)
      heal(2.0F); 
    boolean couldSetInLove = (isTamed() && getAge() == 0 && canFallInLove());
    if (couldSetInLove)
      setInLove(player); 
    boolean couldAgeUp = canAgeUp();
    if (couldAgeUp) {
      level().addParticle(ParticleTypes.HAPPY_VILLAGER, getRandomX(1.0D), getRandomY() + 0.5D, getRandomZ(1.0D), 0.0D, 0.0D, 0.0D);
      if (!level().isClientSide())
        ageUp(10); 
    } 
    if (couldHeal || couldSetInLove || couldAgeUp) {
      if (!isSilent()) {
        SoundEvent eatingSound = getEatingSound();
        if (eatingSound != null)
          level().playSound(null, getX(), getY(), getZ(), eatingSound, getSoundSource(), 1.0F, 1.0F + (this.random.nextFloat() - this.random.nextFloat()) * 0.2F); 
      } 
      gameEvent(GameEvent.EAT);
      return true;
    } 
    return false;
  }
  
  protected boolean canPerformRearing() {
    return false;
  }
  
  public boolean canMate(Animal partner) {
    if (partner != this && partner instanceof Camel) {
      Camel camel = (Camel)partner;
      if (canParent() && camel.canParent())
        return true; 
    } 
    return false;
  }
  
  public Camel getBreedOffspring(ServerLevel level, AgeableMob partner) {
    return EntityTypes.CAMEL.create(level, EntitySpawnReason.BREEDING);
  }
  
  protected SoundEvent getEatingSound() {
    return SoundEvents.CAMEL_EAT;
  }
  
  protected void actuallyHurt(ServerLevel level, DamageSource source, float dmg) {
    standUpInstantly();
    super.actuallyHurt(level, source, dmg);
  }
  
  protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
    int index = Math.max(getPassengers().indexOf(passenger), 0);
    boolean driver = (index == 0);
    float offset = 0.5F;
    float height = (float)(isRemoved() ? 0.009999999776482582D : getBodyAnchorAnimationYOffset(driver, 0.0F, dimensions, scale));
    if (getPassengers().size() > 1) {
      if (!driver)
        offset = -0.7F; 
      if (passenger instanceof Animal)
        offset += 0.2F; 
    } 
    return new Vec3(0.0D, (double)height, (double)(offset * scale)).yRot(-getYRot() * 0.017453292F);
  }
  
  public float getAgeScale() {
    return isBaby() ? 0.6F : 1.0F;
  }
  
  private double getBodyAnchorAnimationYOffset(boolean isFront, float partialTicks, EntityDimensions dimensions, float scale) {
    double ageSitYOffset = isBaby() ? 0.09375D : 0.375D;
    double baseSitOffset = (double)dimensions.height() - ageSitYOffset;
    float sittingHeightDifference = scale * 1.43F;
    float verticalDrop = sittingHeightDifference - scale * 0.2F;
    float bottomPoint = sittingHeightDifference - verticalDrop;
    boolean isInTransition = isInPoseTransition();
    boolean isSitting = isCamelSitting();
    if (isInTransition) {
      int halfPoint;
      float flexPointOffset;
      int animationDuration = isSitting ? 40 : 52;
      if (isSitting) {
        halfPoint = 28;
        flexPointOffset = isFront ? 0.5F : 0.1F;
      } else {
        halfPoint = isFront ? 24 : 32;
        flexPointOffset = isFront ? 0.6F : 0.35F;
      } 
      float poseTime = Mth.clamp((float)getPoseTime() + partialTicks, 0.0F, (float)animationDuration);
      boolean isFirstPart = (poseTime < (float)halfPoint);
      float part = isFirstPart ? (poseTime / (float)halfPoint) : ((poseTime - (float)halfPoint) / (float)(animationDuration - halfPoint));
      float flexPoint = sittingHeightDifference - flexPointOffset * verticalDrop;
      baseSitOffset += isSitting ? 
        (double)Mth.lerp(part, isFirstPart ? sittingHeightDifference : flexPoint, isFirstPart ? flexPoint : bottomPoint) : 
        (double)Mth.lerp(part, isFirstPart ? (bottomPoint - sittingHeightDifference) : (bottomPoint - flexPoint), isFirstPart ? (bottomPoint - flexPoint) : 0.0F);
    } 
    if (isSitting && !isInTransition)
      baseSitOffset += (double)bottomPoint; 
    return baseSitOffset;
  }
  
  public Vec3 getLeashOffset(float partialTicks) {
    EntityDimensions dimensions = getDimensions(getPose());
    float scale = getAgeScale();
    return new Vec3(0.0D, getBodyAnchorAnimationYOffset(true, partialTicks, dimensions, scale) - (double)(0.2F * scale), (double)(dimensions.width() * 0.56F));
  }
  
  public int getMaxHeadYRot() {
    return 30;
  }
  
  protected boolean canAddPassenger(Entity passenger) {
    return (getPassengers().size() <= 2);
  }
  
  public boolean isCamelSitting() {
    return (this.entityData.get(LAST_POSE_CHANGE_TICK) < 0L);
  }
  
  public boolean isCamelVisuallySitting() {
    return (((getPoseTime() < 0L)) != isCamelSitting());
  }
  
  public boolean isInPoseTransition() {
    long poseTime = getPoseTime();
    return (poseTime < (long)(isCamelSitting() ? 40L : 52L));
  }
  
  private boolean isVisuallySittingDown() {
    return (isCamelSitting() && getPoseTime() < 40L && getPoseTime() >= 0L);
  }
  
  public void sitDown() {
    if (isCamelSitting())
      return; 
    makeSound(getSitDownSound());
    setPose(Pose.SITTING);
    gameEvent(GameEvent.ENTITY_ACTION);
    resetLastPoseChangeTick(-level().getGameTime());
  }
  
  public void standUp() {
    if (!isCamelSitting())
      return; 
    makeSound(getStandUpSound());
    setPose(Pose.STANDING);
    gameEvent(GameEvent.ENTITY_ACTION);
    resetLastPoseChangeTick(level().getGameTime());
  }
  
  protected SoundEvent getStandUpSound() {
    return SoundEvents.CAMEL_STAND;
  }
  
  protected SoundEvent getSitDownSound() {
    return SoundEvents.CAMEL_SIT;
  }
  
  public void standUpInstantly() {
    setPose(Pose.STANDING);
    gameEvent(GameEvent.ENTITY_ACTION);
    resetLastPoseChangeTickToFullStand(level().getGameTime());
  }
  
  @VisibleForTesting
  public void resetLastPoseChangeTick(long syncedPoseTickTime) {
    this.entityData.set(LAST_POSE_CHANGE_TICK, Long.valueOf(syncedPoseTickTime));
  }
  
  private void resetLastPoseChangeTickToFullStand(long currentTime) {
    resetLastPoseChangeTick(Math.max(0L, currentTime - 52L - 1L));
  }
  
  public long getPoseTime() {
    return level().getGameTime() - Math.abs(this.entityData.get(LAST_POSE_CHANGE_TICK).longValue());
  }
  
  protected Holder<SoundEvent> getEquipSound(EquipmentSlot slot, ItemStack stack, Equippable equippable) {
    if (slot == EquipmentSlot.SADDLE)
      return getSaddleSound(); 
    return super.getEquipSound(slot, stack, equippable);
  }
  
  protected Holder.Reference<SoundEvent> getSaddleSound() {
    return SoundEvents.CAMEL_SADDLE;
  }
  
  public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
    if (!this.firstTick && 
      DASH.equals(accessor))
      this.dashCooldown = (this.dashCooldown == 0) ? 55 : this.dashCooldown; 
    super.onSyncedDataUpdated(accessor);
  }
  
  public boolean isTamed() {
    return true;
  }
  
  public void openCustomInventoryScreen(Player player) {
    if (!level().isClientSide())
      player.openHorseInventory(this, this.inventory); 
  }
  
  protected BodyRotationControl createBodyControl() {
    return new CamelBodyRotationControl(this);
  }
  
  private class CamelBodyRotationControl extends BodyRotationControl {
    public CamelBodyRotationControl(Camel camel) {
      super(camel);
    }
    
    public void clientTick() {
      if (!Camel.this.refuseToMove())
        super.clientTick(); 
    }
  }
  
  private class CamelLookControl extends LookControl {
    private CamelLookControl() {
      super(Camel.this);
    }
    
    public void tick() {
      if (!Camel.this.hasControllingPassenger())
        super.tick(); 
    }
  }
  
  private static class CamelMoveControl<T extends Camel> extends MoveControl<T> {
    public CamelMoveControl(T camel) {
      super(camel);
    }
    
    public void tick() {
      if (this.operation == MoveControl.Operation.MOVE_TO && !((Camel)this.mob).isLeashed() && ((Camel)this.mob).isCamelSitting() && !((Camel)this.mob).isInPoseTransition() && ((Camel)this.mob).canCamelChangePose())
        ((Camel)this.mob).standUp(); 
      super.tick();
    }
  }
}
