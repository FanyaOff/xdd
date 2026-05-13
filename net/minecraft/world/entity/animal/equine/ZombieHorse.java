package net.minecraft.world.entity.animal.equine;

import java.util.Objects;
import java.util.function.DoubleSupplier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.entity.EntityAttachments;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

public class ZombieHorse extends AbstractHorse {
  private static final float SPEED_FACTOR = 42.16F;
  
  private static final double BASE_JUMP_STRENGTH = 0.5D;
  
  private static final double PER_RANDOM_JUMP_STRENGTH = 0.06666666666666667D;
  
  private static final double BASE_SPEED = 9.0D;
  
  private static final double PER_RANDOM_SPEED = 1.0D;
  
  private static final EntityDimensions BABY_DIMENSIONS = EntityTypes.ZOMBIE_HORSE.getDimensions()
    .withAttachments(EntityAttachments.builder()
      .attach(EntityAttachment.PASSENGER, 0.0F, EntityTypes.ZOMBIE_HORSE.getHeight() - 0.25F, 0.0F))
    
    .scale(0.7F);
  
  public ZombieHorse(EntityType<? extends ZombieHorse> type, Level level) {
    super((EntityType)type, level);
  }
  
  public static AttributeSupplier.Builder createAttributes() {
    return createBaseHorseAttributes()
      .add(Attributes.MAX_HEALTH, 25.0D);
  }
  
  public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
    setPersistenceRequired();
    return super.interact(player, hand, location);
  }
  
  public boolean removeWhenFarAway(double distSqr) {
    return true;
  }
  
  public boolean isMobControlled() {
    return getFirstPassenger() instanceof net.minecraft.world.entity.Mob;
  }
  
  protected void randomizeAttributes(RandomSource random) {
    Objects.requireNonNull(random);
    getAttribute(Attributes.JUMP_STRENGTH).setBaseValue(generateZombieHorseJumpStrength(random::nextDouble));
    Objects.requireNonNull(random);
    getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(generateZombieHorseSpeed(random::nextDouble));
  }
  
  private static double generateZombieHorseJumpStrength(DoubleSupplier probabilityProvider) {
    return 0.5D + probabilityProvider.getAsDouble() * 0.06666666666666667D + probabilityProvider.getAsDouble() * 0.06666666666666667D + probabilityProvider.getAsDouble() * 0.06666666666666667D;
  }
  
  private static double generateZombieHorseSpeed(DoubleSupplier probabilityProvider) {
    return (9.0D + probabilityProvider.getAsDouble() * 1.0D + probabilityProvider.getAsDouble() * 1.0D + probabilityProvider.getAsDouble() * 1.0D) / 42.15999984741211D;
  }
  
  protected SoundEvent getAmbientSound() {
    return SoundEvents.ZOMBIE_HORSE_AMBIENT;
  }
  
  protected SoundEvent getDeathSound() {
    return SoundEvents.ZOMBIE_HORSE_DEATH;
  }
  
  protected SoundEvent getHurtSound(DamageSource source) {
    return SoundEvents.ZOMBIE_HORSE_HURT;
  }
  
  protected SoundEvent getAngrySound() {
    return SoundEvents.ZOMBIE_HORSE_ANGRY;
  }
  
  protected SoundEvent getEatingSound() {
    return SoundEvents.ZOMBIE_HORSE_EAT;
  }
  
  public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
    return EntityTypes.ZOMBIE_HORSE.create(level, EntitySpawnReason.BREEDING);
  }
  
  public boolean canFallInLove() {
    return false;
  }
  
  protected void addBehaviourGoals() {
    this.goalSelector.addGoal(0, new FloatGoal(this));
    this.goalSelector.addGoal(3, new TemptGoal(this, 1.25D, i -> i.is(ItemTags.ZOMBIE_HORSE_FOOD), false));
  }
  
  public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason, SpawnGroupData groupData) {
    if (spawnReason == EntitySpawnReason.NATURAL) {
      Zombie zombie = EntityTypes.ZOMBIE.create(level(), EntitySpawnReason.JOCKEY);
      if (zombie != null) {
        zombie.snapTo(getX(), getY(), getZ(), getYRot(), 0.0F);
        zombie.finalizeSpawn(level, difficulty, spawnReason, null);
        zombie.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SPEAR));
        zombie.startRiding(this, false, false);
      } 
    } 
    return super.finalizeSpawn(level, difficulty, spawnReason, groupData);
  }
  
  public InteractionResult mobInteract(Player player, InteractionHand hand) {
    boolean shouldOpenInventory = (!isBaby() && isTamed() && player.isSecondaryUseActive());
    if (isVehicle() || shouldOpenInventory)
      return super.mobInteract(player, hand); 
    ItemStack itemStack = player.getItemInHand(hand);
    if (!itemStack.isEmpty()) {
      if (isFood(itemStack))
        return fedFood(player, itemStack); 
      if (!isTamed()) {
        makeMad();
        return InteractionResult.SUCCESS;
      } 
    } 
    return super.mobInteract(player, hand);
  }
  
  public boolean canUseSlot(EquipmentSlot slot) {
    return true;
  }
  
  public boolean canBeLeashed() {
    return (isTamed() || !isMobControlled());
  }
  
  public boolean isFood(ItemStack itemStack) {
    return itemStack.is(ItemTags.ZOMBIE_HORSE_FOOD);
  }
  
  protected EquipmentSlot sunProtectionSlot() {
    return EquipmentSlot.BODY;
  }
  
  public Vec3[] getQuadLeashOffsets() {
    return Leashable.createQuadLeashOffsets(this, 0.04D, 0.41D, 0.18D, 0.73D);
  }
  
  public EntityDimensions getDefaultDimensions(Pose pose) {
    return isBaby() ? BABY_DIMENSIONS : super.getDefaultDimensions(pose);
  }
  
  public float chargeSpeedModifier() {
    return 1.4F;
  }
  
  public boolean canAgeUp() {
    return false;
  }
}
