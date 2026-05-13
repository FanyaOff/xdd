package net.minecraft.world.entity.monster.warden;

import com.google.common.annotations.VisibleForTesting;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.GameEventTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Unit;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffectUtil;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.behavior.warden.SonicBoom;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.sensing.SensorType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.DynamicGameEventListener;
import net.minecraft.world.level.gameevent.EntityPositionSource;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.PositionSource;
import net.minecraft.world.level.gameevent.vibrations.VibrationSystem;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.NodeEvaluator;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Contract;

public class Warden extends Monster implements VibrationSystem {
  private static final int VIBRATION_COOLDOWN_TICKS = 40;
  
  private static final int TIME_TO_USE_MELEE_UNTIL_SONIC_BOOM = 200;
  
  private static final int MAX_HEALTH = 500;
  
  private static final float MOVEMENT_SPEED_WHEN_FIGHTING = 0.3F;
  
  private static final float KNOCKBACK_RESISTANCE = 1.0F;
  
  private static final float ATTACK_KNOCKBACK = 1.5F;
  
  private static final int ATTACK_DAMAGE = 30;
  
  private static final int FOLLOW_RANGE = 24;
  
  private static final EntityDataAccessor<Integer> CLIENT_ANGER_LEVEL = SynchedEntityData.defineId(Warden.class, EntityDataSerializers.INT);
  
  private static final int DARKNESS_DISPLAY_LIMIT = 200;
  
  private static final int DARKNESS_DURATION = 260;
  
  private static final int DARKNESS_RADIUS = 20;
  
  private static final int DARKNESS_INTERVAL = 120;
  
  private static final int ANGERMANAGEMENT_TICK_DELAY = 20;
  
  private static final int DEFAULT_ANGER = 35;
  
  private static final int PROJECTILE_ANGER = 10;
  
  private static final int ON_HURT_ANGER_BOOST = 20;
  
  private static final int RECENT_PROJECTILE_TICK_THRESHOLD = 100;
  
  private static final int TOUCH_COOLDOWN_TICKS = 20;
  
  private static final int DIGGING_PARTICLES_AMOUNT = 30;
  
  private static final float DIGGING_PARTICLES_DURATION = 4.5F;
  
  private static final float DIGGING_PARTICLES_OFFSET = 0.7F;
  
  private static final int PROJECTILE_ANGER_DISTANCE = 30;
  
  private static final Brain.Provider<Warden> BRAIN_PROVIDER = Brain.provider(
      List.of(MemoryModuleType.NEAREST_VISIBLE_NEMESIS, MemoryModuleType.RECENT_PROJECTILE, MemoryModuleType.TOUCH_COOLDOWN, MemoryModuleType.VIBRATION_COOLDOWN), 




      
      (Collection)List.of(SensorType.NEAREST_PLAYERS, SensorType.WARDEN_ENTITY_SENSOR), WardenAi::getActivities);
  
  private int tendrilAnimation;
  
  private int tendrilAnimationO;
  
  private int heartAnimation;
  
  private int heartAnimationO;
  
  public final AnimationState roarAnimationState = new AnimationState();
  
  public final AnimationState sniffAnimationState = new AnimationState();
  
  public final AnimationState emergeAnimationState = new AnimationState();
  
  public final AnimationState diggingAnimationState = new AnimationState();
  
  public final AnimationState attackAnimationState = new AnimationState();
  
  public final AnimationState sonicBoomAnimationState = new AnimationState();
  
  private final DynamicGameEventListener<VibrationSystem.Listener> dynamicGameEventListener;
  
  private final VibrationSystem.User vibrationUser;
  
  private VibrationSystem.Data vibrationData;
  
  private AngerManagement angerManagement = new AngerManagement(this::canTargetEntity, Collections.emptyList());
  
  public Warden(EntityType<? extends Monster> type, Level level) {
    super(type, level);
    this.vibrationUser = new VibrationUser();
    this.vibrationData = new VibrationSystem.Data();
    this.dynamicGameEventListener = new DynamicGameEventListener<>(new VibrationSystem.Listener(this));
    this.xpReward = 5;
    getNavigation().setCanFloat(true);
    setPathfindingMalus(PathType.UNPASSABLE_RAIL, 0.0F);
    setPathfindingMalus(PathType.DAMAGING, 8.0F);
    setPathfindingMalus(PathType.POWDER_SNOW, 8.0F);
    setPathfindingMalus(PathType.LAVA, 8.0F);
    setPathfindingMalus(PathType.FIRE, 0.0F);
    setPathfindingMalus(PathType.FIRE_IN_NEIGHBOR, 0.0F);
  }
  
  public Packet<ClientGamePacketListener> getAddEntityPacket(ServerEntity serverEntity) {
    return new ClientboundAddEntityPacket(this, serverEntity, hasPose(Pose.EMERGING) ? 1 : 0);
  }
  
  public void recreateFromPacket(ClientboundAddEntityPacket packet) {
    super.recreateFromPacket(packet);
    if (packet.getData() == 1)
      setPose(Pose.EMERGING); 
  }
  
  public boolean checkSpawnObstruction(LevelReader level) {
    return (super.checkSpawnObstruction(level) && level.noCollision(this, getType().getDimensions().makeBoundingBox(position())));
  }
  
  public float getWalkTargetValue(BlockPos pos, LevelReader level) {
    return 0.0F;
  }
  
  public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
    if (isDiggingOrEmerging() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY))
      return true; 
    return super.isInvulnerableTo(level, source);
  }
  
  private boolean isDiggingOrEmerging() {
    return (hasPose(Pose.DIGGING) || hasPose(Pose.EMERGING));
  }
  
  protected boolean canRide(Entity vehicle) {
    return false;
  }
  
  public float getSecondsToDisableBlocking() {
    return 5.0F;
  }
  
  protected float nextStep() {
    return this.moveDist + 0.55F;
  }
  
  public static AttributeSupplier.Builder createAttributes() {
    return Monster.createMonsterAttributes()
      .add(Attributes.MAX_HEALTH, 500.0D)
      .add(Attributes.MOVEMENT_SPEED, 0.30000001192092896D)
      .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
      .add(Attributes.ATTACK_KNOCKBACK, 1.5D)
      .add(Attributes.ATTACK_DAMAGE, 30.0D)
      .add(Attributes.FOLLOW_RANGE, 24.0D);
  }
  
  public boolean dampensVibrations() {
    return true;
  }
  
  protected float getSoundVolume() {
    return 4.0F;
  }
  
  protected SoundEvent getAmbientSound() {
    if (hasPose(Pose.ROARING) || isDiggingOrEmerging())
      return null; 
    return getAngerLevel().getAmbientSound();
  }
  
  protected SoundEvent getHurtSound(DamageSource source) {
    return SoundEvents.WARDEN_HURT;
  }
  
  protected SoundEvent getDeathSound() {
    return SoundEvents.WARDEN_DEATH;
  }
  
  protected void playStepSound(BlockPos pos, BlockState blockState) {
    playSound(SoundEvents.WARDEN_STEP, 10.0F, 1.0F);
  }
  
  public boolean doHurtTarget(ServerLevel level, Entity target) {
    level.broadcastEntityEvent(this, (byte)4);
    playSound(SoundEvents.WARDEN_ATTACK_IMPACT, 10.0F, getVoicePitch());
    SonicBoom.setCooldown(this, 40);
    return super.doHurtTarget(level, target);
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    super.defineSynchedData(entityData);
    entityData.define(CLIENT_ANGER_LEVEL, Integer.valueOf(0));
  }
  
  public int getClientAngerLevel() {
    return this.entityData.get(CLIENT_ANGER_LEVEL);
  }
  
  private void syncClientAngerLevel() {
    this.entityData.set(CLIENT_ANGER_LEVEL, Integer.valueOf(getActiveAnger()));
  }
  
  public void tick() {
    Level level = level();
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      VibrationSystem.Ticker.tick(serverLevel, this.vibrationData, this.vibrationUser);
      if (isPersistenceRequired() || requiresCustomPersistence())
        WardenAi.setDigCooldown(this); 
    } 
    super.tick();
    if (level().isClientSide()) {
      if (this.tickCount % getHeartBeatDelay() == 0) {
        this.heartAnimation = 10;
        if (!isSilent())
          level().playLocalSound(getX(), getY(), getZ(), SoundEvents.WARDEN_HEARTBEAT, getSoundSource(), 5.0F, getVoicePitch(), false); 
      } 
      this.tendrilAnimationO = this.tendrilAnimation;
      if (this.tendrilAnimation > 0)
        this.tendrilAnimation--; 
      this.heartAnimationO = this.heartAnimation;
      if (this.heartAnimation > 0)
        this.heartAnimation--; 
      switch (getPose()) {
        case EMERGING:
          clientDiggingParticles(this.emergeAnimationState);
          break;
        case DIGGING:
          clientDiggingParticles(this.diggingAnimationState);
          break;
      } 
    } 
  }
  
  protected void customServerAiStep(ServerLevel level) {
    ProfilerFiller profiler = Profiler.get();
    profiler.push("wardenBrain");
    getBrain().tick(level, this);
    profiler.pop();
    super.customServerAiStep(level);
    if ((this.tickCount + getId()) % 120 == 0)
      applyDarknessAround(level, position(), this, 20); 
    if (this.tickCount % 20 == 0) {
      this.angerManagement.tick(level, this::canTargetEntity);
      syncClientAngerLevel();
    } 
    WardenAi.updateActivity(getBrain());
  }
  
  public void handleEntityEvent(byte id) {
    if (id == 4) {
      this.roarAnimationState.stop();
      this.attackAnimationState.start(this.tickCount);
    } else if (id == 61) {
      this.tendrilAnimation = 10;
    } else if (id == 62) {
      this.sonicBoomAnimationState.start(this.tickCount);
    } else {
      super.handleEntityEvent(id);
    } 
  }
  
  private int getHeartBeatDelay() {
    float anger = (float)getClientAngerLevel() / (float)AngerLevel.ANGRY.getMinimumAnger();
    return 40 - Mth.floor(Mth.clamp(anger, 0.0F, 1.0F) * 30.0F);
  }
  
  public float getTendrilAnimation(float a) {
    return Mth.lerp(a, (float)this.tendrilAnimationO, (float)this.tendrilAnimation) / 10.0F;
  }
  
  public float getHeartAnimation(float a) {
    return Mth.lerp(a, (float)this.heartAnimationO, (float)this.heartAnimation) / 10.0F;
  }
  
  private void clientDiggingParticles(AnimationState state) {
    if ((float)state.getTimeInMillis((float)this.tickCount) < 4500.0F) {
      RandomSource random = getRandom();
      BlockState stateBelow = getBlockStateOn();
      if (stateBelow.getRenderShape() != RenderShape.INVISIBLE)
        for (int i = 0; i < 30; i++) {
          double xx = getX() + (double)Mth.randomBetween(random, -0.7F, 0.7F);
          double yy = getY();
          double zz = getZ() + (double)Mth.randomBetween(random, -0.7F, 0.7F);
          level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK, stateBelow), xx, yy, zz, 0.0D, 0.0D, 0.0D);
        }  
    } 
  }
  
  public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
    if (DATA_POSE.equals(accessor))
      switch (getPose()) {
        case ROARING:
          this.roarAnimationState.start(this.tickCount);
          break;
        case SNIFFING:
          this.sniffAnimationState.start(this.tickCount);
          break;
        case EMERGING:
          this.emergeAnimationState.start(this.tickCount);
          break;
        case DIGGING:
          this.diggingAnimationState.start(this.tickCount);
          break;
      }  
    super.onSyncedDataUpdated(accessor);
  }
  
  public boolean ignoreExplosion(Explosion explosion) {
    return isDiggingOrEmerging();
  }
  
  protected Brain<Warden> makeBrain(Brain.Packed packedBrain) {
    return BRAIN_PROVIDER.makeBrain(this, packedBrain);
  }
  
  public Brain<Warden> getBrain() {
    return (Brain)super.getBrain();
  }
  
  public void updateDynamicGameEventListener(BiConsumer<DynamicGameEventListener<?>, ServerLevel> action) {
    Level level = level();
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      action.accept(this.dynamicGameEventListener, serverLevel);
    } 
  }
  
  public boolean canAttack(LivingEntity target) {
    return canTargetEntity(target);
  }
  
  @Contract("null->false")
  public boolean canTargetEntity(Entity entity) {
    assert false : "Decompilation failed at line #433 -> offsets [7, 99]";
    assert false : "Decompilation failed at line #434 -> offsets [13]";
    assert false : "Decompilation failed at line #435 -> offsets [27]";
    assert false : "Decompilation failed at line #436 -> offsets [37]";
    assert false : "Decompilation failed at line #437 -> offsets [47]";
    assert false : "Decompilation failed at line #438 -> offsets [57]";
    assert false : "Decompilation failed at line #439 -> offsets [64]";
    assert false : "Decompilation failed at line #440 -> offsets [71]";
    assert false : "Decompilation failed at line #441 -> offsets [0, 78]";
  }
  
  public static void applyDarknessAround(ServerLevel level, Vec3 position, Entity source, int darknessRadius) {
    MobEffectInstance darkness = new MobEffectInstance(MobEffects.DARKNESS, 260, 0, false, false);
    MobEffectUtil.addEffectToPlayersAround(level, source, position, (double)darknessRadius, darkness, 200);
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    output.store("anger", AngerManagement.codec(this::canTargetEntity), this.angerManagement);
    output.store("listener", VibrationSystem.Data.CODEC, this.vibrationData);
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    this
      .angerManagement = input.<AngerManagement>read("anger", AngerManagement.codec(this::canTargetEntity)).orElseGet(() -> new AngerManagement(this::canTargetEntity, Collections.emptyList()));
    syncClientAngerLevel();
    this.vibrationData = input.<VibrationSystem.Data>read("listener", VibrationSystem.Data.CODEC).orElseGet(net.minecraft.world.level.gameevent.vibrations.VibrationSystem.Data::new);
  }
  
  private void playListeningSound() {
    if (!hasPose(Pose.ROARING))
      playSound(getAngerLevel().getListeningSound(), 10.0F, getVoicePitch()); 
  }
  
  public AngerLevel getAngerLevel() {
    return AngerLevel.byAnger(getActiveAnger());
  }
  
  private int getActiveAnger() {
    return this.angerManagement.getActiveAnger(getTarget());
  }
  
  public void clearAnger(Entity entity) {
    this.angerManagement.clearAnger(entity);
  }
  
  public void increaseAngerAt(Entity entity) {
    increaseAngerAt(entity, 35, true);
  }
  
  @VisibleForTesting
  public void increaseAngerAt(Entity entity, int amount, boolean playSound) {
    if (!isNoAi() && canTargetEntity(entity)) {
      WardenAi.setDigCooldown(this);
      boolean maybeSwitchTarget = !(getTarget() instanceof net.minecraft.world.entity.player.Player);
      int newAnger = this.angerManagement.increaseAnger(entity, amount);
      if (entity instanceof net.minecraft.world.entity.player.Player && maybeSwitchTarget && AngerLevel.byAnger(newAnger).isAngry())
        getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET); 
      if (playSound)
        playListeningSound(); 
    } 
  }
  
  public Optional<LivingEntity> getEntityAngryAt() {
    if (getAngerLevel().isAngry())
      return this.angerManagement.getActiveEntity(); 
    return Optional.empty();
  }
  
  public LivingEntity getTarget() {
    return getTargetFromBrain();
  }
  
  public boolean removeWhenFarAway(double distSqr) {
    return false;
  }
  
  public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason, SpawnGroupData groupData) {
    getBrain().setMemoryWithExpiry(MemoryModuleType.DIG_COOLDOWN, Unit.INSTANCE, 1200L);
    if (spawnReason == EntitySpawnReason.TRIGGERED) {
      setPose(Pose.EMERGING);
      getBrain().setMemoryWithExpiry(MemoryModuleType.IS_EMERGING, Unit.INSTANCE, (long)WardenAi.EMERGE_DURATION);
      playSound(SoundEvents.WARDEN_AGITATED, 5.0F, 1.0F);
    } 
    return super.finalizeSpawn(level, difficulty, spawnReason, groupData);
  }
  
  public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
    boolean wasHurt = super.hurtServer(level, source, damage);
    if (!isNoAi() && !isDiggingOrEmerging()) {
      Entity attacker = source.getEntity();
      increaseAngerAt(attacker, AngerLevel.ANGRY.getMinimumAnger() + 20, false);
      if (this.brain.<LivingEntity>getMemory(MemoryModuleType.ATTACK_TARGET).isEmpty() && attacker instanceof LivingEntity) {
        LivingEntity livingAttacker = (LivingEntity)attacker;
        if (source.isDirect() || closerThan(livingAttacker, 5.0D))
          setAttackTarget(livingAttacker); 
      } 
    } 
    return wasHurt;
  }
  
  public void setAttackTarget(LivingEntity target) {
    getBrain().eraseMemory(MemoryModuleType.ROAR_TARGET);
    getBrain().setMemory(MemoryModuleType.ATTACK_TARGET, target);
    getBrain().eraseMemory(MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE);
    SonicBoom.setCooldown(this, 200);
  }
  
  public EntityDimensions getDefaultDimensions(Pose pose) {
    EntityDimensions dimensions = super.getDefaultDimensions(pose);
    if (isDiggingOrEmerging())
      return EntityDimensions.fixed(dimensions.width(), 1.0F); 
    return dimensions;
  }
  
  public boolean isPushable() {
    return (!isDiggingOrEmerging() && super.isPushable());
  }
  
  protected void doPush(Entity entity) {
    if (!isNoAi() && !getBrain().hasMemoryValue(MemoryModuleType.TOUCH_COOLDOWN)) {
      getBrain().setMemoryWithExpiry(MemoryModuleType.TOUCH_COOLDOWN, Unit.INSTANCE, 20L);
      increaseAngerAt(entity);
      WardenAi.setDisturbanceLocation(this, entity.blockPosition());
    } 
    super.doPush(entity);
  }
  
  @VisibleForTesting
  public AngerManagement getAngerManagement() {
    return this.angerManagement;
  }
  
  protected PathNavigation createNavigation(Level level) {
    return new GroundPathNavigation(this, this, level) {
        protected PathFinder createPathFinder(int maxVisitedNodes) {
          this.nodeEvaluator = new WalkNodeEvaluator();
          return new PathFinder(this, this.nodeEvaluator, maxVisitedNodes) {
              protected float distance(Node from, Node to) {
                return from.distanceToXZ(to);
              }
            };
        }
      };
  }
  
  public VibrationSystem.Data getVibrationData() {
    return this.vibrationData;
  }
  
  public VibrationSystem.User getVibrationUser() {
    return this.vibrationUser;
  }
  
  private class VibrationUser implements VibrationSystem.User {
    private static final int GAME_EVENT_LISTENER_RANGE = 16;
    
    private final PositionSource positionSource = new EntityPositionSource(Warden.this, Warden.this.getEyeHeight());
    
    public int getListenerRadius() {
      return 16;
    }
    
    public PositionSource getPositionSource() {
      return this.positionSource;
    }
    
    public TagKey<GameEvent> getListenableEvents() {
      return GameEventTags.WARDEN_CAN_LISTEN;
    }
    
    public boolean canTriggerAvoidVibration() {
      return true;
    }
    
    public boolean canReceiveVibration(ServerLevel level, BlockPos pos, Holder<GameEvent> event, GameEvent.Context context) {
      if (Warden.this.isNoAi() || 
        Warden.this.isDeadOrDying() || 
        Warden.this.getBrain().hasMemoryValue(MemoryModuleType.VIBRATION_COOLDOWN) || 
        Warden.this.isDiggingOrEmerging() || 
        !level.getWorldBorder().isWithinBounds(pos))
        return false; 
      Entity entity = context.sourceEntity();
      if (entity instanceof LivingEntity) {
        LivingEntity livingEntity = (LivingEntity)entity;
        return Warden.this.canTargetEntity(livingEntity);
      } 
    }
    
    public void onReceiveVibration(ServerLevel level, BlockPos pos, Holder<GameEvent> event, Entity sourceEntity, Entity projectileOwner, float receivingDistance) {
      if (Warden.this.isDeadOrDying())
        return; 
      Warden.this.brain.setMemoryWithExpiry(MemoryModuleType.VIBRATION_COOLDOWN, Unit.INSTANCE, 40L);
      level.broadcastEntityEvent(Warden.this, (byte)61);
      Warden.this.playSound(SoundEvents.WARDEN_TENDRIL_CLICKS, 5.0F, Warden.this.getVoicePitch());
      BlockPos suspiciousPos = pos;
      if (projectileOwner != null) {
        if (Warden.this.closerThan(projectileOwner, 30.0D))
          if (Warden.this.getBrain().hasMemoryValue(MemoryModuleType.RECENT_PROJECTILE)) {
            if (Warden.this.canTargetEntity(projectileOwner))
              suspiciousPos = projectileOwner.blockPosition(); 
            Warden.this.increaseAngerAt(projectileOwner);
          } else {
            Warden.this.increaseAngerAt(projectileOwner, 10, true);
          }  
        Warden.this.getBrain().setMemoryWithExpiry(MemoryModuleType.RECENT_PROJECTILE, Unit.INSTANCE, 100L);
      } else {
        Warden.this.increaseAngerAt(sourceEntity);
      } 
      if (!Warden.this.getAngerLevel().isAngry()) {
        Optional<LivingEntity> activeEntity = Warden.this.angerManagement.getActiveEntity();
        if (projectileOwner != null || activeEntity.isEmpty() || activeEntity.get() == sourceEntity)
          WardenAi.setDisturbanceLocation(Warden.this, suspiciousPos); 
      } 
    }
  }
}
