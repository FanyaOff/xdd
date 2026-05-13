package net.minecraft.world.entity.monster;

import com.google.common.collect.Sets;
import com.google.common.collect.UnmodifiableIterator;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.entity.EntityAttachments;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ItemBasedSteering;
import net.minecraft.world.entity.ItemSteerable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveToBlockGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class Strider extends Animal implements ItemSteerable {
  private static final Identifier SUFFOCATING_MODIFIER_ID = Identifier.withDefaultNamespace("suffocating");
  
  private static final AttributeModifier SUFFOCATING_MODIFIER = new AttributeModifier(SUFFOCATING_MODIFIER_ID, -0.3400000035762787D, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
  
  private static final float SUFFOCATE_STEERING_MODIFIER = 0.35F;
  
  private static final float STEERING_MODIFIER = 0.55F;
  
  private static final EntityDataAccessor<Integer> DATA_BOOST_TIME = SynchedEntityData.defineId(Strider.class, EntityDataSerializers.INT);
  
  private static final EntityDataAccessor<Boolean> DATA_SUFFOCATING = SynchedEntityData.defineId(Strider.class, EntityDataSerializers.BOOLEAN);
  
  private static final EntityDimensions BABY_DIMENSIONS = EntityDimensions.scalable(0.45F, 0.85F)
    .withEyeHeight(0.4375F)
    .withAttachments(EntityAttachments.builder()
      .attach(EntityAttachment.PASSENGER, 0.0F, 0.65625F, 0.0F));
  
  private final ItemBasedSteering steering;
  
  private TemptGoal temptGoal;
  
  public Strider(EntityType<? extends Strider> strider, Level level) {
    super((EntityType)strider, level);
    this.steering = new ItemBasedSteering(this.entityData, DATA_BOOST_TIME);
    this.blocksBuilding = true;
    setPathfindingMalus(PathType.WATER, -1.0F);
    setPathfindingMalus(PathType.LAVA, 0.0F);
    setPathfindingMalus(PathType.FIRE_IN_NEIGHBOR, 0.0F);
    setPathfindingMalus(PathType.FIRE, 0.0F);
  }
  
  public static boolean checkStriderSpawnRules(EntityType<Strider> ignoredType, LevelAccessor level, EntitySpawnReason ignoredSpawnType, BlockPos pos, RandomSource ignoredRandom) {
    BlockPos.MutableBlockPos checkPos = pos.mutable();
    do {
      checkPos.move(Direction.UP);
    } while (level.getFluidState(checkPos).is(FluidTags.LAVA));
    return level.getBlockState(checkPos).isAir();
  }
  
  public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
    if (DATA_BOOST_TIME.equals(accessor) && level().isClientSide())
      this.steering.onSynced(); 
    super.onSyncedDataUpdated(accessor);
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    super.defineSynchedData(entityData);
    entityData.define(DATA_BOOST_TIME, Integer.valueOf(0));
    entityData.define(DATA_SUFFOCATING, Boolean.valueOf(false));
  }
  
  public boolean canUseSlot(EquipmentSlot slot) {
    if (slot == EquipmentSlot.SADDLE)
      return (isAlive() && !isBaby()); 
    return super.canUseSlot(slot);
  }
  
  protected boolean canDispenserEquipIntoSlot(EquipmentSlot slot) {
    return (slot == EquipmentSlot.SADDLE || super.canDispenserEquipIntoSlot(slot));
  }
  
  protected Holder<SoundEvent> getEquipSound(EquipmentSlot slot, ItemStack stack, Equippable equippable) {
    if (slot == EquipmentSlot.SADDLE)
      return SoundEvents.STRIDER_SADDLE; 
    return super.getEquipSound(slot, stack, equippable);
  }
  
  protected void registerGoals() {
    this.goalSelector.addGoal(1, new PanicGoal(this, 1.65D));
    this.goalSelector.addGoal(2, new BreedGoal(this, 1.0D));
    this.temptGoal = new TemptGoal(this, 1.4D, i -> i.is(ItemTags.STRIDER_TEMPT_ITEMS), false);
    this.goalSelector.addGoal(3, this.temptGoal);
    this.goalSelector.addGoal(4, new StriderGoToLavaGoal(this, 1.0D));
    this.goalSelector.addGoal(5, new FollowParentGoal(this, 1.0D));
    this.goalSelector.addGoal(7, new RandomStrollGoal(this, 1.0D, 60));
    this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F));
    this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    this.goalSelector.addGoal(9, new LookAtPlayerGoal(this, Strider.class, 8.0F));
  }
  
  public void setSuffocating(boolean flag) {
    this.entityData.set(DATA_SUFFOCATING, Boolean.valueOf(flag));
    AttributeInstance attribute = getAttribute(Attributes.MOVEMENT_SPEED);
    if (attribute != null)
      if (flag) {
        attribute.addOrUpdateTransientModifier(SUFFOCATING_MODIFIER);
      } else {
        attribute.removeModifier(SUFFOCATING_MODIFIER_ID);
      }  
  }
  
  public boolean isSuffocating() {
    return this.entityData.get(DATA_SUFFOCATING);
  }
  
  public boolean canStandOnFluid(FluidState fluid) {
    return fluid.is(FluidTags.LAVA);
  }
  
  public EntityDimensions getDefaultDimensions(Pose pose) {
    return isBaby() ? BABY_DIMENSIONS : super.getDefaultDimensions(pose);
  }
  
  protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
    if (!level().isClientSide())
      return super.getPassengerAttachmentPoint(passenger, dimensions, scale); 
    float animSpeed = Math.min(0.25F, this.walkAnimation.speed());
    float animPos = this.walkAnimation.position();
    float offset = 0.12F * Mth.cos((double)(animPos * 1.5F)) * 2.0F * animSpeed;
    return super.getPassengerAttachmentPoint(passenger, dimensions, scale).add(0.0D, (double)(offset * scale), 0.0D);
  }
  
  public boolean checkSpawnObstruction(LevelReader level) {
    return level.isUnobstructed(this);
  }
  
  public LivingEntity getControllingPassenger() {
    if (isSaddled()) {
      Entity entity = getFirstPassenger();
      if (entity instanceof Player) {
        Player player = (Player)entity;
        if (player.isHolding(Items.WARPED_FUNGUS_ON_A_STICK))
          return player; 
      } 
    } 
    return super.getControllingPassenger();
  }
  
  public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
    Vec3[] directions = { getCollisionHorizontalEscapeVector((double)getBbWidth(), (double)passenger.getBbWidth(), passenger.getYRot()), 
        getCollisionHorizontalEscapeVector((double)getBbWidth(), (double)passenger.getBbWidth(), passenger.getYRot() - 22.5F), 
        getCollisionHorizontalEscapeVector((double)getBbWidth(), (double)passenger.getBbWidth(), passenger.getYRot() + 22.5F), 
        getCollisionHorizontalEscapeVector((double)getBbWidth(), (double)passenger.getBbWidth(), passenger.getYRot() - 45.0F), 
        getCollisionHorizontalEscapeVector((double)getBbWidth(), (double)passenger.getBbWidth(), passenger.getYRot() + 45.0F) };
    Set<BlockPos> targetBlockPositions = Sets.newLinkedHashSet();
    double colliderTop = (getBoundingBox()).maxY;
    double colliderBottom = (getBoundingBox()).minY - 0.5D;
    BlockPos.MutableBlockPos blockPos = new BlockPos.MutableBlockPos();
    for (Vec3 direction : directions) {
      blockPos.set(getX() + direction.x, colliderTop, getZ() + direction.z);
      for (double y = colliderTop; y > colliderBottom; y--) {
        targetBlockPositions.add(blockPos.immutable());
        blockPos.move(Direction.DOWN);
      } 
    } 
    for (BlockPos targetBlockPos : targetBlockPositions) {
      if (level().getFluidState(targetBlockPos).is(FluidTags.LAVA))
        continue; 
      double blockFloorHeight = level().getBlockFloorHeight(targetBlockPos);
      if (DismountHelper.isBlockFloorValid(blockFloorHeight)) {
        Vec3 location = Vec3.upFromBottomCenterOf(targetBlockPos, blockFloorHeight);
        for (UnmodifiableIterator<Pose> unmodifiableIterator = passenger.getDismountPoses().iterator(); unmodifiableIterator.hasNext(); ) {
          Pose dismountPose = unmodifiableIterator.next();
          AABB poseCollisionBox = passenger.getLocalBoundsForPose(dismountPose);
          if (DismountHelper.canDismountTo(level(), passenger, poseCollisionBox.move(location))) {
            passenger.setPose(dismountPose);
            return location;
          } 
        } 
      } 
    } 
    return new Vec3(getX(), (getBoundingBox()).maxY, getZ());
  }
  
  protected void tickRidden(Player controller, Vec3 riddenInput) {
    setRot(controller.getYRot(), controller.getXRot() * 0.5F);
    this.yRotO = this.yBodyRot = this.yHeadRot = getYRot();
    this.steering.tickBoost();
    super.tickRidden(controller, riddenInput);
  }
  
  protected Vec3 getRiddenInput(Player controller, Vec3 selfInput) {
    return new Vec3(0.0D, 0.0D, 1.0D);
  }
  
  protected float getRiddenSpeed(Player controller) {
    return (float)(getAttributeValue(Attributes.MOVEMENT_SPEED) * (double)(isSuffocating() ? 0.35F : 0.55F) * (double)this.steering.boostFactor());
  }
  
  protected float nextStep() {
    return this.moveDist + 0.6F;
  }
  
  protected void playStepSound(BlockPos pos, BlockState blockState) {
    playSound(isInLava() ? SoundEvents.STRIDER_STEP_LAVA : SoundEvents.STRIDER_STEP, 1.0F, 1.0F);
  }
  
  public boolean boost() {
    return this.steering.boost(getRandom());
  }
  
  protected void checkFallDamage(double ya, boolean onGround, BlockState onState, BlockPos pos) {
    if (isInLava()) {
      resetFallDistance();
      return;
    } 
    super.checkFallDamage(ya, onGround, onState, pos);
  }
  
  public void tick() {
    assert false : "Decompilation failed at line #314 -> offsets [0]";
    assert false : "Decompilation failed at line #315 -> offsets [22]";
    assert false : "Decompilation failed at line #316 -> offsets [32]";
    assert false : "Decompilation failed at line #317 -> offsets [53]";
    assert false : "Decompilation failed at line #320 -> offsets [60]";
    assert false : "Decompilation failed at line #321 -> offsets [67]";
    assert false : "Decompilation failed at line #322 -> offsets [79]";
    assert false : "Decompilation failed at line #324 -> offsets [84]";
    assert false : "Decompilation failed at line #325 -> offsets [122]";
    assert false : "Decompilation failed at line #328 -> offsets [158]";
    assert false : "Decompilation failed at line #331 -> offsets [176]";
    assert false : "Decompilation failed at line #332 -> offsets [180]";
    assert false : "Decompilation failed at line #333 -> offsets [184]";
  }
  
  private boolean isBeingTempted() {
    return (this.temptGoal != null && this.temptGoal.isRunning());
  }
  
  protected boolean shouldPassengersInheritMalus() {
    return true;
  }
  
  private void floatStrider() {
    if (isInLava()) {
      CollisionContext context = CollisionContext.of(this);
      if (!context.isAbove(getLiquidCollisionShape(), blockPosition(), true) || level().getFluidState(blockPosition().above()).is(FluidTags.LAVA)) {
        setDeltaMovement(getDeltaMovement().scale(0.5D).add(0.0D, 0.05D, 0.0D));
      } else {
        setOnGround(true);
      } 
    } 
  }
  
  public VoxelShape getLiquidCollisionShape() {
    return Block.column(16.0D, 0.0D, 8.0D);
  }
  
  public static AttributeSupplier.Builder createAttributes() {
    return Animal.createAnimalAttributes()
      .add(Attributes.MOVEMENT_SPEED, 0.17499999701976776D);
  }
  
  protected SoundEvent getAmbientSound() {
    if (isPanicking() || isBeingTempted())
      return null; 
    return SoundEvents.STRIDER_AMBIENT;
  }
  
  protected SoundEvent getHurtSound(DamageSource source) {
    return SoundEvents.STRIDER_HURT;
  }
  
  protected SoundEvent getDeathSound() {
    return SoundEvents.STRIDER_DEATH;
  }
  
  protected boolean canAddPassenger(Entity passenger) {
    return (!isVehicle() && !isEyeInFluid(FluidTags.LAVA));
  }
  
  public boolean isSensitiveToWater() {
    return true;
  }
  
  public boolean isOnFire() {
    return false;
  }
  
  protected PathNavigation createNavigation(Level level) {
    return new StriderPathNavigation(this, level);
  }
  
  public float getWalkTargetValue(BlockPos pos, LevelReader level) {
    if (level.getBlockState(pos).getFluidState().is(FluidTags.LAVA))
      return 10.0F; 
    return isInLava() ? Float.NEGATIVE_INFINITY : 0.0F;
  }
  
  public Strider getBreedOffspring(ServerLevel level, AgeableMob partner) {
    return EntityTypes.STRIDER.create(level, EntitySpawnReason.BREEDING);
  }
  
  public boolean isFood(ItemStack itemStack) {
    return itemStack.is(ItemTags.STRIDER_FOOD);
  }
  
  public InteractionResult mobInteract(Player player, InteractionHand hand) {
    boolean hasFood = isFood(player.getItemInHand(hand));
    if (!hasFood && isSaddled() && !isVehicle() && !player.isSecondaryUseActive()) {
      if (!level().isClientSide())
        player.startRiding(this); 
      return InteractionResult.SUCCESS;
    } 
    InteractionResult interactionResult = super.mobInteract(player, hand);
    if (!interactionResult.consumesAction()) {
      ItemStack itemStack = player.getItemInHand(hand);
      if (isEquippableInSlot(itemStack, EquipmentSlot.SADDLE))
        return itemStack.interactLivingEntity(player, this, hand); 
      return InteractionResult.PASS;
    } 
    if (hasFood && !isSilent())
      level().playSound(null, getX(), getY(), getZ(), SoundEvents.STRIDER_EAT, getSoundSource(), 1.0F, 1.0F + (this.random.nextFloat() - this.random.nextFloat()) * 0.2F); 
    return interactionResult;
  }
  
  public Vec3 getLeashOffset() {
    return new Vec3(0.0D, (double)(0.6F * getEyeHeight()), (double)(getBbWidth() * 0.4F));
  }
  
  public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason, SpawnGroupData groupData) {
    if (isBaby())
      return super.finalizeSpawn(level, difficulty, spawnReason, groupData); 
    RandomSource random = level.getRandom();
    if (random.nextInt(30) == 0) {
      Mob jockey = EntityTypes.ZOMBIFIED_PIGLIN.create(level.getLevel(), EntitySpawnReason.JOCKEY);
      if (jockey != null) {
        groupData = spawnJockey(level, difficulty, jockey, new Zombie.ZombieGroupData(Zombie.getSpawnAsBabyOdds(random), false));
        jockey.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.WARPED_FUNGUS_ON_A_STICK));
        setItemSlot(EquipmentSlot.SADDLE, new ItemStack(Items.SADDLE));
        setGuaranteedDrop(EquipmentSlot.SADDLE);
      } 
    } else if (random.nextInt(10) == 0) {
      AgeableMob jockey = EntityTypes.STRIDER.create(level.getLevel(), EntitySpawnReason.JOCKEY);
      if (jockey != null) {
        jockey.setAge(-24000);
        groupData = spawnJockey(level, difficulty, jockey, null);
      } 
    } else {
      groupData = new AgeableMob.AgeableMobGroupData(0.5F);
    } 
    return super.finalizeSpawn(level, difficulty, spawnReason, groupData);
  }
  
  private SpawnGroupData spawnJockey(ServerLevelAccessor level, DifficultyInstance difficulty, Mob jockey, SpawnGroupData jockeyGroupData) {
    jockey.snapTo(getX(), getY(), getZ(), getYRot(), 0.0F);
    jockey.finalizeSpawn(level, difficulty, EntitySpawnReason.JOCKEY, jockeyGroupData);
    jockey.startRiding(this, true, false);
    return new AgeableMob.AgeableMobGroupData(0.0F);
  }
  
  private static class StriderPathNavigation extends GroundPathNavigation {
    public StriderPathNavigation(Strider mob, Level level) {
      super(mob, level);
    }
    
    protected PathFinder createPathFinder(int maxVisitedNodes) {
      this.nodeEvaluator = new WalkNodeEvaluator();
      return new PathFinder(this.nodeEvaluator, maxVisitedNodes);
    }
    
    public boolean isStableDestination(BlockPos pos) {
      return (this.level.getBlockState(pos).is(Blocks.LAVA) || super.isStableDestination(pos));
    }
  }
  
  private static class StriderGoToLavaGoal extends MoveToBlockGoal {
    private final Strider strider;
    
    private StriderGoToLavaGoal(Strider strider, double speedModifier) {
      super(strider, speedModifier, 8, 2);
      this.strider = strider;
    }
    
    public BlockPos getMoveToTarget() {
      return this.blockPos;
    }
    
    public boolean canContinueToUse() {
      return (!this.strider.isInLava() && isValidTarget(this.strider.level(), this.blockPos));
    }
    
    public boolean canUse() {
      return (!this.strider.isInLava() && super.canUse());
    }
    
    public boolean shouldRecalculatePath() {
      return (this.tryTicks % 20 == 0);
    }
    
    protected boolean isValidTarget(LevelReader level, BlockPos pos) {
      return (level.getBlockState(pos).is(Blocks.LAVA) && level.getBlockState(pos.above()).isPathfindable(PathComputationType.LAND));
    }
  }
}
