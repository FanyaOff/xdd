package net.minecraft.world.entity.monster.skeleton;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;

public class Stray extends AbstractSkeleton {
  public Stray(EntityType<? extends Stray> type, Level level) {
    super((EntityType)type, level);
  }
  
  public static boolean checkStraySpawnRules(EntityType<Stray> type, ServerLevelAccessor level, EntitySpawnReason spawnReason, BlockPos pos, RandomSource random) {
    BlockPos checkSkyPos = pos;
    while (true) {
      checkSkyPos = checkSkyPos.above();
      if (!level.getBlockState(checkSkyPos).is(Blocks.POWDER_SNOW))
        return (Monster.checkMonsterSpawnRules(type, level, spawnReason, pos, random) && (
          EntitySpawnReason.isSpawner(spawnReason) || level.canSeeSky(checkSkyPos.below()))); 
    } 
  }
  
  protected SoundEvent getAmbientSound() {
    return SoundEvents.STRAY_AMBIENT;
  }
  
  protected SoundEvent getHurtSound(DamageSource source) {
    return SoundEvents.STRAY_HURT;
  }
  
  protected SoundEvent getDeathSound() {
    return SoundEvents.STRAY_DEATH;
  }
  
  protected SoundEvent getStepSound() {
    return SoundEvents.STRAY_STEP;
  }
  
  protected AbstractArrow getArrow(ItemStack projectile, float power, ItemStack firingWeapon) {
    AbstractArrow arrow = super.getArrow(projectile, power, firingWeapon);
    if (arrow instanceof Arrow) {
      Arrow arrow2 = (Arrow)arrow;
      arrow2.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 600));
    } 
    return arrow;
  }
}
