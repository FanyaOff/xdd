package net.minecraft.world.entity.monster;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.ai.control.LookControl;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.animal.feline.Cat;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public class Phantom extends Mob implements Enemy {
  public static final float FLAP_DEGREES_PER_TICK = 7.448451F;
  
  public static final int TICKS_PER_FLAP = Mth.ceil(24.166098F);
  
  private static final EntityDataAccessor<Integer> ID_SIZE = SynchedEntityData.defineId(Phantom.class, EntityDataSerializers.INT);
  
  private Vec3 moveTargetPoint = Vec3.ZERO;
  
  private BlockPos anchorPoint;
  
  private enum AttackPhase {
    CIRCLE, SWOOP;
  }
  
  private AttackPhase attackPhase = AttackPhase.CIRCLE;
  
  public Phantom(EntityType<? extends Phantom> type, Level level) {
    super((EntityType)type, level);
    this.lookControl = new PhantomLookControl(this);
  }
  
  public boolean isFlapping() {
    return ((getUniqueFlapTickOffset() + this.tickCount) % TICKS_PER_FLAP == 0);
  }
  
  protected BodyRotationControl createBodyControl() {
    return new PhantomBodyRotationControl(this);
  }
  
  protected void registerGoals() {
    this.goalSelector.addGoal(1, new PhantomAttackStrategyGoal());
    this.goalSelector.addGoal(2, new PhantomSweepAttackGoal());
    this.goalSelector.addGoal(3, new PhantomCircleAroundAnchorGoal());
    this.targetSelector.addGoal(1, new PhantomAttackPlayerTargetGoal());
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    super.defineSynchedData(entityData);
    entityData.define(ID_SIZE, Integer.valueOf(0));
  }
  
  public void setPhantomSize(int size) {
    this.entityData.set(ID_SIZE, Integer.valueOf(Mth.clamp(size, 0, 64)));
  }
  
  private void updatePhantomSizeInfo() {
    refreshDimensions();
    getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue((double)(6 + getPhantomSize()));
  }
  
  public int getPhantomSize() {
    return this.entityData.get(ID_SIZE);
  }
  
  public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
    if (ID_SIZE.equals(accessor))
      updatePhantomSizeInfo(); 
    super.onSyncedDataUpdated(accessor);
  }
  
  public int getUniqueFlapTickOffset() {
    return getId() * 3;
  }
  
  public void tick() {
    super.tick();
    if (level().isClientSide()) {
      float anim = Mth.cos((double)((float)(getUniqueFlapTickOffset() + this.tickCount) * 7.448451F * 0.017453292F + 3.1415927F));
      float nextAnim = Mth.cos((double)((float)(getUniqueFlapTickOffset() + this.tickCount + 1) * 7.448451F * 0.017453292F + 3.1415927F));
      if (anim > 0.0F && nextAnim <= 0.0F)
        level().playLocalSound(getX(), getY(), getZ(), SoundEvents.PHANTOM_FLAP, getSoundSource(), 0.95F + this.random.nextFloat() * 0.05F, 0.95F + this.random.nextFloat() * 0.05F, false); 
      float width = getBbWidth() * 1.48F;
      float c = Mth.cos((double)(getYRot() * 0.017453292F)) * width;
      float s = Mth.sin((double)(getYRot() * 0.017453292F)) * width;
      float h = (0.3F + anim * 0.45F) * getBbHeight() * 2.5F;
      level().addParticle(ParticleTypes.MYCELIUM, getX() + (double)c, getY() + (double)h, getZ() + (double)s, 0.0D, 0.0D, 0.0D);
      level().addParticle(ParticleTypes.MYCELIUM, getX() - (double)c, getY() + (double)h, getZ() - (double)s, 0.0D, 0.0D, 0.0D);
    } 
  }
  
  protected void checkFallDamage(double ya, boolean onGround, BlockState onState, BlockPos pos) {}
  
  public boolean onClimbable() {
    return false;
  }
  
  public void travel(Vec3 input) {
    travelFlying(input, 0.2F);
  }
  
  public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason, SpawnGroupData groupData) {
    this.anchorPoint = blockPosition().above(5);
    setPhantomSize(0);
    return super.finalizeSpawn(level, difficulty, spawnReason, groupData);
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    this.anchorPoint = input.<BlockPos>read("anchor_pos", BlockPos.CODEC).orElse(null);
    setPhantomSize(input.getIntOr("size", 0));
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    output.storeNullable("anchor_pos", BlockPos.CODEC, this.anchorPoint);
    output.putInt("size", getPhantomSize());
  }
  
  public boolean shouldRenderAtSqrDistance(double distance) {
    return true;
  }
  
  public SoundSource getSoundSource() {
    return SoundSource.HOSTILE;
  }
  
  protected SoundEvent getAmbientSound() {
    return SoundEvents.PHANTOM_AMBIENT;
  }
  
  protected SoundEvent getHurtSound(DamageSource source) {
    return SoundEvents.PHANTOM_HURT;
  }
  
  protected SoundEvent getDeathSound() {
    return SoundEvents.PHANTOM_DEATH;
  }
  
  public EntityDimensions getDefaultDimensions(Pose pose) {
    int size = getPhantomSize();
    EntityDimensions originalDimensions = super.getDefaultDimensions(pose);
    return originalDimensions.scale(1.0F + 0.15F * (float)size);
  }
  
  private boolean canAttack(ServerLevel level, LivingEntity target, TargetingConditions targetConditions) {
    return targetConditions.test(level, this, target);
  }
  
  private class PhantomMoveControl<T extends Mob> extends MoveControl<T> {
    private float speed = 0.1F;
    
    public PhantomMoveControl(T mob) {
      super(mob);
    }
    
    public void tick() {
      if (Phantom.this.horizontalCollision) {
        Phantom.this.setYRot(Phantom.this.getYRot() + 180.0F);
        this.speed = 0.1F;
      } 
      double tdx = Phantom.this.moveTargetPoint.x - Phantom.this.getX();
      double tdy = Phantom.this.moveTargetPoint.y - Phantom.this.getY();
      double tdz = Phantom.this.moveTargetPoint.z - Phantom.this.getZ();
      double sd = Math.sqrt(tdx * tdx + tdz * tdz);
      if (Math.abs(sd) > 9.999999747378752E-6D) {
        double yRelativeScale = 1.0D - Math.abs(tdy * 0.699999988079071D) / sd;
        tdx *= yRelativeScale;
        tdz *= yRelativeScale;
        sd = Math.sqrt(tdx * tdx + tdz * tdz);
        double sd2 = Math.sqrt(tdx * tdx + tdz * tdz + tdy * tdy);
        float prev = Phantom.this.getYRot();
        float angle = (float)Mth.atan2(tdz, tdx);
        float a = Mth.wrapDegrees(Phantom.this.getYRot() + 90.0F);
        float b = Mth.wrapDegrees(angle * 57.295776F);
        Phantom.this.setYRot(Mth.approachDegrees(a, b, 4.0F) - 90.0F);
        Phantom.this.yBodyRot = Phantom.this.getYRot();
        if (Mth.degreesDifferenceAbs(prev, Phantom.this.getYRot()) < 3.0F) {
          this.speed = Mth.approach(this.speed, 1.8F, 0.005F * 1.8F / this.speed);
        } else {
          this.speed = Mth.approach(this.speed, 0.2F, 0.025F);
        } 
        float xRotD = (float)-(Mth.atan2(-tdy, sd) * 57.2957763671875D);
        Phantom.this.setXRot(xRotD);
        float moveAngle = Phantom.this.getYRot() + 90.0F;
        double txd = (double)(this.speed * Mth.cos((double)(moveAngle * 0.017453292F))) * Math.abs(tdx / sd2);
        double tzd = (double)(this.speed * Mth.sin((double)(moveAngle * 0.017453292F))) * Math.abs(tdz / sd2);
        double tyd = (double)(this.speed * Mth.sin((double)(xRotD * 0.017453292F))) * Math.abs(tdy / sd2);
        Vec3 movement = Phantom.this.getDeltaMovement();
        Phantom.this.setDeltaMovement(movement.add(new Vec3(txd, tyd, tzd).subtract(movement).scale(0.2D)));
      } 
    }
  }
  
  private class PhantomBodyRotationControl extends BodyRotationControl {
    public PhantomBodyRotationControl(Mob mob) {
      super(mob);
    }
    
    public void clientTick() {
      Phantom.this.yHeadRot = Phantom.this.yBodyRot;
      Phantom.this.yBodyRot = Phantom.this.getYRot();
    }
  }
  
  private static class PhantomLookControl extends LookControl {
    public PhantomLookControl(Mob mob) {
      super(mob);
    }
    
    public void tick() {}
  }
  
  private abstract class PhantomMoveTargetGoal extends Goal {
    public PhantomMoveTargetGoal() {
      setFlags(EnumSet.of(Goal.Flag.MOVE));
    }
    
    protected boolean touchingTarget() {
      return (Phantom.this.moveTargetPoint.distanceToSqr(Phantom.this.getX(), Phantom.this.getY(), Phantom.this.getZ()) < 4.0D);
    }
  }
  
  private class PhantomCircleAroundAnchorGoal extends PhantomMoveTargetGoal {
    private float angle;
    
    private float distance;
    
    private float height;
    
    private float clockwise;
    
    public boolean canUse() {
      return (Phantom.this.getTarget() == null || Phantom.this.attackPhase == Phantom.AttackPhase.CIRCLE);
    }
    
    public void start() {
      this.distance = 5.0F + Phantom.this.random.nextFloat() * 10.0F;
      this.height = -4.0F + Phantom.this.random.nextFloat() * 9.0F;
      this.clockwise = Phantom.this.random.nextBoolean() ? 1.0F : -1.0F;
      selectNext();
    }
    
    public void tick() {
      if (Phantom.this.random.nextInt(adjustedTickDelay(350)) == 0)
        this.height = -4.0F + Phantom.this.random.nextFloat() * 9.0F; 
      if (Phantom.this.random.nextInt(adjustedTickDelay(250)) == 0) {
        this.distance++;
        if (this.distance > 15.0F) {
          this.distance = 5.0F;
          this.clockwise = -this.clockwise;
        } 
      } 
      if (Phantom.this.random.nextInt(adjustedTickDelay(450)) == 0) {
        this.angle = Phantom.this.random.nextFloat() * 2.0F * 3.1415927F;
        selectNext();
      } 
      if (touchingTarget())
        selectNext(); 
      if (Phantom.this.moveTargetPoint.y < Phantom.this.getY() && !Phantom.this.level().isEmptyBlock(Phantom.this.blockPosition().below(1))) {
        this.height = Math.max(1.0F, this.height);
        selectNext();
      } 
      if (Phantom.this.moveTargetPoint.y > Phantom.this.getY() && !Phantom.this.level().isEmptyBlock(Phantom.this.blockPosition().above(1))) {
        this.height = Math.min(-1.0F, this.height);
        selectNext();
      } 
    }
    
    private void selectNext() {
      if (Phantom.this.anchorPoint == null)
        Phantom.this.anchorPoint = Phantom.this.blockPosition(); 
      this.angle += this.clockwise * 15.0F * 0.017453292F;
      Phantom.this.moveTargetPoint = Vec3.atLowerCornerOf(Phantom.this.anchorPoint).add((double)(this.distance * Mth.cos((double)this.angle)), (double)(-4.0F + this.height), (double)(this.distance * Mth.sin((double)this.angle)));
    }
  }
  
  private class PhantomSweepAttackGoal extends PhantomMoveTargetGoal {
    private static final int CAT_SEARCH_TICK_DELAY = 20;
    
    private boolean isScaredOfCat;
    
    private int catSearchTick;
    
    public boolean canUse() {
      return (Phantom.this.getTarget() != null && Phantom.this.attackPhase == Phantom.AttackPhase.SWOOP);
    }
    
    public boolean canContinueToUse() {
      LivingEntity target = Phantom.this.getTarget();
      if (target == null)
        return false; 
      if (!target.isAlive())
        return false; 
      if (target instanceof Player) {
        Player player = (Player)target;
        if (target.isSpectator() || player.isCreative())
          return false; 
      } 
      if (!canUse())
        return false; 
      if (Phantom.this.tickCount > this.catSearchTick) {
        this.catSearchTick = Phantom.this.tickCount + 20;
        List<Cat> cats = (List)Phantom.this.level().getEntitiesOfClass((Class)Cat.class, Phantom.this.getBoundingBox().inflate(16.0D), EntitySelector.ENTITY_STILL_ALIVE);
        for (Cat cat : cats)
          cat.hiss(); 
        this.isScaredOfCat = !cats.isEmpty();
      } 
      return !this.isScaredOfCat;
    }
    
    public void stop() {
      Phantom.this.setTarget(null);
      Phantom.this.attackPhase = Phantom.AttackPhase.CIRCLE;
    }
    
    public void tick() {
      LivingEntity target = Phantom.this.getTarget();
      if (target == null)
        return; 
      Phantom.this.moveTargetPoint = new Vec3(target.getX(), target.getY(0.5D), target.getZ());
      if (Phantom.this.getBoundingBox().inflate(0.20000000298023224D).intersects(target.getBoundingBox())) {
        Phantom.this.doHurtTarget(getServerLevel(Phantom.this.level()), target);
        Phantom.this.attackPhase = Phantom.AttackPhase.CIRCLE;
        if (!Phantom.this.isSilent())
          Phantom.this.level().levelEvent(1039, Phantom.this.blockPosition(), 0); 
      } else if (Phantom.this.horizontalCollision || Phantom.this.hurtTime > 0) {
        Phantom.this.attackPhase = Phantom.AttackPhase.CIRCLE;
      } 
    }
  }
  
  private class PhantomAttackStrategyGoal extends Goal {
    private int nextSweepTick;
    
    public boolean canUse() {
      LivingEntity target = Phantom.this.getTarget();
      if (target != null)
        return Phantom.this.canAttack(getServerLevel(Phantom.this.level()), target, TargetingConditions.DEFAULT); 
      return false;
    }
    
    public void start() {
      this.nextSweepTick = adjustedTickDelay(10);
      Phantom.this.attackPhase = Phantom.AttackPhase.CIRCLE;
      setAnchorAboveTarget();
    }
    
    public void stop() {
      if (Phantom.this.anchorPoint != null)
        Phantom.this.anchorPoint = Phantom.this.level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, Phantom.this.anchorPoint).above(10 + Phantom.this.random.nextInt(20)); 
    }
    
    public void tick() {
      if (Phantom.this.attackPhase == Phantom.AttackPhase.CIRCLE) {
        this.nextSweepTick--;
        if (this.nextSweepTick <= 0) {
          Phantom.this.attackPhase = Phantom.AttackPhase.SWOOP;
          setAnchorAboveTarget();
          this.nextSweepTick = adjustedTickDelay((8 + Phantom.this.random.nextInt(4)) * 20);
          Phantom.this.playSound(SoundEvents.PHANTOM_SWOOP, 10.0F, 0.95F + Phantom.this.random.nextFloat() * 0.1F);
        } 
      } 
    }
    
    private void setAnchorAboveTarget() {
      if (Phantom.this.anchorPoint == null)
        return; 
      Phantom.this.anchorPoint = Phantom.this.getTarget().blockPosition().above(20 + Phantom.this.random.nextInt(20));
      if (Phantom.this.anchorPoint.getY() < Phantom.this.level().getSeaLevel())
        Phantom.this.anchorPoint = new BlockPos(Phantom.this.anchorPoint.getX(), Phantom.this.level().getSeaLevel() + 1, Phantom.this.anchorPoint.getZ()); 
    }
  }
  
  private class PhantomAttackPlayerTargetGoal extends Goal {
    private final TargetingConditions attackTargeting;
    
    private int nextScanTick = reducedTickDelay(20);
    
    private PhantomAttackPlayerTargetGoal() {
      this.nextScanTick = reducedTickDelay(20);
    }
    
    public boolean canUse() {
      if (this.nextScanTick > 0) {
        this.nextScanTick--;
        return false;
      } 
      this.nextScanTick = reducedTickDelay(60);
      ServerLevel level = getServerLevel(Phantom.this.level());
      List<Player> players = level.getNearbyPlayers(this.attackTargeting, Phantom.this, Phantom.this.getBoundingBox().inflate(16.0D, 64.0D, 16.0D));
      if (!players.isEmpty()) {
        players.sort(Comparator.comparing(Entity::getY).reversed());
        for (Player player : players) {
          if (Phantom.this.canAttack(level, player, TargetingConditions.DEFAULT)) {
            Phantom.this.setTarget(player);
            return true;
          } 
        } 
      } 
      return false;
    }
    
    public boolean canContinueToUse() {
      LivingEntity target = Phantom.this.getTarget();
      if (target != null)
        return Phantom.this.canAttack(getServerLevel(Phantom.this.level()), target, TargetingConditions.DEFAULT); 
      return false;
    }
  }
}
