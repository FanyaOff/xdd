package net.minecraft.world.entity.ai.goal;

import java.util.EnumSet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Creeper;

public class SwellGoal extends Goal {
  private final Creeper creeper;
  
  private LivingEntity target;
  
  public SwellGoal(Creeper creeper) {
    this.creeper = creeper;
    setFlags(EnumSet.of(Goal.Flag.MOVE));
  }
  
  public boolean canUse() {
    LivingEntity target = this.creeper.getTarget();
    return (this.creeper.getSwellDir() > 0 || (target != null && !target.isDeadOrDying() && this.creeper.distanceToSqr(target) < 9.0D));
  }
  
  public void start() {
    this.creeper.getNavigation().stop();
    this.target = this.creeper.getTarget();
  }
  
  public void stop() {
    this.target = null;
  }
  
  public boolean requiresUpdateEveryTick() {
    return true;
  }
  
  public void tick() {
    if (this.target == null || this.target.isDeadOrDying()) {
      this.creeper.setSwellDir(-1);
      return;
    } 
    if (this.creeper.distanceToSqr(this.target) > 49.0D) {
      this.creeper.setSwellDir(-1);
      return;
    } 
    if (!this.creeper.getSensing().hasLineOfSight(this.target)) {
      this.creeper.setSwellDir(-1);
      return;
    } 
    this.creeper.setSwellDir(1);
  }
}
