package net.minecraft.world.entity.boss.enderdragon.phases;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;

public abstract class AbstractDragonSittingPhase extends AbstractDragonPhaseInstance {
  public AbstractDragonSittingPhase(EnderDragon dragon) {
    super(dragon);
  }
  
  public boolean isSitting() {
    return true;
  }
  
  public float onHurt(DamageSource source, float damage) {
    if (source.getDirectEntity() instanceof net.minecraft.world.entity.projectile.arrow.AbstractArrow || source.getDirectEntity() instanceof net.minecraft.world.entity.projectile.hurtingprojectile.windcharge.WindCharge) {
      source.getDirectEntity().igniteForSeconds(1.0F);
      return 0.0F;
    } 
    return super.onHurt(source, damage);
  }
}
