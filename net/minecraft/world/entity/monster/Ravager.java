package net.minecraft.world.entity.monster;

import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class Ravager extends Raider {
  private static final Predicate<Entity> ROAR_TARGET_WITH_GRIEFING = entity -> (!(entity instanceof Ravager) && entity.isAlive());
  
  private static final Predicate<Entity> ROAR_TARGET_WITHOUT_GRIEFING = entity -> (ROAR_TARGET_WITH_GRIEFING.test(entity) && !entity.is(EntityTypes.ARMOR_STAND));
  
  private static final Predicate<LivingEntity> ROAR_TARGET_ON_CLIENT = e -> (!(e instanceof Ravager) && e.isAlive() && e.isLocalInstanceAuthoritative());
  
  private static final double BASE_MOVEMENT_SPEED = 0.3D;
  
  private static final double ATTACK_MOVEMENT_SPEED = 0.35D;
  
  private static final int STUNNED_COLOR = 8356754;
  
  private static final float STUNNED_COLOR_BLUE = 0.57254905F;
  
  private static final float STUNNED_COLOR_GREEN = 0.5137255F;
  
  private static final float STUNNED_COLOR_RED = 0.49803922F;
  
  public static final int ATTACK_DURATION = 10;
  
  public static final int STUN_DURATION = 40;
  
  private static final int DEFAULT_ATTACK_TICK = 0;
  
  private static final int DEFAULT_STUN_TICK = 0;
  
  private static final int DEFAULT_ROAR_TICK = 0;
  
  private int attackTick = 0;
  
  private int stunnedTick = 0;
  
  private int roarTick = 0;
  
  public Ravager(EntityType<? extends Ravager> type, Level level) {
    super((EntityType)type, level);
    this.xpReward = 20;
    setPathfindingMalus(PathType.LEAVES, 0.0F);
  }
  
  protected void registerGoals() {
    super.registerGoals();
    this.goalSelector.addGoal(0, new FloatGoal(this));
    this.goalSelector.addGoal(4, new MeleeAttackGoal(this, 1.0D, true));
    this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.4D));
    this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6.0F));
    this.goalSelector.addGoal(10, new LookAtPlayerGoal(this, Mob.class, 8.0F));
    this.targetSelector.addGoal(2, new HurtByTargetGoal(this, new Class<?>[] { Raider.class }).setAlertOthers(new Class<?>[0]));
    this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Player.class, true));
    this.targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, AbstractVillager.class, true, (target, level) -> !target.isBaby()));
    this.targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, IronGolem.class, true));
  }
  
  protected void updateControlFlags() {
    boolean noController = (!(getControllingPassenger() instanceof Mob) || getControllingPassenger().is(EntityTypeTags.RAIDERS));
    boolean notInBoat = !(getVehicle() instanceof net.minecraft.world.entity.vehicle.boat.AbstractBoat);
    this.goalSelector.setControlFlag(Goal.Flag.MOVE, noController);
    this.goalSelector.setControlFlag(Goal.Flag.JUMP, (noController && notInBoat));
    this.goalSelector.setControlFlag(Goal.Flag.LOOK, noController);
    this.goalSelector.setControlFlag(Goal.Flag.TARGET, noController);
  }
  
  public static AttributeSupplier.Builder createAttributes() {
    return Monster.createMonsterAttributes()
      .add(Attributes.MAX_HEALTH, 100.0D)
      .add(Attributes.MOVEMENT_SPEED, 0.3D)
      .add(Attributes.KNOCKBACK_RESISTANCE, 0.75D)
      .add(Attributes.ATTACK_DAMAGE, 12.0D)
      .add(Attributes.ATTACK_KNOCKBACK, 1.5D)
      .add(Attributes.FOLLOW_RANGE, 32.0D)
      .add(Attributes.STEP_HEIGHT, 1.0D);
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    output.putInt("AttackTick", this.attackTick);
    output.putInt("StunTick", this.stunnedTick);
    output.putInt("RoarTick", this.roarTick);
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    this.attackTick = input.getIntOr("AttackTick", 0);
    this.stunnedTick = input.getIntOr("StunTick", 0);
    this.roarTick = input.getIntOr("RoarTick", 0);
  }
  
  public SoundEvent getCelebrateSound() {
    return SoundEvents.RAVAGER_CELEBRATE;
  }
  
  public int getMaxHeadYRot() {
    return 45;
  }
  
  public void aiStep() {
    super.aiStep();
    if (!isAlive())
      return; 
    if (isImmobile()) {
      getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0D);
    } else {
      double maxSpeed = (getTarget() != null) ? 0.35D : 0.3D;
      double baseValue = getAttribute(Attributes.MOVEMENT_SPEED).getBaseValue();
      getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(Mth.lerp(0.1D, baseValue, maxSpeed));
    } 
    Level level = level();
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      if (this.horizontalCollision && serverLevel.getGameRules().get(GameRules.MOB_GRIEFING)) {
        boolean destroyedBlock = false;
        AABB bb = getBoundingBox().inflate(0.2D);
        for (BlockPos pos : BlockPos.betweenClosed(Mth.floor(bb.minX), Mth.floor(bb.minY), Mth.floor(bb.minZ), Mth.floor(bb.maxX), Mth.floor(bb.maxY), Mth.floor(bb.maxZ))) {
          BlockState state = serverLevel.getBlockState(pos);
          Block block = state.getBlock();
          if (block instanceof net.minecraft.world.level.block.LeavesBlock)
            destroyedBlock = (serverLevel.destroyBlock(pos, true, this) || destroyedBlock); 
        } 
        if (!destroyedBlock && onGround())
          jumpFromGround(); 
      } 
    } 
    if (this.roarTick > 0) {
      this.roarTick--;
      if (this.roarTick == 10)
        roar(); 
    } 
    if (this.attackTick > 0)
      this.attackTick--; 
    if (this.stunnedTick > 0) {
      this.stunnedTick--;
      stunEffect();
      if (this.stunnedTick == 0) {
        playSound(SoundEvents.RAVAGER_ROAR, 1.0F, 1.0F);
        this.roarTick = 20;
      } 
    } 
  }
  
  private void stunEffect() {
    if (this.random.nextInt(6) == 0) {
      double headX = getX() - (double)getBbWidth() * Math.sin((double)(this.yBodyRot * 0.017453292F)) + this.random.nextDouble() * 0.6D - 0.3D;
      double headY = getY() + (double)getBbHeight() - 0.3D;
      double headZ = getZ() + (double)getBbWidth() * Math.cos((double)(this.yBodyRot * 0.017453292F)) + this.random.nextDouble() * 0.6D - 0.3D;
      level().addParticle(ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, 0.49803922F, 0.5137255F, 0.57254905F), headX, headY, headZ, 0.0D, 0.0D, 0.0D);
    } 
  }
  
  protected boolean isImmobile() {
    return (super.isImmobile() || this.attackTick > 0 || this.stunnedTick > 0 || this.roarTick > 0);
  }
  
  public boolean hasLineOfSight(Entity target) {
    if (this.stunnedTick > 0 || this.roarTick > 0)
      return false; 
    return super.hasLineOfSight(target);
  }
  
  protected void blockedByItem(LivingEntity defender, DamageSource source, float damage) {
    if (this.roarTick == 0) {
      if (this.random.nextDouble() < 0.5D) {
        this.stunnedTick = 40;
        playSound(SoundEvents.RAVAGER_STUNNED, 1.0F, 1.0F);
        level().broadcastEntityEvent(this, (byte)39);
        defender.push(this);
      } else {
        strongKnockback(defender);
      } 
      defender.hurtMarked = true;
    } 
  }
  
  private void roar() {
    if (isAlive()) {
      Level level = level();
      if (level instanceof ServerLevel) {
        ServerLevel serverLevel = (ServerLevel)level;
        Predicate<Entity> targetSelector = serverLevel.getGameRules().get(GameRules.MOB_GRIEFING) ? ROAR_TARGET_WITH_GRIEFING : ROAR_TARGET_WITHOUT_GRIEFING;
        List<? extends LivingEntity> entities = (List)level().getEntitiesOfClass((Class)LivingEntity.class, getBoundingBox().inflate(4.0D), targetSelector);
        for (LivingEntity entity : entities) {
          if (!(entity instanceof net.minecraft.world.entity.monster.illager.AbstractIllager))
            entity.hurtServer(serverLevel, damageSources().mobAttack(this), 6.0F); 
          if (!(entity instanceof Player))
            strongKnockback(entity); 
        } 
        gameEvent(GameEvent.ENTITY_ACTION);
        serverLevel.broadcastEntityEvent(this, (byte)69);
      } 
    } 
  }
  
  private void applyRoarKnockbackClient() {
    List<? extends LivingEntity> entities = level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(4.0D), ROAR_TARGET_ON_CLIENT);
    for (LivingEntity entity : entities)
      strongKnockback(entity); 
  }
  
  private void strongKnockback(Entity entity) {
    double xd = entity.getX() - getX();
    double zd = entity.getZ() - getZ();
    double dd = Math.max(xd * xd + zd * zd, 0.001D);
    entity.push(xd / dd * 4.0D, 0.2D, zd / dd * 4.0D);
  }
  
  public void handleEntityEvent(byte id) {
    if (id == 4) {
      this.attackTick = 10;
      playSound(SoundEvents.RAVAGER_ATTACK, 1.0F, 1.0F);
    } else if (id == 39) {
      this.stunnedTick = 40;
    } else if (id == 69) {
      addRoarParticleEffects();
      applyRoarKnockbackClient();
    } 
    super.handleEntityEvent(id);
  }
  
  private void addRoarParticleEffects() {
    Vec3 center = getBoundingBox().getCenter();
    for (int i = 0; i < 40; i++) {
      double velocityX = this.random.nextGaussian() * 0.2D;
      double velocityY = this.random.nextGaussian() * 0.2D;
      double velocityZ = this.random.nextGaussian() * 0.2D;
      level().addParticle(ParticleTypes.POOF, center.x, center.y, center.z, velocityX, velocityY, velocityZ);
    } 
  }
  
  public int getAttackTick() {
    return this.attackTick;
  }
  
  public int getStunnedTick() {
    return this.stunnedTick;
  }
  
  public int getRoarTick() {
    return this.roarTick;
  }
  
  public boolean doHurtTarget(ServerLevel level, Entity target) {
    this.attackTick = 10;
    level.broadcastEntityEvent(this, (byte)4);
    playSound(SoundEvents.RAVAGER_ATTACK, 1.0F, 1.0F);
    return super.doHurtTarget(level, target);
  }
  
  protected SoundEvent getAmbientSound() {
    return SoundEvents.RAVAGER_AMBIENT;
  }
  
  protected SoundEvent getHurtSound(DamageSource source) {
    return SoundEvents.RAVAGER_HURT;
  }
  
  protected SoundEvent getDeathSound() {
    return SoundEvents.RAVAGER_DEATH;
  }
  
  protected void playStepSound(BlockPos pos, BlockState blockState) {
    playSound(SoundEvents.RAVAGER_STEP, 0.15F, 1.0F);
  }
  
  public boolean checkSpawnObstruction(LevelReader level) {
    return !level.containsAnyLiquid(getBoundingBox());
  }
  
  public void applyRaidBuffs(ServerLevel level, int wave, boolean isCaptain) {}
  
  public boolean canBeLeader() {
    return false;
  }
  
  protected AABB getAttackBoundingBox(double horizontalExpansion) {
    AABB defaultBB = super.getAttackBoundingBox(horizontalExpansion);
    return defaultBB.deflate(0.05D, 0.0D, 0.05D);
  }
}
