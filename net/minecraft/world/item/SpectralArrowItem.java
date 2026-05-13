package net.minecraft.world.item;

import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.SpectralArrow;
import net.minecraft.world.level.Level;

public class SpectralArrowItem extends ArrowItem {
  public SpectralArrowItem(Item.Properties properties) {
    super(properties);
  }
  
  public AbstractArrow createArrow(Level level, ItemStack itemStack, LivingEntity owner, ItemStack firedFromWeapon) {
    return new SpectralArrow(level, owner, itemStack.copyWithCount(1), firedFromWeapon);
  }
  
  public Projectile asProjectile(Level level, Position position, ItemStack itemStack, Direction direction) {
    SpectralArrow arrow = new SpectralArrow(level, position.x(), position.y(), position.z(), itemStack.copyWithCount(1), null);
    arrow.pickup = AbstractArrow.Pickup.ALLOWED;
    return arrow;
  }
}
