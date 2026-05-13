package net.minecraft.world.entity.monster.skeleton;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.util.SpecialDates;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FleeSunGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RangedBowAttackGoal;
import net.minecraft.world.entity.ai.goal.RestrictSunGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.animal.turtle.Turtle;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;

public abstract class AbstractSkeleton extends Monster implements RangedAttackMob {
  private static final int HARD_ATTACK_INTERVAL = 20;
  
  private static final int NORMAL_ATTACK_INTERVAL = 40;
  
  protected static final int INCREASED_HARD_ATTACK_INTERVAL = 50;
  
  protected static final int INCREASED_NORMAL_ATTACK_INTERVAL = 70;
  
  private final RangedBowAttackGoal<AbstractSkeleton> bowGoal = new RangedBowAttackGoal<>(this, 1.0D, 20, 15.0F);
  
  private final MeleeAttackGoal meleeGoal = new MeleeAttackGoal(this, 1.2D, false) {
      public void stop() {
        super.stop();
        AbstractSkeleton.this.setAggressive(false);
      }
      
      public void start() {
        super.start();
        AbstractSkeleton.this.setAggressive(true);
      }
    };
  
  protected AbstractSkeleton(EntityType<? extends AbstractSkeleton> type, Level level) {
    super((EntityType)type, level);
    reassessWeaponGoal();
  }
  
  protected void registerGoals() {
    this.goalSelector.addGoal(2, new RestrictSunGoal(this));
    this.goalSelector.addGoal(3, new FleeSunGoal(this, 1.0D));
    this.goalSelector.addGoal(3, new AvoidEntityGoal<>(this, Wolf.class, 6.0F, 1.0D, 1.2D));
    this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 1.0D));
    this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
    this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));
    this.targetSelector.addGoal(1, new HurtByTargetGoal(this, new Class<?>[0]));
    this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, IronGolem.class, true));
    this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Turtle.class, 10, true, false, Turtle.BABY_ON_LAND_SELECTOR));
  }
  
  public static AttributeSupplier.Builder createAttributes() {
    return Monster.createMonsterAttributes()
      .add(Attributes.MOVEMENT_SPEED, 0.25D);
  }
  
  protected void playStepSound(BlockPos pos, BlockState blockState) {
    playSound(getStepSound(), 0.15F, 1.0F);
  }
  
  protected abstract SoundEvent getStepSound();
  
  public void rideTick() {
    super.rideTick();
    Entity entity = getControlledVehicle();
    if (entity instanceof PathfinderMob) {
      PathfinderMob pathfinderMob = (PathfinderMob)entity;
      this.yBodyRot = pathfinderMob.yBodyRot;
    } 
  }
  
  protected void populateDefaultEquipmentSlots(RandomSource random, DifficultyInstance difficulty) {
    super.populateDefaultEquipmentSlots(random, difficulty);
    setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
  }
  
  public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason, SpawnGroupData groupData) {
    groupData = super.finalizeSpawn(level, difficulty, spawnReason, groupData);
    RandomSource random = level.getRandom();
    populateDefaultEquipmentSlots(random, difficulty);
    populateDefaultEquipmentEnchantments(level, random, difficulty);
    reassessWeaponGoal();
    setCanPickUpLoot((random.nextFloat() < 0.55F * difficulty.getSpecialMultiplier()));
    if (getItemBySlot(EquipmentSlot.HEAD).isEmpty() && 
      SpecialDates.isHalloween() && random.nextFloat() < 0.25F) {
      setItemSlot(EquipmentSlot.HEAD, new ItemStack((random.nextFloat() < 0.1F) ? Blocks.JACK_O_LANTERN : Blocks.CARVED_PUMPKIN));
      setDropChance(EquipmentSlot.HEAD, 0.0F);
    } 
    return groupData;
  }
  
  public void reassessWeaponGoal() {
    if (level() == null || level().isClientSide())
      return; 
    this.goalSelector.removeGoal(this.meleeGoal);
    this.goalSelector.removeGoal(this.bowGoal);
    ItemStack usedWeapon = getItemInHand(ProjectileUtil.getWeaponHoldingHand(this, Items.BOW));
    if (usedWeapon.is(Items.BOW)) {
      int minAttackInterval = getHardAttackInterval();
      if (level().getDifficulty() != Difficulty.HARD)
        minAttackInterval = getAttackInterval(); 
      this.bowGoal.setMinAttackInterval(minAttackInterval);
      this.goalSelector.addGoal(4, this.bowGoal);
    } else {
      this.goalSelector.addGoal(4, this.meleeGoal);
    } 
  }
  
  protected int getHardAttackInterval() {
    return 20;
  }
  
  protected int getAttackInterval() {
    return 40;
  }
  
  public void performRangedAttack(LivingEntity target, float power) {
    ItemStack bowItem = getItemInHand(ProjectileUtil.getWeaponHoldingHand(this, Items.BOW));
    ItemStack projectile = getProjectile(bowItem);
    AbstractArrow arrow = getArrow(projectile, power, bowItem);
    double xd = target.getX() - getX();
    double yd = target.getY(0.3333333333333333D) - arrow.getY();
    double zd = target.getZ() - getZ();
    double distanceToTarget = Math.sqrt(xd * xd + zd * zd);
    Level level = level();
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      Projectile.spawnProjectileUsingShoot(arrow, serverLevel, projectile, xd, yd + distanceToTarget * 0.20000000298023224D, zd, 1.6F, 


          
          (float)(14 - serverLevel.getDifficulty().getId() * 4));
    } 
    playSound(SoundEvents.SKELETON_SHOOT, 1.0F, 1.0F / (getRandom().nextFloat() * 0.4F + 0.8F));
  }
  
  protected AbstractArrow getArrow(ItemStack projectile, float power, ItemStack firingWeapon) {
    return ProjectileUtil.getMobArrow(this, projectile, power, firingWeapon);
  }
  
  public boolean canUseNonMeleeWeapon(ItemStack item) {
    return (item.getItem() == Items.BOW);
  }
  
  public TagKey<Item> getPreferredWeaponType() {
    return ItemTags.SKELETON_PREFERRED_WEAPONS;
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    reassessWeaponGoal();
  }
  
  public void onEquipItem(EquipmentSlot slot, ItemStack oldStack, ItemStack stack) {
    super.onEquipItem(slot, oldStack, stack);
    if (!level().isClientSide())
      reassessWeaponGoal(); 
  }
  
  public boolean isShaking() {
    return isFullyFrozen();
  }
  
  public boolean wantsToPickUp(ServerLevel level, ItemStack itemStack) {
    if (itemStack.is(ItemTags.SPEARS))
      return false; 
    return super.wantsToPickUp(level, itemStack);
  }
}
