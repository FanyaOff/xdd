package net.minecraft.world.entity.animal.frog;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Unit;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.LookControl;
import net.minecraft.world.entity.ai.control.SmoothSwimmingMoveControl;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.navigation.AmphibiousPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.sensing.SensorType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.cubemob.AbstractCubeMob;
import net.minecraft.world.entity.variant.SpawnContext;
import net.minecraft.world.entity.variant.VariantUtils;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.AmphibiousNodeEvaluator;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public class Frog extends Animal {
  private static final Brain.Provider<Frog> BRAIN_PROVIDER = Brain.provider(
      (Collection)List.of(SensorType.NEAREST_LIVING_ENTITIES, SensorType.HURT_BY, SensorType.FROG_ATTACKABLES, SensorType.FROG_TEMPTATIONS, SensorType.IS_IN_WATER), paramFrog -> 





      
      FrogAi.getActivities());
  
  private static final EntityDataAccessor<Holder<FrogVariant>> DATA_VARIANT_ID = SynchedEntityData.defineId(Frog.class, EntityDataSerializers.FROG_VARIANT);
  
  private static final EntityDataAccessor<OptionalInt> DATA_TONGUE_TARGET_ID = SynchedEntityData.defineId(Frog.class, EntityDataSerializers.OPTIONAL_UNSIGNED_INT);
  
  private static final int FROG_FALL_DAMAGE_REDUCTION = 5;
  
  private static final ResourceKey<FrogVariant> DEFAULT_VARIANT = FrogVariants.TEMPERATE;
  
  public final AnimationState jumpAnimationState = new AnimationState();
  
  public final AnimationState croakAnimationState = new AnimationState();
  
  public final AnimationState tongueAnimationState = new AnimationState();
  
  public final AnimationState swimIdleAnimationState = new AnimationState();
  
  public Frog(EntityType<? extends Animal> type, Level level) {
    super(type, level);
    this.lookControl = new FrogLookControl(this);
    setPathfindingMalus(PathType.WATER, 4.0F);
    setPathfindingMalus(PathType.TRAPDOOR, -1.0F);
    this.moveControl = new SmoothSwimmingMoveControl(this, 85, 10, 0.02F, 0.1F, true);
  }
  
  protected Brain<Frog> makeBrain(Brain.Packed packedBrain) {
    return BRAIN_PROVIDER.makeBrain(this, packedBrain);
  }
  
  public Brain<Frog> getBrain() {
    return (Brain)super.getBrain();
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    super.defineSynchedData(entityData);
    Registry<FrogVariant> variants = registryAccess().lookupOrThrow(Registries.FROG_VARIANT);
    entityData.define(DATA_VARIANT_ID, VariantUtils.getDefaultOrAny(registryAccess(), DEFAULT_VARIANT));
    entityData.define(DATA_TONGUE_TARGET_ID, OptionalInt.empty());
  }
  
  public void eraseTongueTarget() {
    this.entityData.set(DATA_TONGUE_TARGET_ID, OptionalInt.empty());
  }
  
  public Optional<Entity> getTongueTarget() {
    Objects.requireNonNull(level());
    return this.entityData.<OptionalInt>get(DATA_TONGUE_TARGET_ID).stream().<Entity>mapToObj(level()::getEntity)
      .filter(Objects::nonNull)
      .findFirst();
  }
  
  public void setTongueTarget(Entity target) {
    this.entityData.set(DATA_TONGUE_TARGET_ID, OptionalInt.of(target.getId()));
  }
  
  public int getHeadRotSpeed() {
    return 35;
  }
  
  public int getMaxHeadYRot() {
    return 5;
  }
  
  public Holder<FrogVariant> getVariant() {
    return this.entityData.<Holder<FrogVariant>>get(DATA_VARIANT_ID);
  }
  
  private void setVariant(Holder<FrogVariant> variant) {
    this.entityData.set(DATA_VARIANT_ID, variant);
  }
  
  public <T> T get(DataComponentType<? extends T> type) {
    if (type == DataComponents.FROG_VARIANT)
      return castComponentValue(type, getVariant()); 
    return super.get(type);
  }
  
  protected void applyImplicitComponents(DataComponentGetter components) {
    applyImplicitComponentIfPresent(components, DataComponents.FROG_VARIANT);
    super.applyImplicitComponents(components);
  }
  
  protected <T> boolean applyImplicitComponent(DataComponentType<T> type, T value) {
    if (type == DataComponents.FROG_VARIANT) {
      setVariant(Frog.<Holder<FrogVariant>>castComponentValue(DataComponents.FROG_VARIANT, value));
      return true;
    } 
    return super.applyImplicitComponent(type, value);
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    VariantUtils.writeVariant(output, getVariant());
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    VariantUtils.<FrogVariant>readVariant(input, Registries.FROG_VARIANT).ifPresent(this::setVariant);
  }
  
  protected void customServerAiStep(ServerLevel level) {
    ProfilerFiller profiler = Profiler.get();
    profiler.push("frogBrain");
    getBrain().tick(level, this);
    profiler.pop();
    profiler.push("frogActivityUpdate");
    FrogAi.updateActivity(this);
    profiler.pop();
    super.customServerAiStep(level);
  }
  
  public void tick() {
    if (level().isClientSide())
      this.swimIdleAnimationState.animateWhen((isInWater() && !this.walkAnimation.isMoving()), this.tickCount); 
    super.tick();
  }
  
  public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
    if (DATA_POSE.equals(accessor)) {
      Pose pose = getPose();
      if (pose == Pose.LONG_JUMPING) {
        this.jumpAnimationState.start(this.tickCount);
      } else {
        this.jumpAnimationState.stop();
      } 
      if (pose == Pose.CROAKING) {
        this.croakAnimationState.start(this.tickCount);
      } else {
        this.croakAnimationState.stop();
      } 
      if (pose == Pose.USING_TONGUE) {
        this.tongueAnimationState.start(this.tickCount);
      } else {
        this.tongueAnimationState.stop();
      } 
    } 
    super.onSyncedDataUpdated(accessor);
  }
  
  protected void updateWalkAnimation(float distance) {
    float targetSpeed;
    if (this.jumpAnimationState.isStarted()) {
      targetSpeed = 0.0F;
    } else {
      targetSpeed = Math.min(distance * 25.0F, 1.0F);
    } 
    this.walkAnimation.update(targetSpeed, 0.4F, isBaby() ? 3.0F : 1.0F);
  }
  
  public void playEatingSound() {
    level().playSound(null, this, SoundEvents.FROG_EAT, SoundSource.NEUTRAL, 2.0F, 1.0F);
  }
  
  public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
    Frog frog = EntityTypes.FROG.create(level, EntitySpawnReason.BREEDING);
    if (frog != null)
      FrogAi.initMemories(frog, level.getRandom()); 
    return frog;
  }
  
  protected boolean canBeABaby() {
    return false;
  }
  
  public void spawnChildFromBreeding(ServerLevel level, Animal partner) {
    finalizeSpawnChildFromBreeding(level, partner, null);
    getBrain().setMemory(MemoryModuleType.IS_PREGNANT, Unit.INSTANCE);
  }
  
  public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason, SpawnGroupData groupData) {
    VariantUtils.<FrogVariant>selectVariantToSpawn(SpawnContext.create(level, blockPosition()), Registries.FROG_VARIANT).ifPresent(this::setVariant);
    FrogAi.initMemories(this, level.getRandom());
    return super.finalizeSpawn(level, difficulty, spawnReason, groupData);
  }
  
  private class FrogLookControl extends LookControl {
    public FrogLookControl(Mob mob) {
      super(mob);
    }
    
    protected boolean resetXRotOnTick() {
      return Frog.this.getTongueTarget().isEmpty();
    }
  }
  
  public static AttributeSupplier.Builder createAttributes() {
    return Animal.createAnimalAttributes()
      .add(Attributes.MOVEMENT_SPEED, 1.0D)
      .add(Attributes.MAX_HEALTH, 10.0D)
      .add(Attributes.ATTACK_DAMAGE, 10.0D)
      .add(Attributes.STEP_HEIGHT, 1.0D);
  }
  
  protected SoundEvent getAmbientSound() {
    return SoundEvents.FROG_AMBIENT;
  }
  
  protected SoundEvent getHurtSound(DamageSource source) {
    return SoundEvents.FROG_HURT;
  }
  
  protected SoundEvent getDeathSound() {
    return SoundEvents.FROG_DEATH;
  }
  
  protected void playStepSound(BlockPos pos, BlockState blockState) {
    playSound(SoundEvents.FROG_STEP, 0.15F, 1.0F);
  }
  
  public boolean isPushedByFluid() {
    return false;
  }
  
  protected int calculateFallDamage(double fallDistance, float damageModifier) {
    return super.calculateFallDamage(fallDistance, damageModifier) - 5;
  }
  
  protected void travelInWater(Vec3 input, double baseGravity, boolean isFalling, double oldY) {
    moveRelative(getSpeed(), input);
    move(MoverType.SELF, getDeltaMovement());
    setDeltaMovement(getDeltaMovement().scale(0.9D));
  }
  
  public static boolean canEat(LivingEntity entity) {
    if (entity instanceof AbstractCubeMob) {
      AbstractCubeMob cubeMob = (AbstractCubeMob)entity;
      if (cubeMob.getSize() != 1)
        return false; 
    } 
    return entity.is(EntityTypeTags.FROG_FOOD);
  }
  
  protected PathNavigation createNavigation(Level level) {
    return new FrogPathNavigation(this, level);
  }
  
  public LivingEntity getTarget() {
    return getTargetFromBrain();
  }
  
  private static class FrogPathNavigation extends AmphibiousPathNavigation {
    public FrogPathNavigation(Frog mob, Level level) {
      super(mob, level);
    }
    
    public boolean canCutCorner(PathType pathType) {
      return (pathType != PathType.WATER_BORDER && super.canCutCorner(pathType));
    }
    
    protected PathFinder createPathFinder(int maxVisitedNodes) {
      this.nodeEvaluator = new Frog.FrogNodeEvaluator(true);
      return new PathFinder(this.nodeEvaluator, maxVisitedNodes);
    }
  }
  
  private static class FrogNodeEvaluator extends AmphibiousNodeEvaluator {
    private final BlockPos.MutableBlockPos belowPos = new BlockPos.MutableBlockPos();
    
    public FrogNodeEvaluator(boolean prefersShallowSwimming) {
      super(prefersShallowSwimming);
    }
    
    public Node getStart() {
      if (!this.mob.isInWater())
        return super.getStart(); 
      return getStartNode(new BlockPos(Mth.floor((this.mob.getBoundingBox()).minX), Mth.floor((this.mob.getBoundingBox()).minY), Mth.floor((this.mob.getBoundingBox()).minZ)));
    }
    
    public PathType getPathType(PathfindingContext context, int x, int y, int z) {
      this.belowPos.set(x, y - 1, z);
      BlockState belowState = context.getBlockState(this.belowPos);
      if (belowState.is(BlockTags.FROG_PREFER_JUMP_TO))
        return PathType.OPEN; 
      return super.getPathType(context, x, y, z);
    }
  }
  
  public boolean isFood(ItemStack itemStack) {
    return itemStack.is(ItemTags.FROG_FOOD);
  }
  
  public static boolean checkFrogSpawnRules(EntityType<? extends Animal> type, LevelAccessor level, EntitySpawnReason spawnReason, BlockPos pos, RandomSource random) {
    return (level.getBlockState(pos.below()).is(BlockTags.FROGS_SPAWNABLE_ON) && 
      isBrightEnoughToSpawn(level, pos));
  }
}
