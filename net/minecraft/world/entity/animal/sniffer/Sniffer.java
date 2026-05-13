package net.minecraft.world.entity.animal.sniffer;

import io.netty.buffer.ByteBuf;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.IntFunction;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.Mth;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.sensing.SensorType;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.phys.Vec3;

public class Sniffer extends Animal {
  public enum State {
    IDLING(0),
    FEELING_HAPPY(1),
    SCENTING(2),
    SNIFFING(3),
    SEARCHING(4),
    DIGGING(5),
    RISING(6);
    
    public static final IntFunction<State> BY_ID = ByIdMap.continuous(State::id, values(), ByIdMap.OutOfBoundsStrategy.ZERO);
    
    public static final StreamCodec<ByteBuf, State> STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, State::id);
    
    private final int id;
    
    State(int id) {
      this.id = id;
    }
    
    public int id() {
      return this.id;
    }
  }
  
  private static final Brain.Provider<Sniffer> BRAIN_PROVIDER = Brain.provider(
      List.of(MemoryModuleType.SNIFFER_EXPLORED_POSITIONS), 

      
      (Collection)List.of(SensorType.NEAREST_LIVING_ENTITIES, SensorType.HURT_BY, SensorType.NEAREST_PLAYERS, SensorType.FOOD_TEMPTATIONS), paramSniffer -> 




      
      SnifferAi.getActivities());
  
  private static final int DIGGING_PARTICLES_DELAY_TICKS = 1700;
  
  private static final int DIGGING_PARTICLES_DURATION_TICKS = 6000;
  
  private static final int DIGGING_PARTICLES_AMOUNT = 30;
  
  private static final int DIGGING_DROP_SEED_OFFSET_TICKS = 120;
  
  private static final int SNIFFER_BABY_START_AGE = -48000;
  
  private static final float DIGGING_BB_HEIGHT_OFFSET = 0.4F;
  
  private static final EntityDimensions DIGGING_DIMENSIONS = EntityDimensions.scalable(EntityTypes.SNIFFER.getWidth(), EntityTypes.SNIFFER.getHeight() - 0.4F).withEyeHeight(0.81F);
  
  public static AttributeSupplier.Builder createAttributes() {
    return Animal.createAnimalAttributes()
      .add(Attributes.MOVEMENT_SPEED, 0.10000000149011612D)
      .add(Attributes.MAX_HEALTH, 14.0D);
  }
  
  private static final EntityDataAccessor<State> DATA_STATE = SynchedEntityData.defineId(Sniffer.class, EntityDataSerializers.SNIFFER_STATE);
  
  private static final EntityDataAccessor<Integer> DATA_DROP_SEED_AT_TICK = SynchedEntityData.defineId(Sniffer.class, EntityDataSerializers.INT);
  
  public final AnimationState feelingHappyAnimationState = new AnimationState();
  
  public final AnimationState scentingAnimationState = new AnimationState();
  
  public final AnimationState sniffingAnimationState = new AnimationState();
  
  public final AnimationState diggingAnimationState = new AnimationState();
  
  public final AnimationState risingAnimationState = new AnimationState();
  
  public Sniffer(EntityType<? extends Animal> type, Level level) {
    super(type, level);
    getNavigation().setCanFloat(true);
    setPathfindingMalus(PathType.WATER, -1.0F);
    setPathfindingMalus(PathType.ON_TOP_OF_POWDER_SNOW, -1.0F);
    setPathfindingMalus(PathType.DAMAGE_CAUTIOUS, -1.0F);
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    super.defineSynchedData(entityData);
    entityData.define(DATA_STATE, State.IDLING);
    entityData.define(DATA_DROP_SEED_AT_TICK, Integer.valueOf(0));
  }
  
  public void onPathfindingStart() {
    super.onPathfindingStart();
    if (isOnFire() || isInWater())
      setPathfindingMalus(PathType.WATER, 0.0F); 
  }
  
  public void onPathfindingDone() {
    setPathfindingMalus(PathType.WATER, -1.0F);
  }
  
  public int getBabyStartAge() {
    return -48000;
  }
  
  public EntityDimensions getDefaultDimensions(Pose pose) {
    if (getState() == State.DIGGING)
      return DIGGING_DIMENSIONS.scale(getAgeScale()); 
    return super.getDefaultDimensions(pose);
  }
  
  public boolean isSearching() {
    return (getState() == State.SEARCHING);
  }
  
  public boolean isTempted() {
    return this.brain.<Boolean>getMemory(MemoryModuleType.IS_TEMPTED).orElse(Boolean.valueOf(false));
  }
  
  public boolean canSniff() {
    return (!isTempted() && !isPanicking() && !isInWater() && !isInLove() && onGround() && !isPassenger() && !isLeashed());
  }
  
  public boolean canPlayDiggingSound() {
    return (getState() == State.DIGGING || getState() == State.SEARCHING);
  }
  
  private BlockPos getHeadBlock() {
    Vec3 position = getHeadPosition();
    return BlockPos.containing(position.x(), getY() + 0.20000000298023224D, position.z());
  }
  
  private Vec3 getHeadPosition() {
    return position().add(getForward().scale(2.25D));
  }
  
  public boolean supportQuadLeash() {
    return true;
  }
  
  public Vec3[] getQuadLeashOffsets() {
    return Leashable.createQuadLeashOffsets(this, -0.01D, 0.63D, 0.38D, 1.15D);
  }
  
  private State getState() {
    return this.entityData.<State>get(DATA_STATE);
  }
  
  private Sniffer setState(State state) {
    this.entityData.set(DATA_STATE, state);
    return this;
  }
  
  public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
    if (DATA_STATE.equals(accessor)) {
      State state = getState();
      resetAnimations();
      switch (state.ordinal()) {
        case 2:
          this.scentingAnimationState.startIfStopped(this.tickCount);
          break;
        case 3:
          this.sniffingAnimationState.startIfStopped(this.tickCount);
          break;
        case 5:
          this.diggingAnimationState.startIfStopped(this.tickCount);
          break;
        case 6:
          this.risingAnimationState.startIfStopped(this.tickCount);
          break;
        case 1:
          this.feelingHappyAnimationState.startIfStopped(this.tickCount);
          break;
      } 
      refreshDimensions();
    } 
    super.onSyncedDataUpdated(accessor);
  }
  
  private void resetAnimations() {
    this.diggingAnimationState.stop();
    this.sniffingAnimationState.stop();
    this.risingAnimationState.stop();
    this.feelingHappyAnimationState.stop();
    this.scentingAnimationState.stop();
  }
  
  public Sniffer transitionTo(State state) {
    switch (state.ordinal()) {
      case 0:
        setState(State.IDLING);
        break;
      case 2:
        setState(State.SCENTING).onScentingStart();
        break;
      case 3:
        playSound(SoundEvents.SNIFFER_SNIFFING, 1.0F, 1.0F);
        setState(State.SNIFFING);
        break;
      case 4:
        setState(State.SEARCHING);
        break;
      case 5:
        setState(State.DIGGING).onDiggingStart();
        break;
      case 6:
        playSound(SoundEvents.SNIFFER_DIGGING_STOP, 1.0F, 1.0F);
        setState(State.RISING);
        break;
      case 1:
        playSound(SoundEvents.SNIFFER_HAPPY, 1.0F, 1.0F);
        setState(State.FEELING_HAPPY);
        break;
    } 
    return this;
  }
  
  private Sniffer onScentingStart() {
    playSound(SoundEvents.SNIFFER_SCENTING, 1.0F, isBaby() ? 1.3F : 1.0F);
    return this;
  }
  
  private Sniffer onDiggingStart() {
    this.entityData.set(DATA_DROP_SEED_AT_TICK, Integer.valueOf(this.tickCount + 120));
    level().broadcastEntityEvent(this, (byte)63);
    return this;
  }
  
  public Sniffer onDiggingComplete(boolean success) {
    if (success)
      storeExploredPosition(getOnPos()); 
    return this;
  }
  
  Optional<BlockPos> calculateDigPosition() {
    return 
      IntStream.range(0, 5)
      .mapToObj(idx -> LandRandomPos.getPos(this, 10 + 2 * idx, 3))
      .filter(Objects::nonNull)
      .map(BlockPos::containing)
      .filter(position -> level().getWorldBorder().isWithinBounds(position))
      .map(BlockPos::below)
      .filter(this::canDig)
      .findFirst();
  }
  
  boolean canDig() {
    return (!isPanicking() && !isTempted() && !isBaby() && !isInWater() && onGround() && !isPassenger() && canDig(getHeadBlock().below()));
  }
  
  private boolean canDig(BlockPos position) {
    return (level().getBlockState(position).is(BlockTags.SNIFFER_DIGGABLE_BLOCK) && 
      getExploredPositions().noneMatch(explored -> GlobalPos.of(level().dimension(), position).equals(explored)) && 
      (Boolean)Optional.<Path>ofNullable(getNavigation().createPath(position, 1)).map(Path::canReach).orElse(Boolean.valueOf(false)));
  }
  
  private void dropSeed() {
    Level level = level();
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      if (this.entityData.get(DATA_DROP_SEED_AT_TICK) == this.tickCount) {
        BlockPos head = getHeadBlock();
        dropFromGiftLootTable(serverLevel, BuiltInLootTables.SNIFFER_DIGGING, (l, itemStack) -> {
              ItemEntity entity = new ItemEntity(level(), (double)head.getX(), (double)head.getY(), (double)head.getZ(), itemStack);
              entity.setDefaultPickUpDelay();
              l.addFreshEntity(entity);
            });
        playSound(SoundEvents.SNIFFER_DROP_SEED, 1.0F, 1.0F);
        return;
      } 
    } 
  }
  
  private Sniffer emitDiggingParticles(AnimationState state) {
    boolean emit = (
      
      state.getTimeInMillis((float)this.tickCount) > 1700L && state.getTimeInMillis((float)this.tickCount) < 6000L);
    if (emit) {
      BlockPos head = getHeadBlock();
      BlockState stateBelow = level().getBlockState(head.below());
      if (stateBelow.getRenderShape() != RenderShape.INVISIBLE) {
        for (int i = 0; i < 30; i++) {
          Vec3 centered = Vec3.atCenterOf(head).add(0.0D, -0.6499999761581421D, 0.0D);
          level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK, stateBelow), centered.x, centered.y, centered.z, 0.0D, 0.0D, 0.0D);
        } 
        if (this.tickCount % 10 == 0)
          level().playLocalSound(getX(), getY(), getZ(), stateBelow.getSoundType().getHitSound(), getSoundSource(), 0.5F, 0.5F, false); 
      } 
    } 
    if (this.tickCount % 10 == 0)
      level().gameEvent(GameEvent.ENTITY_ACTION, getHeadBlock(), GameEvent.Context.of(this)); 
    return this;
  }
  
  private Sniffer storeExploredPosition(BlockPos position) {
    List<GlobalPos> updated = (List<GlobalPos>)getExploredPositions().limit(20L).collect(Collectors.toList());
    updated.add(0, GlobalPos.of(level().dimension(), position));
    getBrain().setMemory(MemoryModuleType.SNIFFER_EXPLORED_POSITIONS, updated);
    return this;
  }
  
  private Stream<GlobalPos> getExploredPositions() {
    return getBrain().<List<GlobalPos>>getMemory(MemoryModuleType.SNIFFER_EXPLORED_POSITIONS)
      .stream()
      .flatMap(Collection::stream);
  }
  
  public void jumpFromGround() {
    super.jumpFromGround();
    double speedModifier = this.moveControl.getSpeedModifier();
    if (speedModifier > 0.0D) {
      double current = getDeltaMovement().horizontalDistanceSqr();
      if (current < 0.01D)
        moveRelative(0.1F, new Vec3(0.0D, 0.0D, 1.0D)); 
    } 
  }
  
  public void spawnChildFromBreeding(ServerLevel level, Animal partner) {
    ItemStack itemStack = new ItemStack(Items.SNIFFER_EGG);
    ItemEntity entity = new ItemEntity(level, position().x(), position().y(), position().z(), itemStack);
    entity.setDefaultPickUpDelay();
    finalizeSpawnChildFromBreeding(level, partner, null);
    playSound(SoundEvents.SNIFFER_EGG_PLOP, 1.0F, (this.random.nextFloat() - this.random.nextFloat()) * 0.2F + 0.5F);
    level.addFreshEntity(entity);
  }
  
  public void die(DamageSource source) {
    transitionTo(State.IDLING);
    super.die(source);
  }
  
  public void tick() {
    switch (getState().ordinal()) {
      case 5:
        emitDiggingParticles(this.diggingAnimationState).dropSeed();
        break;
      case 4:
        playSearchingSound();
        break;
    } 
    super.tick();
  }
  
  public InteractionResult mobInteract(Player player, InteractionHand hand) {
    ItemStack heldItem = player.getItemInHand(hand);
    boolean isFood = isFood(heldItem);
    InteractionResult interactionResult = super.mobInteract(player, hand);
    if (interactionResult.consumesAction() && isFood)
      playEatingSound(); 
    return interactionResult;
  }
  
  protected void playEatingSound() {
    level().playSound(null, this, SoundEvents.SNIFFER_EAT, SoundSource.NEUTRAL, 1.0F, Mth.randomBetween(level().getRandom(), 0.8F, 1.2F));
  }
  
  private void playSearchingSound() {
    if (level().isClientSide() && this.tickCount % 20 == 0)
      level().playLocalSound(getX(), getY(), getZ(), SoundEvents.SNIFFER_SEARCHING, getSoundSource(), 1.0F, 1.0F, false); 
  }
  
  protected void playStepSound(BlockPos pos, BlockState blockState) {
    playSound(SoundEvents.SNIFFER_STEP, 0.15F, 1.0F);
  }
  
  protected SoundEvent getAmbientSound() {
    return Set.<State>of(State.DIGGING, State.SEARCHING).contains(getState()) ? null : SoundEvents.SNIFFER_IDLE;
  }
  
  protected SoundEvent getHurtSound(DamageSource source) {
    return SoundEvents.SNIFFER_HURT;
  }
  
  protected SoundEvent getDeathSound() {
    return SoundEvents.SNIFFER_DEATH;
  }
  
  public int getMaxHeadYRot() {
    return 50;
  }
  
  public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
    return EntityTypes.SNIFFER.create(level, EntitySpawnReason.BREEDING);
  }
  
  public boolean canMate(Animal partner) {
    if (partner instanceof Sniffer) {
      Sniffer snifferPartner = (Sniffer)partner;
      Set<State> states = Set.of(State.IDLING, State.SCENTING, State.FEELING_HAPPY);
      return (states.contains(getState()) && states.contains(snifferPartner.getState()) && super.canMate(partner));
    } 
    return false;
  }
  
  public boolean isFood(ItemStack itemStack) {
    return itemStack.is(ItemTags.SNIFFER_FOOD);
  }
  
  protected Brain<Sniffer> makeBrain(Brain.Packed packedBrain) {
    return BRAIN_PROVIDER.makeBrain(this, packedBrain);
  }
  
  public Brain<Sniffer> getBrain() {
    return (Brain)super.getBrain();
  }
  
  protected void customServerAiStep(ServerLevel level) {
    ProfilerFiller profiler = Profiler.get();
    profiler.push("snifferBrain");
    getBrain().tick(level, this);
    profiler.popPush("snifferActivityUpdate");
    SnifferAi.updateActivity(this);
    profiler.pop();
    super.customServerAiStep(level);
  }
}
