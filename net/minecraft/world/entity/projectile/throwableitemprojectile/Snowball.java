package net.minecraft.world.entity.projectile.throwableitemprojectile;

import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

public class Snowball extends ThrowableItemProjectile {
  public Snowball(EntityType<? extends Snowball> type, Level level) {
    super((EntityType)type, level);
  }
  
  public Snowball(Level level, LivingEntity mob, ItemStack itemStack) {
    super(EntityTypes.SNOWBALL, mob, level, itemStack);
  }
  
  public Snowball(Level level, double x, double y, double z, ItemStack itemStack) {
    super(EntityTypes.SNOWBALL, x, y, z, level, itemStack);
  }
  
  protected Item getDefaultItem() {
    return Items.SNOWBALL;
  }
  
  private ParticleOptions getParticle() {
    ItemStack item = getItem();
    return item.isEmpty() ? ParticleTypes.ITEM_SNOWBALL : new ItemParticleOption(ParticleTypes.ITEM, ItemStackTemplate.fromNonEmptyStack(item));
  }
  
  public void handleEntityEvent(byte id) {
    if (id == 3) {
      ParticleOptions particle = getParticle();
      for (int i = 0; i < 8; i++)
        level().addParticle(particle, getX(), getY(), getZ(), 0.0D, 0.0D, 0.0D); 
    } 
  }
  
  protected void onHitEntity(EntityHitResult hitResult) {
    super.onHitEntity(hitResult);
    Entity entity = hitResult.getEntity();
    int damage = (entity instanceof net.minecraft.world.entity.monster.Blaze) ? 3 : 0;
    entity.hurt(damageSources().thrown(this, getOwner()), (float)damage);
  }
  
  protected void onHit(HitResult hitResult) {
    super.onHit(hitResult);
    if (!level().isClientSide()) {
      level().broadcastEntityEvent(this, (byte)3);
      discard();
    } 
  }
}
