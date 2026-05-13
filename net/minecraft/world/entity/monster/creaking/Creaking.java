package net.minecraft.world.entity.monster.creaking;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.ai.control.JumpControl;
import net.minecraft.world.entity.ai.control.LookControl;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.sensing.SensorType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CreakingHeartBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.CreakingHeartBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.CreakingHeartState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class Creaking extends Monster {
  private static final EntityDataAccessor<Boolean> CAN_MOVE = SynchedEntityData.defineId(Creaking.class, EntityDataSerializers.BOOLEAN);
  
  private static final EntityDataAccessor<Boolean> IS_ACTIVE = SynchedEntityData.defineId(Creaking.class, EntityDataSerializers.BOOLEAN);
  
  private static final EntityDataAccessor<Boolean> IS_TEARING_DOWN = SynchedEntityData.defineId(Creaking.class, EntityDataSerializers.BOOLEAN);
  
  private static final EntityDataAccessor<Optional<BlockPos>> HOME_POS = SynchedEntityData.defineId(Creaking.class, EntityDataSerializers.OPTIONAL_BLOCK_POS);
  
  private static final Brain.Provider<Creaking> BRAIN_PROVIDER = Brain.provider(
      (Collection)List.of(SensorType.NEAREST_LIVING_ENTITIES, SensorType.NEAREST_PLAYERS), CreakingAi::getActivities);
  
  private static final int ATTACK_ANIMATION_DURATION = 15;
  
  private static final int MAX_HEALTH = 1;
  
  private static final float ATTACK_DAMAGE = 3.0F;
  
  private static final float FOLLOW_RANGE = 32.0F;
  
  private static final float ACTIVATION_RANGE_SQ = 144.0F;
  
  public static final int ATTACK_INTERVAL = 40;
  
  private static final float MOVEMENT_SPEED_WHEN_FIGHTING = 0.4F;
  
  public static final float SPEED_MULTIPLIER_WHEN_IDLING = 0.3F;
  
  public static final int CREAKING_ORANGE = 16545810;
  
  public static final int CREAKING_GRAY = 6250335;
  
  public static final int INVULNERABILITY_ANIMATION_DURATION = 8;
  
  public static final int TWITCH_DEATH_DURATION = 45;
  
  private static final int MAX_PLAYER_STUCK_COUNTER = 4;
  
  private int attackAnimationRemainingTicks;
  
  public final AnimationState attackAnimationState = new AnimationState();
  
  public final AnimationState invulnerabilityAnimationState = new AnimationState();
  
  public final AnimationState deathAnimationState = new AnimationState();
  
  private int invulnerabilityAnimationRemainingTicks;
  
  private boolean eyesGlowing;
  
  private int nextFlickerTime;
  
  private int playerStuckCounter;
  
  public Creaking(EntityType<? extends Creaking> type, Level level) {
    super((EntityType)type, level);
    GroundPathNavigation navigation = (GroundPathNavigation)getNavigation();
    navigation.setCanFloat(true);
    this.xpReward = 0;
  }
  
  public void setTransient(BlockPos pos) {
    setHomePos(pos);
    setPathfindingMalus(PathType.DAMAGING, 8.0F);
    setPathfindingMalus(PathType.POWDER_SNOW, 8.0F);
    setPathfindingMalus(PathType.LAVA, 8.0F);
    setPathfindingMalus(PathType.FIRE, 0.0F);
    setPathfindingMalus(PathType.FIRE_IN_NEIGHBOR, 0.0F);
  }
  
  public boolean isHeartBound() {
    return (getHomePos() != null);
  }
  
  protected BodyRotationControl createBodyControl() {
    return new CreakingBodyRotationControl(this);
  }
  
  protected Brain<Creaking> makeBrain(Brain.Packed packedBrain) {
    return BRAIN_PROVIDER.makeBrain(this, packedBrain);
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    super.defineSynchedData(entityData);
    entityData.define(CAN_MOVE, Boolean.valueOf(true));
    entityData.define(IS_ACTIVE, Boolean.valueOf(false));
    entityData.define(IS_TEARING_DOWN, Boolean.valueOf(false));
    entityData.define(HOME_POS, Optional.empty());
  }
  
  public static AttributeSupplier.Builder createAttributes() {
    return Monster.createMonsterAttributes()
      .add(Attributes.MAX_HEALTH, 1.0D)
      .add(Attributes.MOVEMENT_SPEED, 0.4000000059604645D)
      .add(Attributes.ATTACK_DAMAGE, 3.0D)
      .add(Attributes.FOLLOW_RANGE, 32.0D)
      .add(Attributes.STEP_HEIGHT, 1.0625D);
  }
  
  public boolean canMove() {
    return this.entityData.get(CAN_MOVE);
  }
  
  public boolean doHurtTarget(ServerLevel level, Entity target) {
    if (!(target instanceof LivingEntity))
      return false; 
    this.attackAnimationRemainingTicks = 15;
    level().broadcastEntityEvent(this, (byte)4);
    return super.doHurtTarget(level, target);
  }
  
  public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
    BlockPos homePos = getHomePos();
    if (homePos == null || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY))
      return super.hurtServer(level, source, damage); 
    if (isInvulnerableTo(level, source) || this.invulnerabilityAnimationRemainingTicks > 0 || isDeadOrDying())
      return false; 
    Player responsiblePlayer = blameSourceForDamage(source);
    Entity directEntity = source.getDirectEntity();
    if (!(directEntity instanceof LivingEntity) && !(directEntity instanceof net.minecraft.world.entity.projectile.Projectile) && responsiblePlayer == null)
      return false; 
    this.invulnerabilityAnimationRemainingTicks = 8;
    level().broadcastEntityEvent(this, (byte)66);
    gameEvent(GameEvent.ENTITY_ACTION);
    BlockEntity blockEntity = level().getBlockEntity(homePos);
    if (blockEntity instanceof CreakingHeartBlockEntity) {
      CreakingHeartBlockEntity creakingHeartBlockEntity = (CreakingHeartBlockEntity)blockEntity;
      if (creakingHeartBlockEntity.isProtector(this)) {
        if (responsiblePlayer != null)
          creakingHeartBlockEntity.creakingHurt(); 
        playHurtSound(source);
      } 
    } 
    return true;
  }
  
  public Player blameSourceForDamage(DamageSource source) {
    resolveMobResponsibleForDamage(source);
    return resolvePlayerResponsibleForDamage(source);
  }
  
  public boolean isPushable() {
    return (super.isPushable() && canMove());
  }
  
  public void push(double xa, double ya, double za) {
    if (!canMove())
      return; 
    super.push(xa, ya, za);
  }
  
  public Brain<Creaking> getBrain() {
    return (Brain)super.getBrain();
  }
  
  protected void customServerAiStep(ServerLevel level) {
    ProfilerFiller profiler = Profiler.get();
    profiler.push("creakingBrain");
    getBrain().tick((ServerLevel)level(), this);
    profiler.pop();
    CreakingAi.updateActivity(this);
  }
  
  public void aiStep() {
    if (this.invulnerabilityAnimationRemainingTicks > 0)
      this.invulnerabilityAnimationRemainingTicks--; 
    if (this.attackAnimationRemainingTicks > 0)
      this.attackAnimationRemainingTicks--; 
    if (!level().isClientSide()) {
      boolean canMove = this.entityData.get(CAN_MOVE);
      boolean nowCanMove = checkCanMove();
      if (nowCanMove != canMove) {
        gameEvent(GameEvent.ENTITY_ACTION);
        if (nowCanMove) {
          makeSound(SoundEvents.CREAKING_UNFREEZE);
        } else {
          stopInPlace();
          makeSound(SoundEvents.CREAKING_FREEZE);
        } 
      } 
      this.entityData.set(CAN_MOVE, Boolean.valueOf(nowCanMove));
    } 
    super.aiStep();
  }
  
  public void tick() {
    assert false : "Decompilation failed at line #274 -> offsets [0]";
    assert false : "Decompilation failed at line #275 -> offsets [10]";
    assert false : "Decompilation failed at line #276 -> offsets [15]";
    assert false : "Decompilation failed at line #277 -> offsets [19]";
    assert false : "Decompilation failed at line #278 -> offsets [57]";
    assert false : "Decompilation failed at line #279 -> offsets [61]";
    assert false : "Decompilation failed at line #284 -> offsets [66]";
    assert false : "Decompilation failed at line #285 -> offsets [70]";
    assert false : "Decompilation failed at line #286 -> offsets [80]";
    assert false : "Decompilation failed at line #287 -> offsets [84]";
    assert false : "Decompilation failed at line #289 -> offsets [88]";
  }
  
  protected void tickDeath() {
    if (isHeartBound() && isTearingDown()) {
      this.deathTime++;
      if (!level().isClientSide() && this.deathTime > 45 && !isRemoved())
        tearDown(); 
    } else {
      super.tickDeath();
    } 
  }
  
  protected void updateWalkAnimation(float distance) {
    float targetSpeed = Math.min(distance * 25.0F, 3.0F);
    this.walkAnimation.update(targetSpeed, 0.4F, 1.0F);
  }
  
  private void setupAnimationStates() {
    this.attackAnimationState.animateWhen((this.attackAnimationRemainingTicks > 0), this.tickCount);
    this.invulnerabilityAnimationState.animateWhen((this.invulnerabilityAnimationRemainingTicks > 0), this.tickCount);
    this.deathAnimationState.animateWhen(isTearingDown(), this.tickCount);
  }
  
  public void tearDown() {
    Level level = level();
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      AABB box = getBoundingBox();
      Vec3 center = box.getCenter();
      double xSpread = box.getXsize() * 0.3D;
      double ySpread = box.getYsize() * 0.3D;
      double zSpread = box.getZsize() * 0.3D;
      serverLevel.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK_CRUMBLE, Blocks.PALE_OAK_WOOD.defaultBlockState()), center.x, center.y, center.z, 100, xSpread, ySpread, zSpread, 0.0D);
      serverLevel.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK_CRUMBLE, Blocks.CREAKING_HEART.defaultBlockState().setValue(CreakingHeartBlock.STATE, CreakingHeartState.AWAKE)), center.x, center.y, center.z, 10, xSpread, ySpread, zSpread, 0.0D);
    } 
    makeSound(getDeathSound());
    remove(Entity.RemovalReason.DISCARDED);
  }
  
  public void creakingDeathEffects(DamageSource source) {
    blameSourceForDamage(source);
    die(source);
    makeSound(SoundEvents.CREAKING_TWITCH);
  }
  
  public void handleEntityEvent(byte id) {
    if (id == 66) {
      this.invulnerabilityAnimationRemainingTicks = 8;
      playHurtSound(damageSources().generic());
    } else if (id == 4) {
      this.attackAnimationRemainingTicks = 15;
      playAttackSound();
    } else {
      super.handleEntityEvent(id);
    } 
  }
  
  public boolean fireImmune() {
    return (isHeartBound() || super.fireImmune());
  }
  
  public boolean canUsePortal(boolean ignorePassenger) {
    return (!isHeartBound() && super.canUsePortal(ignorePassenger));
  }
  
  protected PathNavigation createNavigation(Level level) {
    return new CreakingPathNavigation(this, level);
  }
  
  public boolean playerIsStuckInYou() {
    List<Player> players = this.brain.<List<Player>>getMemory(MemoryModuleType.NEAREST_PLAYERS).orElse(List.of());
    if (players.isEmpty()) {
      this.playerStuckCounter = 0;
      return false;
    } 
    AABB ownBox = getBoundingBox();
    for (Player player : players) {
      if (ownBox.contains(player.getEyePosition())) {
        this.playerStuckCounter++;
        return (this.playerStuckCounter > 4);
      } 
    } 
    this.playerStuckCounter = 0;
    return false;
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    input.<BlockPos>read("home_pos", BlockPos.CODEC).ifPresent(this::setTransient);
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    output.storeNullable("home_pos", BlockPos.CODEC, getHomePos());
  }
  
  public void setHomePos(BlockPos pos) {
    this.entityData.set(HOME_POS, Optional.of(pos));
  }
  
  public BlockPos getHomePos() {
    return this.entityData.<Optional<BlockPos>>get(HOME_POS).orElse(null);
  }
  
  public void setTearingDown() {
    this.entityData.set(IS_TEARING_DOWN, Boolean.valueOf(true));
  }
  
  public boolean isTearingDown() {
    return this.entityData.get(IS_TEARING_DOWN);
  }
  
  public boolean hasGlowingEyes() {
    return this.eyesGlowing;
  }
  
  public void checkEyeBlink() {
    if (this.deathTime > this.nextFlickerTime) {
      this.nextFlickerTime = this.deathTime + getRandom().nextIntBetweenInclusive(this.eyesGlowing ? 2 : (this.deathTime / 4), this.eyesGlowing ? 8 : (this.deathTime / 2));
      this.eyesGlowing = !this.eyesGlowing;
    } 
  }
  
  public void playAttackSound() {
    makeSound(SoundEvents.CREAKING_ATTACK);
  }
  
  protected SoundEvent getAmbientSound() {
    if (isActive())
      return null; 
    return SoundEvents.CREAKING_AMBIENT;
  }
  
  protected SoundEvent getHurtSound(DamageSource source) {
    return isHeartBound() ? SoundEvents.CREAKING_SWAY : super.getHurtSound(source);
  }
  
  protected SoundEvent getDeathSound() {
    return SoundEvents.CREAKING_DEATH;
  }
  
  protected void playStepSound(BlockPos pos, BlockState blockState) {
    playSound(SoundEvents.CREAKING_STEP, 0.15F, 1.0F);
  }
  
  public LivingEntity getTarget() {
    return getTargetFromBrain();
  }
  
  public void knockback(double power, double xd, double zd, DamageSource source, float damage) {
    if (!canMove())
      return; 
    super.knockback(power, xd, zd, source, damage);
  }
  
  public boolean checkCanMove() {
    List<Player> players = this.brain.<List<Player>>getMemory(MemoryModuleType.NEAREST_PLAYERS).orElse(List.of());
    boolean active = isActive();
    if (players.isEmpty()) {
      if (active)
        deactivate(); 
      return true;
    } 
    boolean hasPotentialTarget = false;
    for (Player player : players) {
      if (!canAttack(player) || isAlliedTo(player))
        continue; 
      hasPotentialTarget = true;
      if (active && !LivingEntity.PLAYER_NOT_WEARING_DISGUISE_ITEM.test(player))
        continue; 
      if (isLookingAtMe(player, 0.5D, false, true, getEyeY(), getY() + 0.5D * (double)getScale(), (getEyeY() + getY()) / 2.0D)) {
        if (active)
          return false; 
        if (player.distanceToSqr(this) < 144.0D) {
          activate(player);
          return false;
        } 
      } 
    } 
    if (!hasPotentialTarget && active)
      deactivate(); 
    return true;
  }
  
  public void activate(Player player) {
    getBrain().setMemory(MemoryModuleType.ATTACK_TARGET, player);
    gameEvent(GameEvent.ENTITY_ACTION);
    makeSound(SoundEvents.CREAKING_ACTIVATE);
    setIsActive(true);
  }
  
  public void deactivate() {
    getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
    gameEvent(GameEvent.ENTITY_ACTION);
    makeSound(SoundEvents.CREAKING_DEACTIVATE);
    setIsActive(false);
  }
  
  public void setIsActive(boolean active) {
    this.entityData.set(IS_ACTIVE, Boolean.valueOf(active));
  }
  
  public boolean isActive() {
    return this.entityData.get(IS_ACTIVE);
  }
  
  public float getWalkTargetValue(BlockPos pos, LevelReader level) {
    return 0.0F;
  }
  
  private class CreakingLookControl extends LookControl {
    public CreakingLookControl(Creaking creaking) {
      super(creaking);
    }
    
    public void tick() {
      if (Creaking.this.canMove())
        super.tick(); 
    }
  }
  
  private static class CreakingMoveControl<T extends Creaking> extends MoveControl<T> {
    public CreakingMoveControl(T creaking) {
      super(creaking);
    }
    
    public void tick() {
      if (((Creaking)this.mob).canMove())
        super.tick(); 
    }
  }
  
  private class CreakingJumpControl extends JumpControl {
    public CreakingJumpControl(Creaking creaking) {
      super(creaking);
    }
    
    public void tick() {
      if (Creaking.this.canMove()) {
        super.tick();
      } else {
        Creaking.this.setJumping(false);
      } 
    }
  }
  
  private class CreakingBodyRotationControl extends BodyRotationControl {
    public CreakingBodyRotationControl(Creaking creaking) {
      super(creaking);
    }
    
    public void clientTick() {
      if (Creaking.this.canMove())
        super.clientTick(); 
    }
  }
  
  private class HomeNodeEvaluator extends WalkNodeEvaluator {
    private static final int MAX_DISTANCE_TO_HOME_SQ = 1024;
    
    public PathType getPathType(PathfindingContext context, int x, int y, int z) {
      BlockPos homePos = Creaking.this.getHomePos();
      if (homePos == null)
        return super.getPathType(context, x, y, z); 
      double homeDistance = homePos.distSqr(new Vec3i(x, y, z));
      if (homeDistance > 1024.0D && homeDistance >= homePos.distSqr(context.mobPosition()))
        return PathType.BLOCKED; 
      return super.getPathType(context, x, y, z);
    }
  }
  
  private class CreakingPathNavigation extends GroundPathNavigation {
    public CreakingPathNavigation(Creaking mob, Level level) {
      super(mob, level);
    }
    
    public void tick() {
      if (Creaking.this.canMove())
        super.tick(); 
    }
    
    protected PathFinder createPathFinder(int maxVisitedNodes) {
      this.nodeEvaluator = new Creaking.HomeNodeEvaluator();
      this.nodeEvaluator.setCanPassDoors(true);
      return new PathFinder(this.nodeEvaluator, maxVisitedNodes);
    }
  }
}
