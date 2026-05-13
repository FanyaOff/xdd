package net.minecraft.world.entity.monster.hoglin;

import com.google.common.annotations.VisibleForTesting;
import java.util.Collection;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.ConversionParams;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.entity.EntityAttachments;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.sensing.SensorType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Zoglin;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class Hoglin extends Animal implements Enemy, HoglinBase {
  private static final EntityDataAccessor<Boolean> DATA_IMMUNE_TO_ZOMBIFICATION = SynchedEntityData.defineId(Hoglin.class, EntityDataSerializers.BOOLEAN);
  
  private static final EntityDimensions BABY_DIMENSIONS = EntityDimensions.scalable(0.75F, 0.85F)
    .withEyeHeight(0.625F)
    .withAttachments(EntityAttachments.builder()
      .attach(EntityAttachment.PASSENGER, 0.0F, 0.875F, 0.0F));
  
  private static final int MAX_HEALTH = 40;
  
  private static final float MOVEMENT_SPEED_WHEN_FIGHTING = 0.3F;
  
  private static final int ATTACK_KNOCKBACK = 1;
  
  private static final float KNOCKBACK_RESISTANCE = 0.6F;
  
  private static final int ATTACK_DAMAGE = 6;
  
  private static final float BABY_ATTACK_DAMAGE = 0.5F;
  
  private static final boolean DEFAULT_IMMUNE_TO_ZOMBIFICATION = false;
  
  private static final int DEFAULT_TIME_IN_OVERWORLD = 0;
  
  private static final boolean DEFAULT_CANNOT_BE_HUNTED = false;
  
  public static final int CONVERSION_TIME = 300;
  
  private int attackAnimationRemainingTicks;
  
  private int timeInOverworld = 0;
  
  private boolean cannotBeHunted = false;
  
  private static final Brain.Provider<Hoglin> BRAIN_PROVIDER = Brain.provider(
      (Collection)List.of(SensorType.NEAREST_LIVING_ENTITIES, SensorType.NEAREST_PLAYERS, SensorType.NEAREST_ADULT, SensorType.HOGLIN_SPECIFIC_SENSOR), paramHoglin -> 




      
      HoglinAi.getActivities());
  
  public Hoglin(EntityType<? extends Hoglin> type, Level level) {
    super((EntityType)type, level);
    this.xpReward = 5;
  }
  
  @VisibleForTesting
  public void setTimeInOverworld(int timeInOverworld) {
    this.timeInOverworld = timeInOverworld;
  }
  
  public boolean canBeLeashed() {
    return true;
  }
  
  public static AttributeSupplier.Builder createAttributes() {
    return Monster.createMonsterAttributes()
      .add(Attributes.MAX_HEALTH, 40.0D)
      .add(Attributes.MOVEMENT_SPEED, 0.30000001192092896D)
      .add(Attributes.KNOCKBACK_RESISTANCE, 0.6000000238418579D)
      .add(Attributes.ATTACK_KNOCKBACK, 1.0D)
      .add(Attributes.ATTACK_DAMAGE, 6.0D);
  }
  
  public boolean doHurtTarget(ServerLevel level, Entity target) {
    LivingEntity livingEntity;
    if (target instanceof LivingEntity) {
      livingEntity = (LivingEntity)target;
    } else {
      return false;
    } 
    this.attackAnimationRemainingTicks = 10;
    level().broadcastEntityEvent(this, (byte)4);
    makeSound(SoundEvents.HOGLIN_ATTACK);
    HoglinAi.onHitTarget(this, livingEntity);
    return HoglinBase.hurtAndThrowTarget(level, this, livingEntity);
  }
  
  protected void blockedByItem(LivingEntity defender, DamageSource source, float damage) {
    if (isAdult())
      HoglinBase.throwTarget(this, defender); 
  }
  
  public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
    boolean wasHurt = super.hurtServer(level, source, damage);
    if (wasHurt) {
      Entity entity = source.getEntity();
      if (entity instanceof LivingEntity) {
        LivingEntity sourceEntity = (LivingEntity)entity;
        HoglinAi.wasHurtBy(level, this, sourceEntity);
      } 
    } 
    return wasHurt;
  }
  
  protected Brain<Hoglin> makeBrain(Brain.Packed packedBrain) {
    return BRAIN_PROVIDER.makeBrain(this, packedBrain);
  }
  
  public Brain<Hoglin> getBrain() {
    return (Brain)super.getBrain();
  }
  
  protected void customServerAiStep(ServerLevel level) {
    ProfilerFiller profiler = Profiler.get();
    profiler.push("hoglinBrain");
    getBrain().tick(level, this);
    profiler.pop();
    HoglinAi.updateActivity(this);
    if (isConverting()) {
      this.timeInOverworld++;
      if (this.timeInOverworld > 300) {
        makeSound(SoundEvents.HOGLIN_CONVERTED_TO_ZOMBIFIED);
        finishConversion();
      } 
    } else {
      this.timeInOverworld = 0;
    } 
  }
  
  public void aiStep() {
    if (this.attackAnimationRemainingTicks > 0)
      this.attackAnimationRemainingTicks--; 
    super.aiStep();
  }
  
  public EntityDimensions getDefaultDimensions(Pose pose) {
    return isBaby() ? BABY_DIMENSIONS : super.getDefaultDimensions(pose);
  }
  
  protected void ageBoundaryReached() {
    if (isBaby()) {
      this.xpReward = 3;
      getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(0.5D);
    } else {
      this.xpReward = 5;
      getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(6.0D);
    } 
  }
  
  public static boolean checkHoglinSpawnRules(EntityType<Hoglin> type, LevelAccessor level, EntitySpawnReason spawnReason, BlockPos pos, RandomSource random) {
    return !level.getBlockState(pos.below()).is(Blocks.NETHER_WART_BLOCK);
  }
  
  public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason, SpawnGroupData groupData) {
    if (level.getRandom().nextFloat() < 0.2F)
      setBaby(true); 
    return super.finalizeSpawn(level, difficulty, spawnReason, groupData);
  }
  
  public boolean removeWhenFarAway(double distSqr) {
    return true;
  }
  
  public float getWalkTargetValue(BlockPos pos, LevelReader level) {
    if (HoglinAi.isPosNearNearestRepellent(this, pos))
      return -1.0F; 
    if (level.getBlockState(pos.below()).is(Blocks.CRIMSON_NYLIUM))
      return 10.0F; 
    return 0.0F;
  }
  
  public InteractionResult mobInteract(Player player, InteractionHand hand) {
    InteractionResult interactionSucceeded = super.mobInteract(player, hand);
    if (interactionSucceeded.consumesAction())
      setPersistenceRequired(); 
    return interactionSucceeded;
  }
  
  public void handleEntityEvent(byte id) {
    if (id == 4) {
      this.attackAnimationRemainingTicks = 10;
      makeSound(SoundEvents.HOGLIN_ATTACK);
    } else {
      super.handleEntityEvent(id);
    } 
  }
  
  public int getAttackAnimationRemainingTicks() {
    return this.attackAnimationRemainingTicks;
  }
  
  public boolean shouldDropExperience() {
    return true;
  }
  
  protected int getBaseExperienceReward(ServerLevel level) {
    return this.xpReward;
  }
  
  private void finishConversion() {
    convertTo(EntityTypes.ZOGLIN, ConversionParams.single(this, true, false), zoglin -> 
        zoglin.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 200, 0)));
  }
  
  public boolean isFood(ItemStack itemStack) {
    return itemStack.is(ItemTags.HOGLIN_FOOD);
  }
  
  public boolean isAdult() {
    return !isBaby();
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    super.defineSynchedData(entityData);
    entityData.define(DATA_IMMUNE_TO_ZOMBIFICATION, Boolean.valueOf(false));
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    output.putBoolean("IsImmuneToZombification", isImmuneToZombification());
    output.putInt("TimeInOverworld", this.timeInOverworld);
    output.putBoolean("CannotBeHunted", this.cannotBeHunted);
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    setImmuneToZombification(input.getBooleanOr("IsImmuneToZombification", false));
    this.timeInOverworld = input.getIntOr("TimeInOverworld", 0);
    setCannotBeHunted(input.getBooleanOr("CannotBeHunted", false));
  }
  
  public void setImmuneToZombification(boolean isImmuneToZombification) {
    getEntityData().set(DATA_IMMUNE_TO_ZOMBIFICATION, Boolean.valueOf(isImmuneToZombification));
  }
  
  private boolean isImmuneToZombification() {
    return getEntityData().get(DATA_IMMUNE_TO_ZOMBIFICATION);
  }
  
  public boolean isConverting() {
    return (!isImmuneToZombification() && !isNoAi() && level().environmentAttributes().getValue(EnvironmentAttributes.PIGLINS_ZOMBIFY, position()));
  }
  
  private void setCannotBeHunted(boolean cannotBeHunted) {
    this.cannotBeHunted = cannotBeHunted;
  }
  
  public boolean canBeHunted() {
    return (isAdult() && !this.cannotBeHunted);
  }
  
  public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
    Hoglin offspring = EntityTypes.HOGLIN.create(level, EntitySpawnReason.BREEDING);
    if (offspring != null)
      offspring.setPersistenceRequired(); 
    return offspring;
  }
  
  public boolean canFallInLove() {
    return (!HoglinAi.isPacified(this) && super.canFallInLove());
  }
  
  public SoundSource getSoundSource() {
    return SoundSource.HOSTILE;
  }
  
  protected SoundEvent getAmbientSound() {
    if (level().isClientSide())
      return null; 
    return HoglinAi.getSoundForCurrentActivity(this).orElse(null);
  }
  
  protected SoundEvent getHurtSound(DamageSource source) {
    return SoundEvents.HOGLIN_HURT;
  }
  
  protected SoundEvent getDeathSound() {
    return SoundEvents.HOGLIN_DEATH;
  }
  
  protected SoundEvent getSwimSound() {
    return SoundEvents.HOSTILE_SWIM;
  }
  
  protected SoundEvent getSwimSplashSound() {
    return SoundEvents.HOSTILE_SPLASH;
  }
  
  protected void playStepSound(BlockPos pos, BlockState blockState) {
    playSound(SoundEvents.HOGLIN_STEP, 0.15F, 1.0F);
  }
  
  public LivingEntity getTarget() {
    return getTargetFromBrain();
  }
}
