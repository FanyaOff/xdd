package net.minecraft.world.entity.animal.polarbear;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.TimeUtil;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.entity.EntityAttachments;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.target.ResetUniversalAngerTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.fox.Fox;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class PolarBear extends Animal implements NeutralMob {
  private static final EntityDataAccessor<Boolean> DATA_STANDING_ID = SynchedEntityData.defineId(PolarBear.class, EntityDataSerializers.BOOLEAN);
  
  private static final float STAND_ANIMATION_TICKS = 6.0F;
  
  private float clientSideStandAnimationO;
  
  private float clientSideStandAnimation;
  
  private int warningSoundTicks;
  
  private static final UniformInt PERSISTENT_ANGER_TIME = TimeUtil.rangeOfSeconds(20, 39);
  
  private long persistentAngerEndTime;
  
  private EntityReference<LivingEntity> persistentAngerTarget;
  
  private static final EntityDimensions BABY_DIMENSIONS = EntityDimensions.scalable(0.7F, 0.7F)
    .withEyeHeight(0.34375F)
    .withAttachments(EntityAttachments.builder()
      .attach(EntityAttachment.PASSENGER, 0.0F, 0.625F, 0.0F));
  
  public PolarBear(EntityType<? extends PolarBear> type, Level level) {
    super((EntityType)type, level);
  }
  
  public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
    return EntityTypes.POLAR_BEAR.create(level, EntitySpawnReason.BREEDING);
  }
  
  public boolean isFood(ItemStack itemStack) {
    return false;
  }
  
  protected void registerGoals() {
    super.registerGoals();
    this.goalSelector.addGoal(0, new FloatGoal(this));
    this.goalSelector.addGoal(1, new PolarBearMeleeAttackGoal());
    this.goalSelector.addGoal(1, new PanicGoal(this, 2.0D, bear -> bear.isBaby() ? DamageTypeTags.PANIC_CAUSES : DamageTypeTags.PANIC_ENVIRONMENTAL_CAUSES));
    this.goalSelector.addGoal(4, new FollowParentGoal(this, 1.25D));
    this.goalSelector.addGoal(5, new RandomStrollGoal(this, 1.0D));
    this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6.0F));
    this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    this.targetSelector.addGoal(1, new PolarBearHurtByTargetGoal());
    this.targetSelector.addGoal(2, new PolarBearAttackPlayersGoal());
    this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, this::isAngryAt));
    this.targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, Fox.class, 10, true, true, (target, level) -> !isBaby()));
    this.targetSelector.addGoal(5, new ResetUniversalAngerTargetGoal(this, false));
  }
  
  public static AttributeSupplier.Builder createAttributes() {
    return Animal.createAnimalAttributes()
      .add(Attributes.MAX_HEALTH, 30.0D)
      .add(Attributes.FOLLOW_RANGE, 20.0D)
      .add(Attributes.MOVEMENT_SPEED, 0.25D)
      .add(Attributes.ATTACK_DAMAGE, 6.0D);
  }
  
  public static boolean checkPolarBearSpawnRules(EntityType<PolarBear> type, LevelAccessor level, EntitySpawnReason spawnReason, BlockPos pos, RandomSource random) {
    Holder<Biome> biome = level.getBiome(pos);
    if (biome.is(BiomeTags.POLAR_BEARS_SPAWN_ON_ALTERNATE_BLOCKS))
      return (isBrightEnoughToSpawn(level, pos) && level.getBlockState(pos.below()).is(BlockTags.POLAR_BEARS_SPAWNABLE_ON_ALTERNATE)); 
    return checkAnimalSpawnRules(type, level, spawnReason, pos, random);
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    readPersistentAngerSaveData(level(), input);
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    addPersistentAngerSaveData(output);
  }
  
  public void startPersistentAngerTimer() {
    setTimeToRemainAngry((long)PERSISTENT_ANGER_TIME.sample(this.random));
  }
  
  public void setPersistentAngerEndTime(long endTime) {
    this.persistentAngerEndTime = endTime;
  }
  
  public long getPersistentAngerEndTime() {
    return this.persistentAngerEndTime;
  }
  
  public void setPersistentAngerTarget(EntityReference<LivingEntity> persistentAngerTarget) {
    this.persistentAngerTarget = persistentAngerTarget;
  }
  
  public EntityReference<LivingEntity> getPersistentAngerTarget() {
    return this.persistentAngerTarget;
  }
  
  protected SoundEvent getAmbientSound() {
    if (isBaby())
      return SoundEvents.POLAR_BEAR_AMBIENT_BABY; 
    return SoundEvents.POLAR_BEAR_AMBIENT;
  }
  
  protected SoundEvent getHurtSound(DamageSource source) {
    return SoundEvents.POLAR_BEAR_HURT;
  }
  
  protected SoundEvent getDeathSound() {
    return SoundEvents.POLAR_BEAR_DEATH;
  }
  
  protected void playStepSound(BlockPos pos, BlockState blockState) {
    playSound(SoundEvents.POLAR_BEAR_STEP, 0.15F, 1.0F);
  }
  
  protected void playWarningSound() {
    if (this.warningSoundTicks <= 0) {
      makeSound(SoundEvents.POLAR_BEAR_WARNING);
      this.warningSoundTicks = 40;
    } 
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    super.defineSynchedData(entityData);
    entityData.define(DATA_STANDING_ID, Boolean.valueOf(false));
  }
  
  public void tick() {
    super.tick();
    if (level().isClientSide()) {
      if (this.clientSideStandAnimation != this.clientSideStandAnimationO)
        refreshDimensions(); 
      this.clientSideStandAnimationO = this.clientSideStandAnimation;
      if (isStanding()) {
        this.clientSideStandAnimation = Mth.clamp(this.clientSideStandAnimation + 1.0F, 0.0F, 6.0F);
      } else {
        this.clientSideStandAnimation = Mth.clamp(this.clientSideStandAnimation - 1.0F, 0.0F, 6.0F);
      } 
    } 
    if (this.warningSoundTicks > 0)
      this.warningSoundTicks--; 
    if (!level().isClientSide())
      updatePersistentAnger((ServerLevel)level(), true); 
  }
  
  public EntityDimensions getDefaultDimensions(Pose pose) {
    EntityDimensions dimension = isBaby() ? BABY_DIMENSIONS : super.getDefaultDimensions(pose);
    if (this.clientSideStandAnimation > 0.0F) {
      float standFactor = this.clientSideStandAnimation / 6.0F;
      float heightScaleFactor = 1.0F + standFactor;
      return dimension.scale(1.0F, heightScaleFactor);
    } 
    return dimension;
  }
  
  public boolean isStanding() {
    return this.entityData.get(DATA_STANDING_ID);
  }
  
  public void setStanding(boolean value) {
    this.entityData.set(DATA_STANDING_ID, Boolean.valueOf(value));
  }
  
  public float getStandingAnimationScale(float a) {
    return Mth.lerp(a, this.clientSideStandAnimationO, this.clientSideStandAnimation) / 6.0F;
  }
  
  protected float getWaterSlowDown() {
    return 0.98F;
  }
  
  public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason, SpawnGroupData groupData) {
    if (groupData == null)
      groupData = new AgeableMob.AgeableMobGroupData(1.0F); 
    return super.finalizeSpawn(level, difficulty, spawnReason, groupData);
  }
  
  private class PolarBearHurtByTargetGoal extends HurtByTargetGoal {
    public PolarBearHurtByTargetGoal() {
      super(PolarBear.this, new Class<?>[0]);
    }
    
    public void start() {
      super.start();
      if (PolarBear.this.isBaby()) {
        alertOthers();
        stop();
      } 
    }
    
    protected void alertOther(Mob other, LivingEntity hurtByMob) {
      if (other instanceof PolarBear && 
        !other.isBaby())
        super.alertOther(other, hurtByMob); 
    }
  }
  
  private class PolarBearAttackPlayersGoal extends NearestAttackableTargetGoal<Player> {
    public PolarBearAttackPlayersGoal() {
      super(PolarBear.this, Player.class, 20, true, true, null);
    }
    
    public boolean canUse() {
      if (PolarBear.this.isBaby())
        return false; 
      if (super.canUse()) {
        List<PolarBear> bears = PolarBear.this.level().getEntitiesOfClass(PolarBear.class, PolarBear.this.getBoundingBox().inflate(8.0D, 4.0D, 8.0D));
        for (PolarBear bear : bears) {
          if (bear.isBaby())
            return true; 
        } 
      } 
      return false;
    }
    
    protected double getFollowDistance() {
      return super.getFollowDistance() * 0.5D;
    }
  }
  
  private class PolarBearMeleeAttackGoal extends MeleeAttackGoal {
    public PolarBearMeleeAttackGoal() {
      super(PolarBear.this, 1.25D, true);
    }
    
    protected void checkAndPerformAttack(LivingEntity target) {
      if (canPerformAttack(target)) {
        resetAttackCooldown();
        this.mob.doHurtTarget(getServerLevel(this.mob), target);
        PolarBear.this.setStanding(false);
      } else if (this.mob.distanceToSqr(target) < (double)((target.getBbWidth() + 3.0F) * (target.getBbWidth() + 3.0F))) {
        if (isTimeToAttack()) {
          PolarBear.this.setStanding(false);
          resetAttackCooldown();
        } 
        if (getTicksUntilNextAttack() <= 10) {
          PolarBear.this.setStanding(true);
          PolarBear.this.playWarningSound();
        } 
      } else {
        resetAttackCooldown();
        PolarBear.this.setStanding(false);
      } 
    }
    
    public void stop() {
      PolarBear.this.setStanding(false);
      super.stop();
    }
  }
}
