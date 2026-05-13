package net.minecraft.world.entity.animal.golem;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Shearable;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.behavior.BehaviorUtils;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.sensing.SensorType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.CopperGolemStatueBlock;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ContainerOpenersCounter;
import net.minecraft.world.level.block.entity.CopperGolemStatueBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public class CopperGolem extends AbstractGolem implements ContainerUser, Shearable {
  private static final long IGNORE_WEATHERING_TICK = -2L;
  
  private static final long UNSET_WEATHERING_TICK = -1L;
  
  private static final int WEATHERING_TICK_FROM = 504000;
  
  private static final int WEATHERING_TICK_TO = 552000;
  
  private static final int SPIN_ANIMATION_MIN_COOLDOWN = 200;
  
  private static final int SPIN_ANIMATION_MAX_COOLDOWN = 240;
  
  private static final float SPIN_SOUND_TIME_INTERVAL_OFFSET = 10.0F;
  
  private static final float TURN_TO_STATUE_CHANCE = 0.0058F;
  
  private static final int SPAWN_COOLDOWN_MIN = 60;
  
  private static final int SPAWN_COOLDOWN_MAX = 100;
  
  private static final Brain.Provider<CopperGolem> BRAIN_PROVIDER = Brain.provider(
      (Collection)List.of(SensorType.NEAREST_LIVING_ENTITIES, SensorType.HURT_BY), paramCopperGolem -> 


      
      CopperGolemAi.getActivities());
  
  private static final EntityDataAccessor<WeatheringCopper.WeatherState> DATA_WEATHER_STATE = SynchedEntityData.defineId(CopperGolem.class, EntityDataSerializers.WEATHERING_COPPER_STATE);
  
  private static final EntityDataAccessor<CopperGolemState> COPPER_GOLEM_STATE = SynchedEntityData.defineId(CopperGolem.class, EntityDataSerializers.COPPER_GOLEM_STATE);
  
  private BlockPos openedChestPos;
  
  private UUID lastLightningBoltUUID;
  
  private long nextWeatheringTick = -1L;
  
  private int idleAnimationStartTick = 0;
  
  private final AnimationState idleAnimationState = new AnimationState();
  
  private final AnimationState interactionGetItemAnimationState = new AnimationState();
  
  private final AnimationState interactionGetNoItemAnimationState = new AnimationState();
  
  private final AnimationState interactionDropItemAnimationState = new AnimationState();
  
  private final AnimationState interactionDropNoItemAnimationState = new AnimationState();
  
  public static final EquipmentSlot EQUIPMENT_SLOT_ANTENNA = EquipmentSlot.SADDLE;
  
  public CopperGolem(EntityType<? extends AbstractGolem> type, Level level) {
    super(type, level);
    getNavigation().setRequiredPathLength(48.0F);
    getNavigation().setCanOpenDoors(true);
    setPersistenceRequired();
    setState(CopperGolemState.IDLE);
    setPathfindingMalus(PathType.FIRE_IN_NEIGHBOR, 16.0F);
    setPathfindingMalus(PathType.DAMAGING_IN_NEIGHBOR, 16.0F);
    setPathfindingMalus(PathType.FIRE, -1.0F);
    getBrain().setMemory(MemoryModuleType.TRANSPORT_ITEMS_COOLDOWN_TICKS, Integer.valueOf(getRandom().nextInt(60, 100)));
  }
  
  public static AttributeSupplier.Builder createAttributes() {
    return Mob.createMobAttributes()
      .add(Attributes.MOVEMENT_SPEED, 0.20000000298023224D)
      .add(Attributes.STEP_HEIGHT, 1.0D)
      .add(Attributes.MAX_HEALTH, 12.0D);
  }
  
  public CopperGolemState getState() {
    return this.entityData.<CopperGolemState>get(COPPER_GOLEM_STATE);
  }
  
  public void setState(CopperGolemState state) {
    this.entityData.set(COPPER_GOLEM_STATE, state);
  }
  
  public WeatheringCopper.WeatherState getWeatherState() {
    return this.entityData.<WeatheringCopper.WeatherState>get(DATA_WEATHER_STATE);
  }
  
  public void setWeatherState(WeatheringCopper.WeatherState state) {
    this.entityData.set(DATA_WEATHER_STATE, state);
  }
  
  public void setOpenedChestPos(BlockPos openedChestPos) {
    this.openedChestPos = openedChestPos;
  }
  
  public void clearOpenedChestPos() {
    this.openedChestPos = null;
  }
  
  public AnimationState getIdleAnimationState() {
    return this.idleAnimationState;
  }
  
  public AnimationState getInteractionGetItemAnimationState() {
    return this.interactionGetItemAnimationState;
  }
  
  public AnimationState getInteractionGetNoItemAnimationState() {
    return this.interactionGetNoItemAnimationState;
  }
  
  public AnimationState getInteractionDropItemAnimationState() {
    return this.interactionDropItemAnimationState;
  }
  
  public AnimationState getInteractionDropNoItemAnimationState() {
    return this.interactionDropNoItemAnimationState;
  }
  
  protected Brain<CopperGolem> makeBrain(Brain.Packed packedBrain) {
    return BRAIN_PROVIDER.makeBrain(this, packedBrain);
  }
  
  public Brain<CopperGolem> getBrain() {
    return (Brain)super.getBrain();
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    super.defineSynchedData(entityData);
    entityData.define(DATA_WEATHER_STATE, WeatheringCopper.WeatherState.UNAFFECTED);
    entityData.define(COPPER_GOLEM_STATE, CopperGolemState.IDLE);
  }
  
  public void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    output.putLong("next_weather_age", this.nextWeatheringTick);
    output.store("weather_state", WeatheringCopper.WeatherState.CODEC, getWeatherState());
  }
  
  public void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    this.nextWeatheringTick = input.getLongOr("next_weather_age", -1L);
    setWeatherState(input.<WeatheringCopper.WeatherState>read("weather_state", WeatheringCopper.WeatherState.CODEC).orElse(WeatheringCopper.WeatherState.UNAFFECTED));
  }
  
  protected void customServerAiStep(ServerLevel level) {
    ProfilerFiller profiler = Profiler.get();
    profiler.push("copperGolemBrain");
    getBrain().tick(level, this);
    profiler.pop();
    profiler.push("copperGolemActivityUpdate");
    CopperGolemAi.updateActivity(this);
    profiler.pop();
    super.customServerAiStep(level);
  }
  
  public void tick() {
    super.tick();
    if (level().isClientSide()) {
      if (!isNoAi())
        setupAnimationStates(); 
    } else {
      updateWeathering((ServerLevel)level(), level().getRandom(), level().getGameTime());
    } 
  }
  
  public InteractionResult mobInteract(Player player, InteractionHand hand) {
    ItemStack itemStack = player.getItemInHand(hand);
    if (itemStack.isEmpty()) {
      ItemStack equippedItem = getMainHandItem();
      if (!equippedItem.isEmpty()) {
        BehaviorUtils.throwItem(this, equippedItem, player.position());
        setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        return InteractionResult.SUCCESS;
      } 
    } 
    Level level = level();
    if (itemStack.is(Items.SHEARS) && readyForShearing()) {
      if (level instanceof ServerLevel) {
        ServerLevel serverLevel = (ServerLevel)level;
        shear(serverLevel, SoundSource.PLAYERS, itemStack);
        gameEvent(GameEvent.SHEAR, player);
        itemStack.hurtAndBreak(1, player, hand);
      } 
      return InteractionResult.SUCCESS;
    } 
    if (level.isClientSide())
      return InteractionResult.PASS; 
    if (itemStack.is(Items.HONEYCOMB) && 
      this.nextWeatheringTick != -2L) {
      level.levelEvent(this, 3003, blockPosition(), 0);
      this.nextWeatheringTick = -2L;
      usePlayerItem(player, hand, itemStack);
      return InteractionResult.SUCCESS_SERVER;
    } 
    if (itemStack.is(ItemTags.AXES) && 
      this.nextWeatheringTick == -2L) {
      level.playSound(null, this, SoundEvents.AXE_SCRAPE, getSoundSource(), 1.0F, 1.0F);
      level.levelEvent(this, 3004, blockPosition(), 0);
      this.nextWeatheringTick = -1L;
      itemStack.hurtAndBreak(1, player, hand.asEquipmentSlot());
      return InteractionResult.SUCCESS_SERVER;
    } 
    if (itemStack.is(ItemTags.AXES)) {
      WeatheringCopper.WeatherState weatherState = getWeatherState();
      if (weatherState != WeatheringCopper.WeatherState.UNAFFECTED) {
        level.playSound(null, this, SoundEvents.AXE_SCRAPE, getSoundSource(), 1.0F, 1.0F);
        level.levelEvent(this, 3005, blockPosition(), 0);
        this.nextWeatheringTick = -1L;
        this.entityData.set(DATA_WEATHER_STATE, weatherState.previous(), true);
        itemStack.hurtAndBreak(1, player, hand.asEquipmentSlot());
        return InteractionResult.SUCCESS_SERVER;
      } 
    } 
    return super.mobInteract(player, hand);
  }
  
  private void updateWeathering(ServerLevel level, RandomSource random, long gameTime) {
    if (this.nextWeatheringTick == -2L)
      return; 
    if (this.nextWeatheringTick == -1L) {
      this.nextWeatheringTick = gameTime + (long)random.nextIntBetweenInclusive(504000, 552000);
      return;
    } 
    WeatheringCopper.WeatherState weatherState = this.entityData.<WeatheringCopper.WeatherState>get(DATA_WEATHER_STATE);
    boolean isFullyOxidized = weatherState.equals(WeatheringCopper.WeatherState.OXIDIZED);
    if (gameTime >= this.nextWeatheringTick && !isFullyOxidized) {
      WeatheringCopper.WeatherState newState = weatherState.next();
      boolean isNewStateFullyOxidized = newState.equals(WeatheringCopper.WeatherState.OXIDIZED);
      setWeatherState(newState);
      this.nextWeatheringTick = isNewStateFullyOxidized ? 0L : (this.nextWeatheringTick + (long)random.nextIntBetweenInclusive(504000, 552000));
    } 
    if (isFullyOxidized && 
      canTurnToStatue(level))
      turnToStatue(level); 
  }
  
  private boolean canTurnToStatue(Level level) {
    return (level.getBlockState(blockPosition()).isAir() && level.getRandom().nextFloat() <= 0.0058F);
  }
  
  private void turnToStatue(ServerLevel level) {
    BlockPos pos = blockPosition();
    level.setBlock(pos, Blocks.COPPER_GOLEM_STATUE.weathering().oxidized().defaultBlockState()
        .setValue(CopperGolemStatueBlock.POSE, CopperGolemStatueBlock.Pose.values()[this.random.nextInt(0, (CopperGolemStatueBlock.Pose.values()).length)])
        .setValue(CopperGolemStatueBlock.FACING, Direction.fromYRot((double)getYRot())), 3);
    BlockEntity blockEntity = level.getBlockEntity(pos);
    if (blockEntity instanceof CopperGolemStatueBlockEntity) {
      CopperGolemStatueBlockEntity copperGolemStatueBlockEntity = (CopperGolemStatueBlockEntity)blockEntity;
      copperGolemStatueBlockEntity.createStatue(this);
      dropPreservedEquipment(level);
      discard();
      playSound(SoundEvents.COPPER_GOLEM_BECOME_STATUE);
      if (isLeashed())
        if (level.getGameRules().get(GameRules.ENTITY_DROPS)) {
          dropLeash();
        } else {
          removeLeash();
        }  
    } 
  }
  
  private void setupAnimationStates() {
    switch (getState()) {
      case IDLE:
        this.interactionGetNoItemAnimationState.stop();
        this.interactionGetItemAnimationState.stop();
        this.interactionDropItemAnimationState.stop();
        this.interactionDropNoItemAnimationState.stop();
        if (this.idleAnimationStartTick == this.tickCount) {
          this.idleAnimationState.start(this.tickCount);
        } else if (this.idleAnimationStartTick == 0) {
          this.idleAnimationStartTick = this.tickCount + this.random.nextInt(200, 240);
        } 
        if ((float)this.tickCount == (float)this.idleAnimationStartTick + 10.0F) {
          playHeadSpinSound();
          this.idleAnimationStartTick = 0;
        } 
        break;
      case GETTING_ITEM:
        this.idleAnimationState.stop();
        this.idleAnimationStartTick = 0;
        this.interactionGetNoItemAnimationState.stop();
        this.interactionDropItemAnimationState.stop();
        this.interactionDropNoItemAnimationState.stop();
        this.interactionGetItemAnimationState.startIfStopped(this.tickCount);
        break;
      case GETTING_NO_ITEM:
        this.idleAnimationState.stop();
        this.idleAnimationStartTick = 0;
        this.interactionGetItemAnimationState.stop();
        this.interactionDropNoItemAnimationState.stop();
        this.interactionDropItemAnimationState.stop();
        this.interactionGetNoItemAnimationState.startIfStopped(this.tickCount);
        break;
      case DROPPING_ITEM:
        this.idleAnimationState.stop();
        this.idleAnimationStartTick = 0;
        this.interactionGetItemAnimationState.stop();
        this.interactionGetNoItemAnimationState.stop();
        this.interactionDropNoItemAnimationState.stop();
        this.interactionDropItemAnimationState.startIfStopped(this.tickCount);
        break;
      case DROPPING_NO_ITEM:
        this.idleAnimationState.stop();
        this.idleAnimationStartTick = 0;
        this.interactionGetItemAnimationState.stop();
        this.interactionGetNoItemAnimationState.stop();
        this.interactionDropItemAnimationState.stop();
        this.interactionDropNoItemAnimationState.startIfStopped(this.tickCount);
        break;
    } 
  }
  
  public void spawn(WeatheringCopper.WeatherState weatherState) {
    setWeatherState(weatherState);
    playSpawnSound();
  }
  
  public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason, SpawnGroupData groupData) {
    playSpawnSound();
    return super.finalizeSpawn(level, difficulty, spawnReason, groupData);
  }
  
  public void playSpawnSound() {
    playSound(SoundEvents.COPPER_GOLEM_SPAWN);
  }
  
  private void playHeadSpinSound() {
    if (!isSilent())
      level().playLocalSound(getX(), getY(), getZ(), getSpinHeadSound(), getSoundSource(), 1.0F, 1.0F, false); 
  }
  
  protected SoundEvent getHurtSound(DamageSource source) {
    return CopperGolemOxidationLevels.getOxidationLevel(getWeatherState()).hurtSound();
  }
  
  protected SoundEvent getDeathSound() {
    return CopperGolemOxidationLevels.getOxidationLevel(getWeatherState()).deathSound();
  }
  
  protected void playStepSound(BlockPos pos, BlockState blockState) {
    playSound(CopperGolemOxidationLevels.getOxidationLevel(getWeatherState()).stepSound(), 1.0F, 1.0F);
  }
  
  private SoundEvent getSpinHeadSound() {
    return CopperGolemOxidationLevels.getOxidationLevel(getWeatherState()).spinHeadSound();
  }
  
  public Vec3 getLeashOffset() {
    return new Vec3(0.0D, (double)(0.75F * getEyeHeight()), 0.0D);
  }
  
  public boolean hasContainerOpen(ContainerOpenersCounter container, BlockPos blockPos) {
    if (this.openedChestPos == null)
      return false; 
    BlockState blockState = level().getBlockState(this.openedChestPos);
    return (this.openedChestPos.equals(blockPos) || (blockState.getBlock() instanceof ChestBlock && 
      blockState.getValue(ChestBlock.TYPE) != ChestType.SINGLE && 
      ChestBlock.getConnectedBlockPos(this.openedChestPos, blockState).equals(blockPos)));
  }
  
  public double getContainerInteractionRange() {
    return 3.0D;
  }
  
  public void shear(ServerLevel level, SoundSource soundSource, ItemStack tool) {
    level.playSound(null, this, SoundEvents.COPPER_GOLEM_SHEAR, soundSource, 1.0F, 1.0F);
    ItemStack itemStack = getItemBySlot(EQUIPMENT_SLOT_ANTENNA);
    setItemSlot(EQUIPMENT_SLOT_ANTENNA, ItemStack.EMPTY);
    spawnAtLocation(level, itemStack, 1.5F);
  }
  
  public boolean readyForShearing() {
    return getItemBySlot(EQUIPMENT_SLOT_ANTENNA).is(ItemTags.SHEARABLE_FROM_COPPER_GOLEM);
  }
  
  protected void dropEquipment(ServerLevel level) {
    super.dropEquipment(level);
    dropPreservedEquipment(level);
  }
  
  protected void actuallyHurt(ServerLevel level, DamageSource source, float dmg) {
    super.actuallyHurt(level, source, dmg);
    setState(CopperGolemState.IDLE);
  }
  
  public void thunderHit(ServerLevel level, LightningBolt lightningBolt) {
    super.thunderHit(level, lightningBolt);
    UUID lightningBoltUUID = lightningBolt.getUUID();
    if (!lightningBoltUUID.equals(this.lastLightningBoltUUID)) {
      this.lastLightningBoltUUID = lightningBoltUUID;
      WeatheringCopper.WeatherState weatherState = getWeatherState();
      if (weatherState != WeatheringCopper.WeatherState.UNAFFECTED) {
        this.nextWeatheringTick = -1L;
        this.entityData.set(DATA_WEATHER_STATE, weatherState.previous(), true);
      } 
    } 
  }
}
