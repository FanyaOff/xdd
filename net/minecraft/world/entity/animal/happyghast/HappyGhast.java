package net.minecraft.world.entity.animal.happyghast;

import java.util.Collection;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundEntityPositionSyncPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.control.LookControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.sensing.SensorType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

public class HappyGhast extends Animal {
  public static final float BABY_SCALE = 0.2375F;
  
  public static final int WANDER_GROUND_DISTANCE = 16;
  
  public static final int SMALL_RESTRICTION_RADIUS = 32;
  
  public static final int LARGE_RESTRICTION_RADIUS = 64;
  
  public static final int RESTRICTION_RADIUS_BUFFER = 16;
  
  public static final int FAST_HEALING_TICKS = 20;
  
  public static final int SLOW_HEALING_TICKS = 600;
  
  public static final int MAX_PASSANGERS = 4;
  
  private static final int STILL_TIMEOUT_ON_LOAD_GRACE_PERIOD = 60;
  
  private static final int MAX_STILL_TIMEOUT = 10;
  
  private static final Brain.Provider<HappyGhast> BRAIN_PROVIDER = Brain.provider(
      (Collection)List.of(SensorType.NEAREST_LIVING_ENTITIES, SensorType.HURT_BY, SensorType.FOOD_TEMPTATIONS, SensorType.NEAREST_ADULT_ANY_TYPE, SensorType.NEAREST_PLAYERS), paramHappyGhast -> 





      
      HappyGhastAi.getActivities());
  
  public static final float SPEED_MULTIPLIER_WHEN_PANICKING = 2.0F;
  
  private int leashHolderTime = 0;
  
  private int serverStillTimeout;
  
  private static final EntityDataAccessor<Boolean> IS_LEASH_HOLDER = SynchedEntityData.defineId(HappyGhast.class, EntityDataSerializers.BOOLEAN);
  
  private static final EntityDataAccessor<Boolean> STAYS_STILL = SynchedEntityData.defineId(HappyGhast.class, EntityDataSerializers.BOOLEAN);
  
  private static final float MAX_SCALE = 1.0F;
  
  private static final EntityDimensions BABY_DIMENSIONS = EntityTypes.HAPPY_GHAST.getDimensions()
    .scale(0.2375F)
    .withEyeHeight(0.46875F);
  
  public HappyGhast(EntityType<? extends HappyGhast> type, Level level) {
    super((EntityType)type, level);
    this.moveControl = new Ghast.GhastMoveControl(this, true, this::isOnStillTimeout);
    this.lookControl = new HappyGhastLookControl();
  }
  
  private void setServerStillTimeout(int serverStillTimeout) {
    if (this.serverStillTimeout <= 0 && serverStillTimeout > 0) {
      Level level = level();
      if (level instanceof ServerLevel) {
        ServerLevel serverLevel = (ServerLevel)level;
        syncPacketPositionCodec(getX(), getY(), getZ());
        (serverLevel.getChunkSource()).chunkMap.sendToTrackingPlayers(this, ClientboundEntityPositionSyncPacket.of(this));
      } 
    } 
    this.serverStillTimeout = serverStillTimeout;
    syncStayStillFlag();
  }
  
  private PathNavigation createBabyNavigation(Level level) {
    return new BabyFlyingPathNavigation(this, level);
  }
  
  protected void registerGoals() {
    this.goalSelector.addGoal(3, new HappyGhastFloatGoal());
    this.goalSelector.addGoal(4, new TemptGoal.ForNonPathfinders(this, 1.0D, itemStack -> (isWearingBodyArmor() || isBaby()) ? itemStack.is(ItemTags.HAPPY_GHAST_FOOD) : itemStack.is(ItemTags.HAPPY_GHAST_TEMPT_ITEMS), false, 7.0D));
    this.goalSelector.addGoal(5, new Ghast.RandomFloatAroundGoal(this, 16));
  }
  
  private void adultGhastSetup() {
    this.moveControl = new Ghast.GhastMoveControl(this, true, this::isOnStillTimeout);
    this.lookControl = new HappyGhastLookControl();
    this.navigation = createNavigation(level());
    Level level = level();
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      removeAllGoals(goal -> true);
      registerGoals();
      getBrain().stopAll(serverLevel, this);
      this.brain.clearMemories();
    } 
  }
  
  private void babyGhastSetup() {
    this.moveControl = new FlyingMoveControl(this, 180, true);
    this.lookControl = new LookControl(this);
    this.navigation = createBabyNavigation(level());
    setServerStillTimeout(0);
    removeAllGoals(goal -> true);
  }
  
  protected void ageBoundaryReached() {
    if (isBaby()) {
      babyGhastSetup();
    } else {
      adultGhastSetup();
    } 
    super.ageBoundaryReached();
  }
  
  public static AttributeSupplier.Builder createAttributes() {
    return Animal.createAnimalAttributes()
      .add(Attributes.MAX_HEALTH, 20.0D)
      .add(Attributes.TEMPT_RANGE, 16.0D)
      .add(Attributes.FLYING_SPEED, 0.05D)
      .add(Attributes.MOVEMENT_SPEED, 0.05D)
      .add(Attributes.FOLLOW_RANGE, 16.0D)
      .add(Attributes.CAMERA_DISTANCE, 8.0D);
  }
  
  protected float sanitizeScale(float scale) {
    return Math.min(scale, 1.0F);
  }
  
  protected void checkFallDamage(double ya, boolean onGround, BlockState onState, BlockPos pos) {}
  
  public boolean onClimbable() {
    return false;
  }
  
  public void travel(Vec3 input) {
    float speed = (float)getAttributeValue(Attributes.FLYING_SPEED) * 5.0F / 3.0F;
    travelFlying(input, speed, speed, speed);
  }
  
  public float getWalkTargetValue(BlockPos pos, LevelReader level) {
    if (!level.isEmptyBlock(pos))
      return 0.0F; 
    if (level.isEmptyBlock(pos.below()) && !level.isEmptyBlock(pos.below(2)))
      return 10.0F; 
    return 5.0F;
  }
  
  public boolean canBreatheUnderwater() {
    if (isBaby())
      return true; 
    return super.canBreatheUnderwater();
  }
  
  protected boolean shouldStayCloseToLeashHolder() {
    return false;
  }
  
  protected void playStepSound(BlockPos pos, BlockState blockState) {}
  
  public float getVoicePitch() {
    return 1.0F;
  }
  
  public SoundSource getSoundSource() {
    return SoundSource.NEUTRAL;
  }
  
  public int getAmbientSoundInterval() {
    int interval = super.getAmbientSoundInterval();
    if (isVehicle())
      return interval * 6; 
    return interval;
  }
  
  protected SoundEvent getAmbientSound() {
    return isBaby() ? SoundEvents.GHASTLING_AMBIENT : SoundEvents.HAPPY_GHAST_AMBIENT;
  }
  
  protected SoundEvent getHurtSound(DamageSource source) {
    return isBaby() ? SoundEvents.GHASTLING_HURT : SoundEvents.HAPPY_GHAST_HURT;
  }
  
  protected SoundEvent getDeathSound() {
    return isBaby() ? SoundEvents.GHASTLING_DEATH : SoundEvents.HAPPY_GHAST_DEATH;
  }
  
  protected float getSoundVolume() {
    return isBaby() ? 1.0F : 4.0F;
  }
  
  public int getMaxSpawnClusterSize() {
    return 1;
  }
  
  public EntityDimensions getDefaultDimensions(Pose pose) {
    return isBaby() ? BABY_DIMENSIONS : super.getDefaultDimensions(pose);
  }
  
  public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
    return EntityTypes.HAPPY_GHAST.create(level, EntitySpawnReason.BREEDING);
  }
  
  public boolean canFallInLove() {
    return false;
  }
  
  public float getAgeScale() {
    return isBaby() ? 0.2375F : 1.0F;
  }
  
  public boolean isFood(ItemStack itemStack) {
    return itemStack.is(ItemTags.HAPPY_GHAST_FOOD);
  }
  
  public boolean canUseSlot(EquipmentSlot slot) {
    if (slot == EquipmentSlot.BODY)
      return (isAlive() && !isBaby()); 
    return super.canUseSlot(slot);
  }
  
  protected boolean canDispenserEquipIntoSlot(EquipmentSlot slot) {
    return (slot == EquipmentSlot.BODY);
  }
  
  public InteractionResult mobInteract(Player player, InteractionHand hand) {
    if (isBaby())
      return super.mobInteract(player, hand); 
    ItemStack itemStack = player.getItemInHand(hand);
    if (!itemStack.isEmpty()) {
      InteractionResult interactionResult = itemStack.interactLivingEntity(player, this, hand);
      if (interactionResult.consumesAction())
        return interactionResult; 
    } 
    if (isWearingBodyArmor() && !player.isSecondaryUseActive()) {
      doPlayerRide(player);
      return InteractionResult.SUCCESS;
    } 
    return super.mobInteract(player, hand);
  }
  
  private void doPlayerRide(Player player) {
    if (!level().isClientSide())
      player.startRiding(this); 
  }
  
  protected void addPassenger(Entity passenger) {
    if (!isVehicle())
      level().playSound(null, getX(), getY(), getZ(), SoundEvents.HARNESS_GOGGLES_DOWN, getSoundSource(), 1.0F, 1.0F); 
    super.addPassenger(passenger);
    if (!level().isClientSide())
      if (!scanPlayerAboveGhast()) {
        setServerStillTimeout(0);
      } else if (this.serverStillTimeout > 10) {
        setServerStillTimeout(10);
      }  
  }
  
  protected void removePassenger(Entity passenger) {
    super.removePassenger(passenger);
    if (!level().isClientSide())
      setServerStillTimeout(10); 
    if (!isVehicle()) {
      clearHome();
      level().playSound(null, getX(), getY(), getZ(), SoundEvents.HARNESS_GOGGLES_UP, getSoundSource(), 1.0F, 1.0F);
    } 
  }
  
  protected boolean canAddPassenger(Entity passenger) {
    return (getPassengers().size() < 4);
  }
  
  public LivingEntity getControllingPassenger() {
    Entity firstPassenger = getFirstPassenger();
    if (isWearingBodyArmor() && !isOnStillTimeout() && firstPassenger instanceof Player) {
      Player player = (Player)firstPassenger;
      return player;
    } 
    return super.getControllingPassenger();
  }
  
  protected Vec3 getRiddenInput(Player controller, Vec3 selfInput) {
    float strafe = controller.xxa;
    float forward = 0.0F;
    float up = 0.0F;
    if (controller.zza != 0.0F) {
      float forwardLook = Mth.cos((double)(controller.getXRot() * 0.017453292F));
      float upLook = -Mth.sin((double)(controller.getXRot() * 0.017453292F));
      if (controller.zza < 0.0F) {
        forwardLook *= -0.5F;
        upLook *= -0.5F;
      } 
      up = upLook;
      forward = forwardLook;
    } 
    if (controller.isJumping())
      up += 0.5F; 
    return new Vec3((double)strafe, (double)up, (double)forward).scale(3.9000000953674316D * getAttributeValue(Attributes.FLYING_SPEED));
  }
  
  protected Vec2 getRiddenRotation(LivingEntity controller) {
    return new Vec2(controller.getXRot() * 0.5F, controller.getYRot());
  }
  
  protected void tickRidden(Player controller, Vec3 riddenInput) {
    super.tickRidden(controller, riddenInput);
    Vec2 rotation = getRiddenRotation(controller);
    float yRot = getYRot();
    float diff = Mth.wrapDegrees(rotation.y - yRot);
    float turnSpeed = 0.08F;
    yRot += diff * 0.08F;
    setRot(yRot, rotation.x);
    this.yRotO = this.yBodyRot = this.yHeadRot = yRot;
  }
  
  protected Brain<HappyGhast> makeBrain(Brain.Packed packedBrain) {
    return BRAIN_PROVIDER.makeBrain(this, packedBrain);
  }
  
  public Brain<HappyGhast> getBrain() {
    return (Brain)super.getBrain();
  }
  
  protected void customServerAiStep(ServerLevel level) {
    if (isBaby()) {
      ProfilerFiller profiler = Profiler.get();
      profiler.push("happyGhastBrain");
      getBrain().tick(level, this);
      profiler.pop();
      profiler.push("happyGhastActivityUpdate");
      HappyGhastAi.updateActivity(this);
      profiler.pop();
    } 
    checkRestriction();
    super.customServerAiStep(level);
  }
  
  public void tick() {
    super.tick();
    if (level().isClientSide())
      return; 
    if (this.leashHolderTime > 0)
      this.leashHolderTime--; 
    setLeashHolder((this.leashHolderTime > 0));
    if (this.serverStillTimeout > 0) {
      if (this.tickCount > 60)
        this.serverStillTimeout--; 
      setServerStillTimeout(this.serverStillTimeout);
    } 
    if (scanPlayerAboveGhast())
      setServerStillTimeout(10); 
  }
  
  public void aiStep() {
    if (!level().isClientSide())
      setRequiresPrecisePosition(isOnStillTimeout()); 
    super.aiStep();
    continuousHeal();
  }
  
  private int getHappyGhastRestrictionRadius() {
    if (!isBaby() && getItemBySlot(EquipmentSlot.BODY).isEmpty())
      return 64; 
    return 32;
  }
  
  private void checkRestriction() {
    if (isLeashed() || isVehicle())
      return; 
    int radius = getHappyGhastRestrictionRadius();
    if (hasHome() && getHomePosition().closerThan(blockPosition(), (double)(radius + 16)) && radius == getHomeRadius())
      return; 
    setHomeTo(blockPosition(), radius);
  }
  
  private void continuousHeal() {
    Level level = level();
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      if (isAlive() && this.deathTime == 0 && getMaxHealth() != getHealth()) {
        boolean isFastHealing = (isInClouds() || serverLevel.precipitationAt(blockPosition()) != Biome.Precipitation.NONE);
        if (this.tickCount % (isFastHealing ? 20 : 600) == 0)
          heal(1.0F); 
        return;
      } 
    } 
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    super.defineSynchedData(entityData);
    entityData.define(IS_LEASH_HOLDER, Boolean.valueOf(false));
    entityData.define(STAYS_STILL, Boolean.valueOf(false));
  }
  
  private void setLeashHolder(boolean isLeashHolder) {
    this.entityData.set(IS_LEASH_HOLDER, Boolean.valueOf(isLeashHolder));
  }
  
  public boolean isLeashHolder() {
    return this.entityData.get(IS_LEASH_HOLDER);
  }
  
  private void syncStayStillFlag() {
    this.entityData.set(STAYS_STILL, Boolean.valueOf((this.serverStillTimeout > 0)));
  }
  
  public boolean staysStill() {
    return this.entityData.get(STAYS_STILL);
  }
  
  public boolean supportQuadLeashAsHolder() {
    return true;
  }
  
  public Vec3[] getQuadLeashHolderOffsets() {
    return Leashable.createQuadLeashOffsets(this, -0.03125D, 0.4375D, 0.46875D, 0.03125D);
  }
  
  public Vec3 getLeashOffset() {
    return Vec3.ZERO;
  }
  
  public double leashElasticDistance() {
    return 10.0D;
  }
  
  public double leashSnapDistance() {
    return 16.0D;
  }
  
  public void onElasticLeashPull() {
    super.onElasticLeashPull();
    getMoveControl().setWait();
  }
  
  public void notifyLeashHolder(Leashable entity) {
    if (entity.supportQuadLeash())
      this.leashHolderTime = 5; 
  }
  
  public void addAdditionalSaveData(ValueOutput tag) {
    super.addAdditionalSaveData(tag);
    tag.putInt("still_timeout", this.serverStillTimeout);
  }
  
  public void readAdditionalSaveData(ValueInput tag) {
    super.readAdditionalSaveData(tag);
    setServerStillTimeout(tag.getIntOr("still_timeout", 0));
  }
  
  private static class BabyFlyingPathNavigation extends FlyingPathNavigation {
    public BabyFlyingPathNavigation(HappyGhast mob, Level level) {
      super(mob, level);
      setCanOpenDoors(false);
      setCanFloat(true);
      setRequiredPathLength(48.0F);
    }
    
    protected boolean canMoveDirectly(Vec3 startPos, Vec3 stopPos) {
      return isClearForMovementBetween(this.mob, startPos, stopPos, false);
    }
  }
  
  private class HappyGhastFloatGoal extends FloatGoal {
    public HappyGhastFloatGoal() {
      super(HappyGhast.this);
    }
    
    public boolean canUse() {
      return (!HappyGhast.this.isOnStillTimeout() && super.canUse());
    }
  }
  
  private class HappyGhastLookControl extends LookControl {
    private HappyGhastLookControl() {
      super(HappyGhast.this);
    }
    
    public void tick() {
      if (HappyGhast.this.isOnStillTimeout()) {
        float closeAngle = Mth.wrapDegrees90(HappyGhast.this.getYRot());
        HappyGhast.this.setYRot(HappyGhast.this.getYRot() - closeAngle);
        HappyGhast.this.setYHeadRot(HappyGhast.this.getYRot());
        return;
      } 
      if (this.lookAtCooldown > 0) {
        this.lookAtCooldown--;
        double xdd = this.wantedX - HappyGhast.this.getX();
        double zdd = this.wantedZ - HappyGhast.this.getZ();
        HappyGhast.this.setYRot(-((float)Mth.atan2(xdd, zdd)) * 57.295776F);
        HappyGhast.this.yBodyRot = HappyGhast.this.getYRot();
        HappyGhast.this.yHeadRot = HappyGhast.this.yBodyRot;
        return;
      } 
      Ghast.faceMovementDirection(this.mob);
    }
  }
  
  public boolean isOnStillTimeout() {
    return (staysStill() || this.serverStillTimeout > 0);
  }
  
  private boolean scanPlayerAboveGhast() {
    AABB happyGhastBb = getBoundingBox();
    AABB ghastDetectionBox = new AABB(happyGhastBb.minX - 1.0D, happyGhastBb.maxY - 9.999999747378752E-6D, happyGhastBb.minZ - 1.0D, happyGhastBb.maxX + 1.0D, happyGhastBb.maxY + 



        
        happyGhastBb.getYsize() / 2.0D, happyGhastBb.maxZ + 1.0D);
    for (Player player : level().players()) {
      if (player.isSpectator())
        continue; 
      Entity rootVehicle = player.getRootVehicle();
      if (!(rootVehicle instanceof HappyGhast) && ghastDetectionBox.contains(rootVehicle.position()))
        return true; 
    } 
    return false;
  }
  
  protected BodyRotationControl createBodyControl() {
    return new HappyGhastBodyRotationControl();
  }
  
  private class HappyGhastBodyRotationControl extends BodyRotationControl {
    public HappyGhastBodyRotationControl() {
      super(HappyGhast.this);
    }
    
    public void clientTick() {
      if (HappyGhast.this.isVehicle()) {
        HappyGhast.this.yHeadRot = HappyGhast.this.getYRot();
        HappyGhast.this.yBodyRot = HappyGhast.this.yHeadRot;
      } 
      super.clientTick();
    }
  }
  
  public boolean canBeCollidedWith(Entity other) {
    if (isBaby() || !isAlive())
      return false; 
    if (level().isClientSide() && other instanceof Player)
      if ((other.position()).y >= (getBoundingBox()).maxY)
        return true;  
    if (isVehicle() && other instanceof HappyGhast)
      return true; 
    return isOnStillTimeout();
  }
  
  public boolean isFlyingVehicle() {
    return !isBaby();
  }
  
  public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
    return new Vec3(getX(), (getBoundingBox()).maxY, getZ());
  }
}
