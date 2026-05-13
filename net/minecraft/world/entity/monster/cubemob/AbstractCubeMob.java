package net.minecraft.world.entity.monster.cubemob;

import com.google.common.annotations.VisibleForTesting;
import java.util.EnumSet;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.ConversionParams;
import net.minecraft.world.entity.ConversionType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.PlayerTeam;

public abstract class AbstractCubeMob extends AgeableMob {
  protected static final EntityDataAccessor<Integer> ID_SIZE = SynchedEntityData.defineId(AbstractCubeMob.class, EntityDataSerializers.INT);
  
  public static final int MIN_SIZE = 1;
  
  public static final int MAX_SIZE = 127;
  
  public static final int MAX_NATURAL_SIZE = 4;
  
  private static final boolean DEFAULT_WAS_ON_GROUND = false;
  
  public float targetSquish;
  
  public float squish;
  
  public float oSquish;
  
  private boolean wasOnGround = false;
  
  protected AbstractCubeMob(EntityType<? extends AbstractCubeMob> type, Level level) {
    super((EntityType)type, level);
    fixupDimensions();
    this.moveControl = new CubeMobMoveControl(this);
  }
  
  protected void registerGoals() {
    this.goalSelector.addGoal(1, new CubeMobFloatGoal(this));
    this.goalSelector.addGoal(4, new CubeMobRandomDirectionGoal(this));
    this.goalSelector.addGoal(5, new CubeMobKeepOnJumpingGoal(this));
    addBehaviourGoals();
    addTargetingGoals();
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    super.defineSynchedData(entityData);
    entityData.define(ID_SIZE, Integer.valueOf(1));
  }
  
  @VisibleForTesting
  public void setSize(int size, boolean updateHealth) {
    int actualSize = Mth.clamp(size, 1, 127);
    this.entityData.set(ID_SIZE, Integer.valueOf(actualSize));
    reapplyPosition();
    refreshDimensions();
    setcubeMobHealth(actualSize);
    getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue((double)(0.2F + 0.1F * (float)actualSize));
    if (updateHealth)
      setHealth(getMaxHealth()); 
  }
  
  protected void setcubeMobHealth(int actualSize) {
    getAttribute(Attributes.MAX_HEALTH).setBaseValue((double)(actualSize * actualSize));
  }
  
  public int getSize() {
    return this.entityData.get(ID_SIZE);
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    output.putInt("Size", getSize() - 1);
    output.putBoolean("wasOnGround", this.wasOnGround);
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    setSize(input.getIntOr("Size", 0) + 1, false);
    super.readAdditionalSaveData(input);
    this.wasOnGround = input.getBooleanOr("wasOnGround", false);
  }
  
  public boolean isTiny() {
    return (getSize() <= 1);
  }
  
  public void tick() {
    this.oSquish = this.squish;
    this.squish += (this.targetSquish - this.squish) * 0.5F;
    super.tick();
    if (onGround() && !this.wasOnGround) {
      float size = getDimensions(getPose()).width() * 2.0F;
      float radius = size / 2.0F;
      for (int i = 0; (float)i < size * 16.0F; i++) {
        float dir = this.random.nextFloat() * 6.2831855F;
        float d = this.random.nextFloat() * 0.5F + 0.5F;
        float xd = Mth.sin((double)dir) * radius * d;
        float zd = Mth.cos((double)dir) * radius * d;
        ParticleOptions particleType = getParticleType();
        if (particleType != null)
          level().addParticle(particleType, getX() + (double)xd, getY(), getZ() + (double)zd, 0.0D, 0.0D, 0.0D); 
      } 
      playSound(getSquishSound(), getSoundVolume(), ((this.random.nextFloat() - this.random.nextFloat()) * 0.2F + 1.0F) / 0.8F);
      this.targetSquish = -0.5F;
    } else if (!onGround() && this.wasOnGround) {
      this.targetSquish = 1.0F;
    } 
    this.wasOnGround = onGround();
    decreaseSquish();
  }
  
  protected void decreaseSquish() {
    this.targetSquish *= 0.6F;
  }
  
  protected int getJumpDelay() {
    return this.random.nextInt(20) + 10;
  }
  
  public void refreshDimensions() {
    double oldX = getX();
    double oldY = getY();
    double oldZ = getZ();
    super.refreshDimensions();
    setPos(oldX, oldY, oldZ);
  }
  
  public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
    if (ID_SIZE.equals(accessor)) {
      refreshDimensions();
      setYRot(this.yHeadRot);
      this.yBodyRot = this.yHeadRot;
      if (isInWater() && 
        this.random.nextInt(20) == 0)
        doWaterSplashEffect(); 
    } 
    super.onSyncedDataUpdated(accessor);
  }
  
  public EntityType<? extends AbstractCubeMob> getType() {
    return (EntityType)super.getType();
  }
  
  public void remove(Entity.RemovalReason reason) {
    int size = getSize();
    if (!level().isClientSide() && size > 1 && isDeadOrDying()) {
      float width = getDimensions(getPose()).width();
      float xzCubeSpawnOffset = width / 2.0F;
      int halfSize = size / 2;
      int count = getSplitCount();
      PlayerTeam team = getTeam();
      for (int i = 0; i < count; i++) {
        float xd = ((float)(i % 2) - 0.5F) * xzCubeSpawnOffset;
        float zd = ((float)(i / 2) - 0.5F) * xzCubeSpawnOffset;
        convertTo(getType(), new ConversionParams(ConversionType.SPLIT_ON_DEATH, false, false, team), EntitySpawnReason.TRIGGERED, cubeMob -> 
            setUpSplitCube(cubeMob, halfSize, xd, zd));
      } 
    } 
    super.remove(reason);
  }
  
  protected void setUpSplitCube(AbstractCubeMob cubeMob, int halfSize, float xd, float zd) {
    cubeMob.setSize(halfSize, true);
    cubeMob.snapTo(getX() + (double)xd, getY() + 0.5D, getZ() + (double)zd, this.random.nextFloat() * 360.0F, 0.0F);
  }
  
  protected int getSplitCount() {
    return 2 + this.random.nextInt(3);
  }
  
  public void push(Entity entity) {
    super.push(entity);
    if (entity instanceof net.minecraft.world.entity.animal.golem.IronGolem && isDealsDamage())
      dealDamage((LivingEntity)entity); 
  }
  
  public void playerTouch(Player player) {
    if (isDealsDamage())
      dealDamage(player); 
  }
  
  protected void dealDamage(LivingEntity target) {
    Level level = level();
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      if (isAlive() && 
        isWithinMeleeAttackRange(target) && hasLineOfSight(target)) {
        DamageSource damageSource = damageSources().mobAttack(this);
        if (target.hurtServer(serverLevel, damageSource, getAttackDamage())) {
          playSound(SoundEvents.SLIME_ATTACK, 1.0F, (this.random.nextFloat() - this.random.nextFloat()) * 0.2F + 1.0F);
          EnchantmentHelper.doPostAttackEffects(serverLevel, target, damageSource);
        } 
      } 
    } 
  }
  
  protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
    return new Vec3(0.0D, (double)dimensions.height() - 0.015625D * (double)getSize() * (double)scale, 0.0D);
  }
  
  protected boolean isDealsDamage() {
    return (!isTiny() && isEffectiveAi());
  }
  
  protected float getAttackDamage() {
    return (float)getAttributeValue(Attributes.ATTACK_DAMAGE);
  }
  
  protected static class CubeMobMoveControl<T extends AbstractCubeMob> extends MoveControl<T> {
    private float yRot;
    
    private int jumpDelay;
    
    private boolean isAggressive;
    
    public CubeMobMoveControl(T cubeMob) {
      super(cubeMob);
      this.yRot = 180.0F * cubeMob.getYRot() / 3.1415927F;
    }
    
    public void setDirection(float yRot, boolean isAggressive) {
      this.yRot = yRot;
      this.isAggressive = isAggressive;
    }
    
    public void setWantedMovement(double speedModifier) {
      this.speedModifier = speedModifier;
      this.operation = MoveControl.Operation.MOVE_TO;
    }
    
    public void tick() {
      ((AbstractCubeMob)this.mob).setYRot(rotlerp(((AbstractCubeMob)this.mob).getYRot(), this.yRot, 90.0F));
      ((AbstractCubeMob)this.mob).yHeadRot = ((AbstractCubeMob)this.mob).getYRot();
      ((AbstractCubeMob)this.mob).yBodyRot = ((AbstractCubeMob)this.mob).getYRot();
      if (this.operation != MoveControl.Operation.MOVE_TO) {
        ((AbstractCubeMob)this.mob).setZza(0.0F);
        return;
      } 
      this.operation = MoveControl.Operation.WAIT;
      if (((AbstractCubeMob)this.mob).onGround()) {
        ((AbstractCubeMob)this.mob).setSpeed((float)(this.speedModifier * ((AbstractCubeMob)this.mob).getAttributeValue(Attributes.MOVEMENT_SPEED)));
        if (this.jumpDelay-- <= 0) {
          this.jumpDelay = ((AbstractCubeMob)this.mob).getJumpDelay();
          if (this.isAggressive)
            this.jumpDelay /= 3; 
          ((AbstractCubeMob)this.mob).getJumpControl().jump();
          if (((AbstractCubeMob)this.mob).doPlayJumpSound())
            ((AbstractCubeMob)this.mob).playSound(((AbstractCubeMob)this.mob).getJumpSound(), ((AbstractCubeMob)this.mob).getSoundVolume(), ((AbstractCubeMob)this.mob).getSoundPitch()); 
        } else {
          ((AbstractCubeMob)this.mob).xxa = 0.0F;
          ((AbstractCubeMob)this.mob).zza = 0.0F;
          ((AbstractCubeMob)this.mob).setSpeed(0.0F);
        } 
      } else {
        ((AbstractCubeMob)this.mob).setSpeed((float)(this.speedModifier * ((AbstractCubeMob)this.mob).getAttributeValue(Attributes.MOVEMENT_SPEED)));
      } 
    }
  }
  
  public EntityDimensions getDefaultDimensions(Pose pose) {
    return getType().getDimensions().scale((float)getSize());
  }
  
  protected static class CubeMobAttackGoal extends Goal {
    private final AbstractCubeMob cubeMob;
    
    private int growTiredTimer;
    
    public CubeMobAttackGoal(AbstractCubeMob cubeMob) {
      this.cubeMob = cubeMob;
      setFlags(EnumSet.of(Goal.Flag.LOOK));
    }
    
    public boolean canUse() {
      LivingEntity target = this.cubeMob.getTarget();
      if (target == null)
        return false; 
      if (!this.cubeMob.canAttack(target))
        return false; 
      return this.cubeMob.getMoveControl() instanceof AbstractCubeMob.CubeMobMoveControl;
    }
    
    public void start() {
      this.growTiredTimer = reducedTickDelay(300);
      super.start();
    }
    
    public boolean canContinueToUse() {
      LivingEntity target = this.cubeMob.getTarget();
      if (target == null)
        return false; 
      if (!this.cubeMob.canAttack(target))
        return false; 
      if (--this.growTiredTimer <= 0)
        return false; 
      return true;
    }
    
    public boolean requiresUpdateEveryTick() {
      return true;
    }
    
    public void tick() {
      LivingEntity target = this.cubeMob.getTarget();
      if (target != null)
        this.cubeMob.lookAt(target, 10.0F, 10.0F); 
      MoveControl moveControl = this.cubeMob.getMoveControl();
      if (moveControl instanceof AbstractCubeMob.CubeMobMoveControl) {
        AbstractCubeMob.CubeMobMoveControl cubeMobMoveControl = (AbstractCubeMob.CubeMobMoveControl)moveControl;
        cubeMobMoveControl.setDirection(this.cubeMob.getYRot(), this.cubeMob.isDealsDamage());
      } 
    }
  }
  
  private static class CubeMobRandomDirectionGoal extends Goal {
    private final AbstractCubeMob cubeMob;
    
    private float chosenDegrees;
    
    private int nextRandomizeTime;
    
    public CubeMobRandomDirectionGoal(AbstractCubeMob cubeMob) {
      this.cubeMob = cubeMob;
      setFlags(EnumSet.of(Goal.Flag.LOOK));
    }
    
    public boolean canUse() {
      return (this.cubeMob.getTarget() == null && (this.cubeMob.onGround() || this.cubeMob.isInWater() || this.cubeMob.isInLava() || this.cubeMob.hasEffect(MobEffects.LEVITATION)) && this.cubeMob.getMoveControl() instanceof AbstractCubeMob.CubeMobMoveControl);
    }
    
    public void tick() {
      if (--this.nextRandomizeTime <= 0) {
        this.nextRandomizeTime = adjustedTickDelay(40 + this.cubeMob.getRandom().nextInt(60));
        this.chosenDegrees = (float)this.cubeMob.getRandom().nextInt(360);
      } 
      MoveControl moveControl = this.cubeMob.getMoveControl();
      if (moveControl instanceof AbstractCubeMob.CubeMobMoveControl) {
        AbstractCubeMob.CubeMobMoveControl cubeMobMoveControl = (AbstractCubeMob.CubeMobMoveControl)moveControl;
        cubeMobMoveControl.setDirection(this.chosenDegrees, false);
      } 
    }
  }
  
  private static class CubeMobFloatGoal extends Goal {
    private final AbstractCubeMob cubeMob;
    
    public CubeMobFloatGoal(AbstractCubeMob mob) {
      this.cubeMob = mob;
      setFlags(EnumSet.of(Goal.Flag.JUMP, Goal.Flag.MOVE));
      mob.getNavigation().setCanFloat(true);
    }
    
    public boolean canUse() {
      return ((this.cubeMob.isInWater() || this.cubeMob.isInLava()) && this.cubeMob.getMoveControl() instanceof AbstractCubeMob.CubeMobMoveControl);
    }
    
    public boolean requiresUpdateEveryTick() {
      return true;
    }
    
    public void tick() {
      if (this.cubeMob.getRandom().nextFloat() < 0.8F)
        this.cubeMob.getJumpControl().jump(); 
      MoveControl moveControl = this.cubeMob.getMoveControl();
      if (moveControl instanceof AbstractCubeMob.CubeMobMoveControl) {
        AbstractCubeMob.CubeMobMoveControl cubeMobMoveControl = (AbstractCubeMob.CubeMobMoveControl)moveControl;
        cubeMobMoveControl.setWantedMovement(1.2D);
      } 
    }
  }
  
  private static class CubeMobKeepOnJumpingGoal extends Goal {
    private final AbstractCubeMob cubeMob;
    
    public CubeMobKeepOnJumpingGoal(AbstractCubeMob mob) {
      this.cubeMob = mob;
      setFlags(EnumSet.of(Goal.Flag.JUMP, Goal.Flag.MOVE));
    }
    
    public boolean canUse() {
      return !this.cubeMob.isPassenger();
    }
    
    public void tick() {
      MoveControl moveControl = this.cubeMob.getMoveControl();
      if (moveControl instanceof AbstractCubeMob.CubeMobMoveControl) {
        AbstractCubeMob.CubeMobMoveControl cubeMobMoveControl = (AbstractCubeMob.CubeMobMoveControl)moveControl;
        cubeMobMoveControl.setWantedMovement(1.0D);
      } 
    }
  }
  
  public void jumpFromGround() {
    Vec3 movement = getDeltaMovement();
    setDeltaMovement(movement.x, (double)getJumpPower(), movement.z);
    this.needsSync = true;
  }
  
  public SoundSource getSoundSource() {
    return SoundSource.HOSTILE;
  }
  
  protected float getSoundVolume() {
    return 0.4F * (float)getSize();
  }
  
  public int getMaxHeadXRot() {
    return 0;
  }
  
  protected boolean doPlayJumpSound() {
    return (getSize() > 0);
  }
  
  public float getSoundPitch() {
    float pitchAdjuster = isTiny() ? 1.4F : 0.8F;
    return ((this.random.nextFloat() - this.random.nextFloat()) * 0.2F + 1.0F) * pitchAdjuster;
  }
  
  public AbstractCubeMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
    return null;
  }
  
  public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason, SpawnGroupData groupData) {
    SpawnGroupData data = super.finalizeSpawn(level, difficulty, spawnReason, groupData);
    setSpawnSize(level, difficulty);
    return data;
  }
  
  protected void setSpawnSize(ServerLevelAccessor level, DifficultyInstance difficulty) {
    RandomSource random = level.getRandom();
    int sizeScale = random.nextInt(3);
    if (sizeScale < 2 && random.nextFloat() < 0.5F * difficulty.getSpecialMultiplier())
      sizeScale++; 
    int size = 1 << sizeScale;
    setSize(size, true);
  }
  
  protected abstract void addBehaviourGoals();
  
  protected abstract void addTargetingGoals();
  
  protected abstract ParticleOptions getParticleType();
  
  protected abstract SoundEvent getJumpSound();
  
  protected abstract SoundEvent getHurtSound(DamageSource paramDamageSource);
  
  protected abstract SoundEvent getDeathSound();
  
  protected abstract SoundEvent getSquishSound();
}
