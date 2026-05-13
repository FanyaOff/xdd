package net.minecraft.world.entity.monster.zombie;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.util.TimeUtil;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.entity.EntityAttachments;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.SpearUseGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.ZombieAttackGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.target.ResetUniversalAngerTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

public class ZombifiedPiglin extends Zombie implements NeutralMob {
  private static final EntityDimensions BABY_DIMENSIONS = EntityDimensions.scalable(0.49F, 0.98F)
    .withEyeHeight(0.78F)
    .withAttachments(EntityAttachments.builder()
      .attach(EntityAttachment.VEHICLE, 0.0F, 0.1875F, 0.0F));
  
  private static final Identifier SPEED_MODIFIER_ATTACKING_ID = Identifier.withDefaultNamespace("attacking");
  
  private static final AttributeModifier SPEED_MODIFIER_ATTACKING = new AttributeModifier(SPEED_MODIFIER_ATTACKING_ID, 0.05D, AttributeModifier.Operation.ADD_VALUE);
  
  private static final UniformInt FIRST_ANGER_SOUND_DELAY = TimeUtil.rangeOfSeconds(0, 1);
  
  private int playFirstAngerSoundIn;
  
  private static final UniformInt PERSISTENT_ANGER_TIME = TimeUtil.rangeOfSeconds(20, 39);
  
  private long persistentAngerEndTime;
  
  private EntityReference<LivingEntity> persistentAngerTarget;
  
  private static final int ALERT_RANGE_Y = 10;
  
  private static final UniformInt ALERT_INTERVAL = TimeUtil.rangeOfSeconds(4, 6);
  
  private int ticksUntilNextAlert;
  
  public ZombifiedPiglin(EntityType<? extends ZombifiedPiglin> type, Level level) {
    super((EntityType)type, level);
    setPathfindingMalus(PathType.LAVA, 8.0F);
  }
  
  protected void addBehaviourGoals() {
    this.goalSelector.addGoal(1, new SpearUseGoal(this, 1.0D, 1.0D, 10.0F, 2.0F));
    this.goalSelector.addGoal(2, new ZombieAttackGoal(this, 1.0D, false));
    this.goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 1.0D));
    this.targetSelector.addGoal(1, new HurtByTargetGoal(this, new Class<?>[0]).setAlertOthers(new Class<?>[0]));
    this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, this::isAngryAt));
    this.targetSelector.addGoal(3, new ResetUniversalAngerTargetGoal(this, true));
  }
  
  public static AttributeSupplier.Builder createAttributes() {
    return Zombie.createAttributes()
      .add(Attributes.SPAWN_REINFORCEMENTS_CHANCE, 0.0D)
      .add(Attributes.MOVEMENT_SPEED, 0.23000000417232513D)
      .add(Attributes.ATTACK_DAMAGE, 5.0D);
  }
  
  public EntityDimensions getDefaultDimensions(Pose pose) {
    return isBaby() ? BABY_DIMENSIONS : super.getDefaultDimensions(pose);
  }
  
  protected boolean convertsInWater() {
    return false;
  }
  
  protected void customServerAiStep(ServerLevel level) {
    AttributeInstance speed = getAttribute(Attributes.MOVEMENT_SPEED);
    if (isAngry()) {
      if (!isBaby() && !speed.hasModifier(SPEED_MODIFIER_ATTACKING_ID))
        speed.addTransientModifier(SPEED_MODIFIER_ATTACKING); 
      maybePlayFirstAngerSound();
    } else if (speed.hasModifier(SPEED_MODIFIER_ATTACKING_ID)) {
      speed.removeModifier(SPEED_MODIFIER_ATTACKING_ID);
    } 
    updatePersistentAnger(level, true);
    if (getTarget() != null)
      maybeAlertOthers(); 
    super.customServerAiStep(level);
  }
  
  private void maybePlayFirstAngerSound() {
    if (this.playFirstAngerSoundIn > 0) {
      this.playFirstAngerSoundIn--;
      if (this.playFirstAngerSoundIn == 0)
        playAngerSound(); 
    } 
  }
  
  private void maybeAlertOthers() {
    if (this.ticksUntilNextAlert > 0) {
      this.ticksUntilNextAlert--;
      return;
    } 
    if (getSensing().hasLineOfSight(getTarget()))
      alertOthers(); 
    this.ticksUntilNextAlert = ALERT_INTERVAL.sample(this.random);
  }
  
  private void alertOthers() {
    double within = getAttributeValue(Attributes.FOLLOW_RANGE);
    AABB searchAabb = AABB.unitCubeFromLowerCorner(position()).inflate(within, 10.0D, within);
    level().<Entity>getEntitiesOfClass((Class)ZombifiedPiglin.class, searchAabb, EntitySelector.NO_SPECTATORS).stream()
      .filter(other -> (other != this))
      .filter(other -> (other.getTarget() == null))
      .filter(other -> !other.isAlliedTo(getTarget()))
      .forEach(other -> other.setTarget(getTarget()));
  }
  
  private void playAngerSound() {
    playSound(SoundEvents.ZOMBIFIED_PIGLIN_ANGRY, getSoundVolume() * 2.0F, getVoicePitch() * 1.8F);
  }
  
  public void setTarget(LivingEntity target) {
    if (getTarget() == null && target != null) {
      this.playFirstAngerSoundIn = FIRST_ANGER_SOUND_DELAY.sample(this.random);
      this.ticksUntilNextAlert = ALERT_INTERVAL.sample(this.random);
    } 
    super.setTarget(target);
  }
  
  public void startPersistentAngerTimer() {
    setTimeToRemainAngry((long)PERSISTENT_ANGER_TIME.sample(this.random));
  }
  
  public static boolean checkZombifiedPiglinSpawnRules(EntityType<ZombifiedPiglin> type, LevelAccessor level, EntitySpawnReason spawnReason, BlockPos pos, RandomSource random) {
    return (level.getDifficulty() != Difficulty.PEACEFUL && !level.getBlockState(pos.below()).is(Blocks.NETHER_WART_BLOCK));
  }
  
  public boolean checkSpawnObstruction(LevelReader level) {
    return (level.isUnobstructed(this) && !level.containsAnyLiquid(getBoundingBox()));
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    addPersistentAngerSaveData(output);
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    readPersistentAngerSaveData(level(), input);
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
  
  protected SoundEvent getAmbientSound() {
    return isAngry() ? SoundEvents.ZOMBIFIED_PIGLIN_ANGRY : SoundEvents.ZOMBIFIED_PIGLIN_AMBIENT;
  }
  
  protected SoundEvent getHurtSound(DamageSource source) {
    return SoundEvents.ZOMBIFIED_PIGLIN_HURT;
  }
  
  protected SoundEvent getDeathSound() {
    return SoundEvents.ZOMBIFIED_PIGLIN_DEATH;
  }
  
  public void populateDefaultEquipmentSlots(RandomSource random, DifficultyInstance difficulty) {
    setItemSlot(EquipmentSlot.MAINHAND, new ItemStack((random.nextInt(20) == 0) ? Items.GOLDEN_SPEAR : Items.GOLDEN_SWORD));
  }
  
  protected void randomizeReinforcementsChance() {
    getAttribute(Attributes.SPAWN_REINFORCEMENTS_CHANCE).setBaseValue(0.0D);
  }
  
  public EntityReference<LivingEntity> getPersistentAngerTarget() {
    return this.persistentAngerTarget;
  }
  
  public boolean isPreventingPlayerRest(ServerLevel level, Player player) {
    return isAngryAt(player, level);
  }
  
  public boolean wantsToPickUp(ServerLevel level, ItemStack itemStack) {
    return canHoldItem(itemStack);
  }
}
