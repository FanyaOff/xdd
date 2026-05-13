package net.minecraft.world.entity.projectile.throwableitemprojectile;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class ThrownExperienceBottle extends ThrowableItemProjectile {
  public ThrownExperienceBottle(EntityType<? extends ThrownExperienceBottle> type, Level level) {
    super((EntityType)type, level);
  }
  
  public ThrownExperienceBottle(Level level, LivingEntity mob, ItemStack itemStack) {
    super(EntityTypes.EXPERIENCE_BOTTLE, mob, level, itemStack);
  }
  
  public ThrownExperienceBottle(Level level, double x, double y, double z, ItemStack itemStack) {
    super(EntityTypes.EXPERIENCE_BOTTLE, x, y, z, level, itemStack);
  }
  
  protected Item getDefaultItem() {
    return Items.EXPERIENCE_BOTTLE;
  }
  
  protected double getDefaultGravity() {
    return 0.07D;
  }
  
  protected void onHit(HitResult hitResult) {
    super.onHit(hitResult);
    Level level = level();
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      serverLevel.levelEvent(2002, blockPosition(), -13083194);
      int xpCount = 3 + this.random.nextInt(5) + this.random.nextInt(5);
      if (hitResult instanceof BlockHitResult) {
        BlockHitResult blockHitResult = (BlockHitResult)hitResult;
        Vec3 blockNormalHit = blockHitResult.getDirection().getUnitVec3();
        ExperienceOrb.awardWithDirection(serverLevel, hitResult.getLocation(), blockNormalHit, xpCount);
      } else {
        ExperienceOrb.awardWithDirection(serverLevel, hitResult.getLocation(), getDeltaMovement().scale(-1.0D), xpCount);
      } 
      discard();
    } 
  }
}
