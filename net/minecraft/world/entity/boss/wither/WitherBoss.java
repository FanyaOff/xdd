package net.minecraft.world.entity.boss.wither;

import com.google.common.collect.ImmutableList;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.hurtingprojectile.WitherSkull;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public class WitherBoss extends Monster implements RangedAttackMob {
  private static final EntityDataAccessor<Integer> DATA_TARGET_A = SynchedEntityData.defineId(WitherBoss.class, EntityDataSerializers.INT);
  
  private static final EntityDataAccessor<Integer> DATA_TARGET_B = SynchedEntityData.defineId(WitherBoss.class, EntityDataSerializers.INT);
  
  private static final EntityDataAccessor<Integer> DATA_TARGET_C = SynchedEntityData.defineId(WitherBoss.class, EntityDataSerializers.INT);
  
  private static final List<EntityDataAccessor<Integer>> DATA_TARGETS = (List<EntityDataAccessor<Integer>>)ImmutableList.of(DATA_TARGET_A, DATA_TARGET_B, DATA_TARGET_C);
  
  private static final EntityDataAccessor<Integer> DATA_ID_INV = SynchedEntityData.defineId(WitherBoss.class, EntityDataSerializers.INT);
  
  private static final int INVULNERABLE_TICKS = 220;
  
  private static final int DEFAULT_INVULNERABLE_TICKS = 0;
  
  private final float[] xRotHeads = new float[2];
  
  private final float[] yRotHeads = new float[2];
  
  private final float[] xRotOHeads = new float[2];
  
  private final float[] yRotOHeads = new float[2];
  
  private final int[] nextHeadUpdate = new int[2];
  
  private final int[] idleHeadUpdates = new int[2];
  
  private int destroyBlocksTick;
  
  private final ServerBossEvent bossEvent;
  
  private static final TargetingConditions.Selector LIVING_ENTITY_SELECTOR = (target, level) -> (!target.is(EntityTypeTags.WITHER_FRIENDS) && target.attackable());
  
  private static final TargetingConditions TARGETING_CONDITIONS = TargetingConditions.forCombat().range(20.0D).selector(LIVING_ENTITY_SELECTOR);
  
  public WitherBoss(EntityType<? extends WitherBoss> type, Level level) {
    super((EntityType)type, level);
    this.bossEvent = Util.<ServerBossEvent>make(new ServerBossEvent(Mth.createInsecureUUID(this.random), getDisplayName(), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.PROGRESS), e -> e.setDarkenScreen(true));
    this.moveControl = new FlyingMoveControl(this, 10, false);
    setHealth(getMaxHealth());
    this.xpReward = 50;
  }
  
  protected PathNavigation createNavigation(Level level) {
    FlyingPathNavigation flyingPathNavigation = new FlyingPathNavigation(this, level);
    flyingPathNavigation.setCanOpenDoors(false);
    flyingPathNavigation.setCanFloat(true);
    return flyingPathNavigation;
  }
  
  protected void registerGoals() {
    this.goalSelector.addGoal(0, new WitherDoNothingGoal());
    this.goalSelector.addGoal(2, new RangedAttackGoal(this, 1.0D, 40, 20.0F));
    this.goalSelector.addGoal(5, new WaterAvoidingRandomFlyingGoal(this, 1.0D));
    this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
    this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    this.targetSelector.addGoal(1, new HurtByTargetGoal(this, new Class<?>[0]));
    this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 0, false, false, LIVING_ENTITY_SELECTOR));
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    super.defineSynchedData(entityData);
    entityData.define(DATA_TARGET_A, Integer.valueOf(0));
    entityData.define(DATA_TARGET_B, Integer.valueOf(0));
    entityData.define(DATA_TARGET_C, Integer.valueOf(0));
    entityData.define(DATA_ID_INV, Integer.valueOf(0));
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    output.putInt("Invul", getInvulnerableTicks());
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    setInvulnerableTicks(input.getIntOr("Invul", 0));
    if (hasCustomName())
      this.bossEvent.setName(getDisplayName()); 
  }
  
  public void setCustomName(Component name) {
    super.setCustomName(name);
    this.bossEvent.setName(getDisplayName());
  }
  
  protected SoundEvent getAmbientSound() {
    return SoundEvents.WITHER_AMBIENT;
  }
  
  protected SoundEvent getHurtSound(DamageSource source) {
    return SoundEvents.WITHER_HURT;
  }
  
  protected SoundEvent getDeathSound() {
    return SoundEvents.WITHER_DEATH;
  }
  
  public void aiStep() {
    Vec3 deltaMovement = getDeltaMovement().multiply(1.0D, 0.6D, 1.0D);
    if (!level().isClientSide() && getAlternativeTarget(0) > 0) {
      Entity entity = level().getEntity(getAlternativeTarget(0));
      if (entity != null) {
        double yd = deltaMovement.y;
        if (getY() < entity.getY() || (!isPowered() && getY() < entity.getY() + 5.0D)) {
          yd = Math.max(0.0D, yd);
          yd += 0.3D - yd * 0.6000000238418579D;
        } 
        deltaMovement = new Vec3(deltaMovement.x, yd, deltaMovement.z);
        Vec3 delta = new Vec3(entity.getX() - getX(), 0.0D, entity.getZ() - getZ());
        if (delta.horizontalDistanceSqr() > 9.0D) {
          Vec3 scale = delta.normalize();
          deltaMovement = deltaMovement.add(scale.x * 0.3D - deltaMovement.x * 0.6D, 0.0D, scale.z * 0.3D - deltaMovement.z * 0.6D);
        } 
      } 
    } 
    setDeltaMovement(deltaMovement);
    if (deltaMovement.horizontalDistanceSqr() > 0.05D)
      setYRot((float)Mth.atan2(deltaMovement.z, deltaMovement.x) * 57.295776F - 90.0F); 
    super.aiStep();
    for (int j = 0; j < 2; j++) {
      this.yRotOHeads[j] = this.yRotHeads[j];
      this.xRotOHeads[j] = this.xRotHeads[j];
    } 
    for (int i = 0; i < 2; i++) {
      int entityId = getAlternativeTarget(i + 1);
      Entity entity = null;
      if (entityId > 0)
        entity = level().getEntity(entityId); 
      if (entity != null) {
        double hx = getHeadX(i + 1);
        double hy = getHeadY(i + 1);
        double hz = getHeadZ(i + 1);
        double xd = entity.getX() - hx;
        double yd = entity.getEyeY() - hy;
        double zd = entity.getZ() - hz;
        double sd = Math.sqrt(xd * xd + zd * zd);
        float yRotD = (float)(Mth.atan2(zd, xd) * 57.2957763671875D) - 90.0F;
        float xRotD = (float)-(Mth.atan2(yd, sd) * 57.2957763671875D);
        this.xRotHeads[i] = rotlerp(this.xRotHeads[i], xRotD, 40.0F);
        this.yRotHeads[i] = rotlerp(this.yRotHeads[i], yRotD, 10.0F);
      } else {
        this.yRotHeads[i] = rotlerp(this.yRotHeads[i], this.yBodyRot, 10.0F);
      } 
    } 
    boolean isPowered = isPowered();
    for (int k = 0; k < 3; k++) {
      double hx = getHeadX(k);
      double hy = getHeadY(k);
      double hz = getHeadZ(k);
      float radius = 0.3F * getScale();
      level().addParticle(ParticleTypes.SMOKE, hx + this.random.nextGaussian() * (double)radius, hy + this.random.nextGaussian() * (double)radius, hz + this.random.nextGaussian() * (double)radius, 0.0D, 0.0D, 0.0D);
      if (isPowered && level().getRandom().nextInt(4) == 0)
        level().addParticle(ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, 0.7F, 0.7F, 0.5F), hx + this.random.nextGaussian() * (double)radius, hy + this.random.nextGaussian() * (double)radius, hz + this.random.nextGaussian() * (double)radius, 0.0D, 0.0D, 0.0D); 
    } 
    if (getInvulnerableTicks() > 0) {
      float height = 3.3F * getScale();
      for (int m = 0; m < 3; m++)
        level().addParticle(ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, 0.7F, 0.7F, 0.9F), getX() + this.random.nextGaussian(), getY() + (double)(this.random.nextFloat() * height), getZ() + this.random.nextGaussian(), 0.0D, 0.0D, 0.0D); 
    } 
  }
  
  protected void customServerAiStep(ServerLevel level) {
    if (getInvulnerableTicks() > 0) {
      int newCount = getInvulnerableTicks() - 1;
      this.bossEvent.setProgress(1.0F - (float)newCount / 220.0F);
      if (newCount <= 0) {
        level.explode(this, getX(), getEyeY(), getZ(), 7.0F, false, Level.ExplosionInteraction.MOB);
        if (!isSilent())
          level.globalLevelEvent(1023, blockPosition(), 0); 
      } 
      setInvulnerableTicks(newCount);
      if (this.tickCount % 10 == 0)
        heal(10.0F); 
      return;
    } 
    super.customServerAiStep(level);
    for (int i = 1; i < 3; i++) {
      if (this.tickCount >= this.nextHeadUpdate[i - 1]) {
        this.nextHeadUpdate[i - 1] = this.tickCount + 10 + this.random.nextInt(10);
        this.idleHeadUpdates[i - 1] = this.idleHeadUpdates[i - 1] + 1;
        if ((level.getDifficulty() == Difficulty.NORMAL || level.getDifficulty() == Difficulty.HARD) && this.idleHeadUpdates[i - 1] > 15) {
          float hrange = 10.0F;
          float vrange = 5.0F;
          double xt = Mth.nextDouble(this.random, getX() - 10.0D, getX() + 10.0D);
          double yt = Mth.nextDouble(this.random, getY() - 5.0D, getY() + 5.0D);
          double zt = Mth.nextDouble(this.random, getZ() - 10.0D, getZ() + 10.0D);
          performRangedAttack(i + 1, xt, yt, zt, true);
          this.idleHeadUpdates[i - 1] = 0;
        } 
        int headTarget = getAlternativeTarget(i);
        if (headTarget > 0) {
          LivingEntity current = (LivingEntity)level.getEntity(headTarget);
          if (current == null || !canAttack(current) || distanceToSqr(current) > 900.0D || !hasLineOfSight(current)) {
            setAlternativeTarget(i, 0);
          } else {
            performRangedAttack(i + 1, current);
            this.nextHeadUpdate[i - 1] = this.tickCount + 40 + this.random.nextInt(20);
            this.idleHeadUpdates[i - 1] = 0;
          } 
        } else {
          List<LivingEntity> entities = level.getNearbyEntities(LivingEntity.class, TARGETING_CONDITIONS, this, getBoundingBox().inflate(20.0D, 8.0D, 20.0D));
          if (!entities.isEmpty()) {
            LivingEntity selected = entities.get(this.random.nextInt(entities.size()));
            setAlternativeTarget(i, selected.getId());
          } 
        } 
      } 
    } 
    if (getTarget() != null) {
      setAlternativeTarget(0, getTarget().getId());
    } else {
      setAlternativeTarget(0, 0);
    } 
    if (this.destroyBlocksTick > 0) {
      this.destroyBlocksTick--;
      if (this.destroyBlocksTick == 0 && level.getGameRules().get(GameRules.MOB_GRIEFING)) {
        boolean destroyed = false;
        int width = Mth.floor(getBbWidth() / 2.0F + 1.0F);
        int height = Mth.floor(getBbHeight());
        for (BlockPos blockPos : BlockPos.betweenClosed(
            getBlockX() - width, getBlockY(), getBlockZ() - width, 
            getBlockX() + width, getBlockY() + height, getBlockZ() + width)) {
          BlockState state = level.getBlockState(blockPos);
          if (canDestroy(state))
            destroyed = (level.destroyBlock(blockPos, true, this) || destroyed); 
        } 
        if (destroyed)
          level.levelEvent(null, 1022, blockPosition(), 0); 
      } 
    } 
    if (this.tickCount % 20 == 0)
      heal(1.0F); 
    this.bossEvent.setProgress(getHealth() / getMaxHealth());
  }
  
  public static boolean canDestroy(BlockState state) {
    return (!state.isAir() && !state.is(BlockTags.WITHER_IMMUNE));
  }
  
  public void makeInvulnerable() {
    setInvulnerableTicks(220);
    this.bossEvent.setProgress(0.0F);
    setHealth(getMaxHealth() / 3.0F);
  }
  
  public void makeStuckInBlock(BlockState blockState, Vec3 speedMultiplier) {}
  
  public void startSeenByPlayer(ServerPlayer player) {
    super.startSeenByPlayer(player);
    this.bossEvent.addPlayer(player);
  }
  
  public void stopSeenByPlayer(ServerPlayer player) {
    super.stopSeenByPlayer(player);
    this.bossEvent.removePlayer(player);
  }
  
  private double getHeadX(int index) {
    if (index <= 0)
      return getX(); 
    float headAngle = (this.yBodyRot + (float)(180 * (index - 1))) * 0.017453292F;
    float cos = Mth.cos((double)headAngle);
    return getX() + (double)cos * 1.3D * (double)getScale();
  }
  
  private double getHeadY(int index) {
    float height = (index <= 0) ? 3.0F : 2.2F;
    return getY() + (double)(height * getScale());
  }
  
  private double getHeadZ(int index) {
    if (index <= 0)
      return getZ(); 
    float headAngle = (this.yBodyRot + (float)(180 * (index - 1))) * 0.017453292F;
    float sin = Mth.sin((double)headAngle);
    return getZ() + (double)sin * 1.3D * (double)getScale();
  }
  
  private float rotlerp(float a, float b, float max) {
    float diff = Mth.wrapDegrees(b - a);
    if (diff > max)
      diff = max; 
    if (diff < -max)
      diff = -max; 
    return a + diff;
  }
  
  private void performRangedAttack(int head, LivingEntity target) {
    performRangedAttack(head, target.getX(), target.getY() + (double)target.getEyeHeight() * 0.5D, target.getZ(), (head == 0 && this.random.nextFloat() < 0.001F));
  }
  
  private void performRangedAttack(int head, double tx, double ty, double tz, boolean dangerous) {
    if (!isSilent())
      level().levelEvent(null, 1024, blockPosition(), 0); 
    double hx = getHeadX(head);
    double hy = getHeadY(head);
    double hz = getHeadZ(head);
    double xd = tx - hx;
    double yd = ty - hy;
    double zd = tz - hz;
    Vec3 direction = new Vec3(xd, yd, zd);
    WitherSkull entity = new WitherSkull(level(), this, direction.normalize());
    entity.setOwner(this);
    if (dangerous)
      entity.setDangerous(true); 
    entity.setPos(hx, hy, hz);
    level().addFreshEntity(entity);
  }
  
  public void performRangedAttack(LivingEntity target, float power) {
    performRangedAttack(0, target);
  }
  
  public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
    if (isInvulnerableTo(level, source))
      return false; 
    if (source.is(DamageTypeTags.WITHER_IMMUNE_TO) || source.getEntity() instanceof WitherBoss)
      return false; 
    if (getInvulnerableTicks() > 0 && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY))
      return false; 
    if (isPowered()) {
      Entity directEntity = source.getDirectEntity();
      if (directEntity instanceof net.minecraft.world.entity.projectile.arrow.AbstractArrow || directEntity instanceof net.minecraft.world.entity.projectile.hurtingprojectile.windcharge.WindCharge)
        return false; 
    } 
    Entity sourceEntity = source.getEntity();
    if (sourceEntity != null && 
      sourceEntity.is(EntityTypeTags.WITHER_FRIENDS))
      return false; 
    if (this.destroyBlocksTick <= 0)
      this.destroyBlocksTick = 20; 
    for (int i = 0; i < this.idleHeadUpdates.length; i++)
      this.idleHeadUpdates[i] = this.idleHeadUpdates[i] + 3; 
    return super.hurtServer(level, source, damage);
  }
  
  protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean killedByPlayer) {
    super.dropCustomDeathLoot(level, source, killedByPlayer);
    ItemEntity netherStar = spawnAtLocation(level, Items.NETHER_STAR);
    if (netherStar != null)
      netherStar.setExtendedLifetime(); 
  }
  
  public void checkDespawn() {
    if (level().getDifficulty() == Difficulty.PEACEFUL && !getType().isAllowedInPeaceful()) {
      discard();
      return;
    } 
    this.noActionTime = 0;
  }
  
  public boolean addEffect(MobEffectInstance newEffect, Entity source) {
    return false;
  }
  
  public static AttributeSupplier.Builder createAttributes() {
    return Monster.createMonsterAttributes()
      .add(Attributes.MAX_HEALTH, 300.0D)
      .add(Attributes.MOVEMENT_SPEED, 0.6000000238418579D)
      .add(Attributes.FLYING_SPEED, 0.6000000238418579D)
      .add(Attributes.FOLLOW_RANGE, 40.0D)
      .add(Attributes.ARMOR, 4.0D);
  }
  
  public float[] getHeadYRots() {
    return this.yRotHeads;
  }
  
  public float[] getHeadXRots() {
    return this.xRotHeads;
  }
  
  public int getInvulnerableTicks() {
    return this.entityData.get(DATA_ID_INV);
  }
  
  public void setInvulnerableTicks(int invulnerableTicks) {
    this.entityData.set(DATA_ID_INV, Integer.valueOf(invulnerableTicks));
  }
  
  public int getAlternativeTarget(int headIndex) {
    return this.entityData.get(DATA_TARGETS.get(headIndex));
  }
  
  public void setAlternativeTarget(int headIndex, int entityId) {
    this.entityData.set(DATA_TARGETS.get(headIndex), Integer.valueOf(entityId));
  }
  
  public boolean isPowered() {
    return (getHealth() <= getMaxHealth() / 2.0F);
  }
  
  protected boolean canRide(Entity vehicle) {
    return false;
  }
  
  public boolean canUsePortal(boolean ignorePassenger) {
    return false;
  }
  
  private class WitherDoNothingGoal extends Goal {
    public WitherDoNothingGoal() {
      setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.JUMP, Goal.Flag.LOOK));
    }
    
    public boolean canUse() {
      return (WitherBoss.this.getInvulnerableTicks() > 0);
    }
  }
  
  public boolean canBeAffected(MobEffectInstance newEffect) {
    if (newEffect.is(MobEffects.WITHER))
      return false; 
    return super.canBeAffected(newEffect);
  }
}
