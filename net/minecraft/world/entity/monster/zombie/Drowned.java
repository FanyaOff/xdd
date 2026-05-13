package net.minecraft.world.entity.monster.zombie;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.entity.EntityAttachments;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MoveToBlockGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.ai.goal.ZombieAttackGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.AmphibiousPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.animal.axolotl.Axolotl;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.animal.nautilus.ZombieNautilus;
import net.minecraft.world.entity.animal.turtle.Turtle;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;

public class Drowned extends Zombie implements RangedAttackMob {
  public static final float NAUTILUS_SHELL_CHANCE = 0.03F;
  
  private static final float ZOMBIE_NAUTILUS_JOCKEY_CHANCE = 0.5F;
  
  private static final EntityDimensions BABY_DIMENSIONS = EntityDimensions.scalable(0.49F, 0.98F)
    .withEyeHeight(0.775F)
    .withAttachments(EntityAttachments.builder()
      .attach(EntityAttachment.VEHICLE, 0.0F, 0.1875F, 0.0F));
  
  private boolean searchingForLand;
  
  public Drowned(EntityType<? extends Drowned> type, Level level) {
    super((EntityType)type, level);
    this.moveControl = new DrownedMoveControl(this);
    setPathfindingMalus(PathType.WATER, 0.0F);
  }
  
  public static AttributeSupplier.Builder createAttributes() {
    return Zombie.createAttributes()
      .add(Attributes.STEP_HEIGHT, 1.0D);
  }
  
  protected PathNavigation createNavigation(Level level) {
    return new AmphibiousPathNavigation(this, level);
  }
  
  protected void addBehaviourGoals() {
    this.goalSelector.addGoal(1, new DrownedGoToWaterGoal(this, 1.0D));
    this.goalSelector.addGoal(2, new DrownedTridentAttackGoal(this, 1.0D, 40, 10.0F));
    this.goalSelector.addGoal(2, new DrownedAttackGoal(this, 1.0D, false));
    this.goalSelector.addGoal(5, new DrownedGoToBeachGoal(this, 1.0D));
    this.goalSelector.addGoal(6, new DrownedSwimUpGoal(this, 1.0D, level().getSeaLevel()));
    this.goalSelector.addGoal(7, new RandomStrollGoal(this, 1.0D));
    this.targetSelector.addGoal(1, new HurtByTargetGoal(this, new Class<?>[] { Drowned.class }).setAlertOthers(new Class<?>[] { ZombifiedPiglin.class }));
    this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, (target, level) -> okTarget(target)));
    this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, AbstractVillager.class, false));
    this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, IronGolem.class, true));
    this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Axolotl.class, true, false));
    this.targetSelector.addGoal(5, new NearestAttackableTargetGoal<>(this, Turtle.class, 10, true, false, Turtle.BABY_ON_LAND_SELECTOR));
  }
  
  public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason, SpawnGroupData groupData) {
    groupData = super.finalizeSpawn(level, difficulty, spawnReason, groupData);
    if (getItemBySlot(EquipmentSlot.OFFHAND).isEmpty() && 
      level.getRandom().nextFloat() < 0.03F) {
      setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.NAUTILUS_SHELL));
      setGuaranteedDrop(EquipmentSlot.OFFHAND);
    } 
    if ((spawnReason == EntitySpawnReason.NATURAL || spawnReason == EntitySpawnReason.STRUCTURE) && 
      getMainHandItem().is(Items.TRIDENT) && 
      level.getRandom().nextFloat() < 0.5F && 
      !isBaby() && 
      !level.getBiome(blockPosition()).is(BiomeTags.MORE_FREQUENT_DROWNED_SPAWNS)) {
      ZombieNautilus zombieNautilus = EntityTypes.ZOMBIE_NAUTILUS.create(level(), EntitySpawnReason.JOCKEY);
      if (zombieNautilus != null) {
        if (spawnReason == EntitySpawnReason.STRUCTURE)
          zombieNautilus.setPersistenceRequired(); 
        zombieNautilus.snapTo(getX(), getY(), getZ(), getYRot(), 0.0F);
        zombieNautilus.finalizeSpawn(level, difficulty, spawnReason, null);
        startRiding(zombieNautilus, false, false);
        level.addFreshEntity(zombieNautilus);
      } 
    } 
    return groupData;
  }
  
  public static boolean checkDrownedSpawnRules(EntityType<Drowned> type, ServerLevelAccessor level, EntitySpawnReason spawnReason, BlockPos pos, RandomSource random) {
    if (!level.getFluidState(pos.below()).is(FluidTags.WATER) && !EntitySpawnReason.isSpawner(spawnReason))
      return false; 
    Holder<Biome> biome = level.getBiome(pos);
    boolean canMonsterSpawn = (level.getDifficulty() != Difficulty.PEACEFUL && (
      EntitySpawnReason.ignoresLightRequirements(spawnReason) || isDarkEnoughToSpawn(level, pos, random)) && (
      EntitySpawnReason.isSpawner(spawnReason) || level.getFluidState(pos).is(FluidTags.WATER)));
    if (canMonsterSpawn && (EntitySpawnReason.isSpawner(spawnReason) || spawnReason == EntitySpawnReason.REINFORCEMENT))
      return true; 
    if (biome.is(BiomeTags.MORE_FREQUENT_DROWNED_SPAWNS))
      return (random.nextInt(15) == 0 && canMonsterSpawn); 
    return (random.nextInt(40) == 0 && isDeepEnoughToSpawn(level, pos) && canMonsterSpawn);
  }
  
  private static boolean isDeepEnoughToSpawn(LevelAccessor level, BlockPos pos) {
    return (pos.getY() < level.getSeaLevel() - 5);
  }
  
  public EntityDimensions getDefaultDimensions(Pose pose) {
    return isBaby() ? BABY_DIMENSIONS : super.getDefaultDimensions(pose);
  }
  
  protected SoundEvent getAmbientSound() {
    if (isInWater())
      return SoundEvents.DROWNED_AMBIENT_WATER; 
    return SoundEvents.DROWNED_AMBIENT;
  }
  
  protected SoundEvent getHurtSound(DamageSource source) {
    if (isInWater())
      return SoundEvents.DROWNED_HURT_WATER; 
    return SoundEvents.DROWNED_HURT;
  }
  
  protected SoundEvent getDeathSound() {
    if (isInWater())
      return SoundEvents.DROWNED_DEATH_WATER; 
    return SoundEvents.DROWNED_DEATH;
  }
  
  protected SoundEvent getStepSound() {
    return SoundEvents.DROWNED_STEP;
  }
  
  protected SoundEvent getSwimSound() {
    return SoundEvents.DROWNED_SWIM;
  }
  
  protected boolean canSpawnInLiquids() {
    return true;
  }
  
  protected void populateDefaultEquipmentSlots(RandomSource random, DifficultyInstance difficulty) {
    if ((double)random.nextFloat() > 0.9D) {
      int rand = random.nextInt(16);
      if (rand < 10) {
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.TRIDENT));
      } else {
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.FISHING_ROD));
      } 
    } 
  }
  
  protected boolean canReplaceCurrentItem(ItemStack newItemStack, ItemStack currentItemStack, EquipmentSlot slot) {
    if (currentItemStack.is(Items.NAUTILUS_SHELL))
      return false; 
    return super.canReplaceCurrentItem(newItemStack, currentItemStack, slot);
  }
  
  protected boolean convertsInWater() {
    return false;
  }
  
  public boolean checkSpawnObstruction(LevelReader level) {
    return level.isUnobstructed(this);
  }
  
  public boolean okTarget(LivingEntity target) {
    if (target != null) {
      if (level().isBrightOutside() && !target.isInWater())
        return false; 
      return true;
    } 
    return false;
  }
  
  public boolean isPushedByFluid() {
    return !isSwimming();
  }
  
  public boolean wantsToSwim() {
    if (this.searchingForLand)
      return true; 
    LivingEntity target = getTarget();
    if (target != null && target.isInWater())
      return true; 
    return false;
  }
  
  protected void travelInWater(Vec3 input, double baseGravity, boolean isFalling, double oldY) {
    if (isUnderWater() && wantsToSwim()) {
      moveRelative(0.01F, input);
      move(MoverType.SELF, getDeltaMovement());
      setDeltaMovement(getDeltaMovement().scale(0.9D));
    } else {
      super.travelInWater(input, baseGravity, isFalling, oldY);
    } 
  }
  
  public void updateSwimming() {
    if (!level().isClientSide())
      setSwimming((isEffectiveAi() && isUnderWater() && wantsToSwim())); 
  }
  
  public boolean isVisuallySwimming() {
    return (isSwimming() && !isPassenger());
  }
  
  protected boolean closeToNextPos() {
    Path path = getNavigation().getPath();
    if (path != null) {
      BlockPos pos = path.getTarget();
      if (pos != null) {
        double sqrDistToNextPos = distanceToSqr((double)pos.getX(), (double)pos.getY(), (double)pos.getZ());
        if (sqrDistToNextPos < 4.0D)
          return true; 
      } 
    } 
    return false;
  }
  
  public void performRangedAttack(LivingEntity target, float power) {
    ItemStack mainHandItem = getMainHandItem();
    ItemStack tridentItemStack = mainHandItem.is(Items.TRIDENT) ? mainHandItem : new ItemStack(Items.TRIDENT);
    ThrownTrident trident = new ThrownTrident(level(), this, tridentItemStack);
    double xd = target.getX() - getX();
    double yd = target.getY(0.3333333333333333D) - trident.getY();
    double zd = target.getZ() - getZ();
    double distanceToTarget = Math.sqrt(xd * xd + zd * zd);
    Level level = level();
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      Projectile.spawnProjectileUsingShoot(trident, serverLevel, tridentItemStack, xd, yd + distanceToTarget * 0.20000000298023224D, zd, 1.6F, 


          
          (float)(14 - level().getDifficulty().getId() * 4));
    } 
    playSound(SoundEvents.DROWNED_SHOOT, 1.0F, 1.0F / (getRandom().nextFloat() * 0.4F + 0.8F));
  }
  
  public TagKey<Item> getPreferredWeaponType() {
    return ItemTags.DROWNED_PREFERRED_WEAPONS;
  }
  
  public void setSearchingForLand(boolean searchingForLand) {
    this.searchingForLand = searchingForLand;
  }
  
  public boolean isSearchingForLand() {
    return this.searchingForLand;
  }
  
  private static class DrownedTridentAttackGoal extends RangedAttackGoal {
    private final Drowned drowned;
    
    public DrownedTridentAttackGoal(RangedAttackMob mob, double speedModifier, int attackInterval, float attackRadius) {
      super(mob, speedModifier, attackInterval, attackRadius);
      this.drowned = (Drowned)mob;
    }
    
    public boolean canUse() {
      return (super.canUse() && this.drowned.getMainHandItem().is(Items.TRIDENT));
    }
    
    public void start() {
      super.start();
      this.drowned.setAggressive(true);
      this.drowned.startUsingItem(InteractionHand.MAIN_HAND);
    }
    
    public void stop() {
      super.stop();
      this.drowned.stopUsingItem();
      this.drowned.setAggressive(false);
    }
  }
  
  private static class DrownedSwimUpGoal extends Goal {
    private final Drowned drowned;
    
    private final double speedModifier;
    
    private final int seaLevel;
    
    private boolean stuck;
    
    public DrownedSwimUpGoal(Drowned drowned, double speedModifier, int seaLevel) {
      this.drowned = drowned;
      this.speedModifier = speedModifier;
      this.seaLevel = seaLevel;
    }
    
    public boolean canUse() {
      return (!this.drowned.level().isBrightOutside() && this.drowned.isInWater() && this.drowned.getY() < (double)(this.seaLevel - 2));
    }
    
    public boolean canContinueToUse() {
      return (canUse() && !this.stuck);
    }
    
    public void tick() {
      if (this.drowned.getY() < (double)(this.seaLevel - 1) && (this.drowned.getNavigation().isDone() || this.drowned.closeToNextPos())) {
        Vec3 nextPos = DefaultRandomPos.getPosTowards(this.drowned, 4, 8, new Vec3(this.drowned.getX(), (double)(this.seaLevel - 1), this.drowned.getZ()), 1.5707963705062866D);
        if (nextPos == null) {
          this.stuck = true;
          return;
        } 
        this.drowned.getNavigation().moveTo(nextPos.x, nextPos.y, nextPos.z, this.speedModifier);
      } 
    }
    
    public void start() {
      this.drowned.setSearchingForLand(true);
      this.stuck = false;
    }
    
    public void stop() {
      this.drowned.setSearchingForLand(false);
    }
  }
  
  private static class DrownedGoToBeachGoal extends MoveToBlockGoal {
    private final Drowned drowned;
    
    public DrownedGoToBeachGoal(Drowned drowned, double speedModifier) {
      super(drowned, speedModifier, 8, 2);
      this.drowned = drowned;
    }
    
    public boolean canUse() {
      return (super.canUse() && !this.drowned.level().isBrightOutside() && this.drowned.isInWater() && this.drowned.getY() >= (double)(this.drowned.level().getSeaLevel() - 3));
    }
    
    public boolean canContinueToUse() {
      return super.canContinueToUse();
    }
    
    protected boolean isValidTarget(LevelReader level, BlockPos pos) {
      BlockPos above = pos.above();
      if (!level.isEmptyBlock(above) || !level.isEmptyBlock(above.above()))
        return false; 
      return level.getBlockState(pos).entityCanStandOn(level, pos, this.drowned);
    }
    
    public void start() {
      this.drowned.setSearchingForLand(false);
      super.start();
    }
    
    public void stop() {
      super.stop();
    }
  }
  
  private static class DrownedGoToWaterGoal extends Goal {
    private final PathfinderMob mob;
    
    private double wantedX;
    
    private double wantedY;
    
    private double wantedZ;
    
    private final double speedModifier;
    
    private final Level level;
    
    public DrownedGoToWaterGoal(PathfinderMob mob, double speedModifier) {
      this.mob = mob;
      this.speedModifier = speedModifier;
      this.level = mob.level();
      setFlags(EnumSet.of(Goal.Flag.MOVE));
    }
    
    public boolean canUse() {
      if (!this.level.isBrightOutside())
        return false; 
      if (this.mob.isInWater())
        return false; 
      Vec3 pos = getWaterPos();
      if (pos == null)
        return false; 
      this.wantedX = pos.x;
      this.wantedY = pos.y;
      this.wantedZ = pos.z;
      return true;
    }
    
    public boolean canContinueToUse() {
      return !this.mob.getNavigation().isDone();
    }
    
    public void start() {
      this.mob.getNavigation().moveTo(this.wantedX, this.wantedY, this.wantedZ, this.speedModifier);
    }
    
    private Vec3 getWaterPos() {
      RandomSource random = this.mob.getRandom();
      BlockPos pos = this.mob.blockPosition();
      for (int i = 0; i < 10; i++) {
        BlockPos randomPos = pos.offset(random.nextInt(20) - 10, 2 - random.nextInt(8), random.nextInt(20) - 10);
        if (this.level.getBlockState(randomPos).is(Blocks.WATER))
          return Vec3.atBottomCenterOf(randomPos); 
      } 
      return null;
    }
  }
  
  private static class DrownedAttackGoal extends ZombieAttackGoal {
    private final Drowned drowned;
    
    public DrownedAttackGoal(Drowned drowned, double speedModifier, boolean trackTarget) {
      super(drowned, speedModifier, trackTarget);
      this.drowned = drowned;
    }
    
    public boolean canUse() {
      return (super.canUse() && this.drowned.okTarget(this.drowned.getTarget()));
    }
    
    public boolean canContinueToUse() {
      return (super.canContinueToUse() && this.drowned.okTarget(this.drowned.getTarget()));
    }
  }
  
  private static class DrownedMoveControl<T extends Drowned> extends MoveControl<T> {
    public DrownedMoveControl(T drowned) {
      super(drowned);
    }
    
    public void tick() {
      LivingEntity target = ((Drowned)this.mob).getTarget();
      if (((Drowned)this.mob).wantsToSwim() && ((Drowned)this.mob).isInWater()) {
        if ((target != null && target.getY() > ((Drowned)this.mob).getY()) || ((Drowned)this.mob).isSearchingForLand())
          ((Drowned)this.mob).setDeltaMovement(((Drowned)this.mob).getDeltaMovement().add(0.0D, 0.002D, 0.0D)); 
        if (this.operation != MoveControl.Operation.MOVE_TO || ((Drowned)this.mob).getNavigation().isDone()) {
          ((Drowned)this.mob).setSpeed(0.0F);
          return;
        } 
        double xd = this.wantedX - ((Drowned)this.mob).getX();
        double yd = this.wantedY - ((Drowned)this.mob).getY();
        double zd = this.wantedZ - ((Drowned)this.mob).getZ();
        double dd = Math.sqrt(xd * xd + yd * yd + zd * zd);
        yd /= dd;
        float yRotD = (float)(Mth.atan2(zd, xd) * 57.2957763671875D) - 90.0F;
        ((Drowned)this.mob).setYRot(rotlerp(((Drowned)this.mob).getYRot(), yRotD, 90.0F));
        ((Drowned)this.mob).yBodyRot = ((Drowned)this.mob).getYRot();
        float targetSpeed = (float)(this.speedModifier * ((Drowned)this.mob).getAttributeValue(Attributes.MOVEMENT_SPEED));
        float newSpeed = Mth.lerp(0.125F, ((Drowned)this.mob).getSpeed(), targetSpeed);
        ((Drowned)this.mob).setSpeed(newSpeed);
        ((Drowned)this.mob).setDeltaMovement(((Drowned)this.mob).getDeltaMovement().add((double)newSpeed * xd * 0.005D, (double)newSpeed * yd * 0.1D, (double)newSpeed * zd * 0.005D));
      } else {
        if (!((Drowned)this.mob).onGround())
          ((Drowned)this.mob).setDeltaMovement(((Drowned)this.mob).getDeltaMovement().add(0.0D, -0.008D, 0.0D)); 
        super.tick();
      } 
    }
  }
  
  public void rideTick() {
    super.rideTick();
    Entity entity = getControlledVehicle();
    if (entity instanceof PathfinderMob) {
      PathfinderMob pathfinderMob = (PathfinderMob)entity;
      this.yBodyRot = pathfinderMob.yBodyRot;
    } 
  }
  
  public boolean wantsToPickUp(ServerLevel level, ItemStack itemStack) {
    if (itemStack.is(ItemTags.SPEARS))
      return false; 
    return super.wantsToPickUp(level, itemStack);
  }
}
