package net.minecraft.world.entity.monster.skeleton;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.pathfinder.PathType;

public class WitherSkeleton extends AbstractSkeleton {
  public WitherSkeleton(EntityType<? extends WitherSkeleton> type, Level level) {
    super((EntityType)type, level);
    setPathfindingMalus(PathType.LAVA, 8.0F);
  }
  
  protected void registerGoals() {
    this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, AbstractPiglin.class, true));
    super.registerGoals();
  }
  
  protected SoundEvent getAmbientSound() {
    return SoundEvents.WITHER_SKELETON_AMBIENT;
  }
  
  protected SoundEvent getHurtSound(DamageSource source) {
    return SoundEvents.WITHER_SKELETON_HURT;
  }
  
  protected SoundEvent getDeathSound() {
    return SoundEvents.WITHER_SKELETON_DEATH;
  }
  
  protected SoundEvent getStepSound() {
    return SoundEvents.WITHER_SKELETON_STEP;
  }
  
  public TagKey<Item> getPreferredWeaponType() {
    return null;
  }
  
  public boolean canHoldItem(ItemStack itemStack) {
    return (!itemStack.is(ItemTags.WITHER_SKELETON_DISLIKED_WEAPONS) && super.canHoldItem(itemStack));
  }
  
  protected void populateDefaultEquipmentSlots(RandomSource random, DifficultyInstance difficulty) {
    setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.STONE_SWORD));
  }
  
  protected void populateDefaultEquipmentEnchantments(ServerLevelAccessor level, RandomSource random, DifficultyInstance localDifficulty) {}
  
  public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason, SpawnGroupData groupData) {
    SpawnGroupData spawnGroupData = super.finalizeSpawn(level, difficulty, spawnReason, groupData);
    getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(4.0D);
    reassessWeaponGoal();
    return spawnGroupData;
  }
  
  public boolean doHurtTarget(ServerLevel level, Entity target) {
    if (!super.doHurtTarget(level, target))
      return false; 
    if (target instanceof LivingEntity) {
      LivingEntity livingEntity = (LivingEntity)target;
      livingEntity.addEffect(new MobEffectInstance(MobEffects.WITHER, 200), this);
    } 
    return true;
  }
  
  protected AbstractArrow getArrow(ItemStack projectile, float power, ItemStack firingWeapon) {
    AbstractArrow arrow = super.getArrow(projectile, power, firingWeapon);
    arrow.igniteForSeconds(100.0F);
    return arrow;
  }
  
  public boolean canBeAffected(MobEffectInstance newEffect) {
    if (newEffect.is(MobEffects.WITHER))
      return false; 
    return super.canBeAffected(newEffect);
  }
}
