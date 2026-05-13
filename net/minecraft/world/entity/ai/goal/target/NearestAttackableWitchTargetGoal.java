package net.minecraft.world.entity.ai.goal.target;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.raid.Raider;

public class NearestAttackableWitchTargetGoal<T extends LivingEntity> extends NearestAttackableTargetGoal<T> {
  private boolean canAttack;
  
  public NearestAttackableWitchTargetGoal(Raider raider, Class<T> targetType, int randomInterval, boolean mustSee, boolean mustReach, TargetingConditions.Selector subselector) {
    super(raider, targetType, randomInterval, mustSee, mustReach, subselector);
    this.canAttack = true;
  }
  
  public void setCanAttack(boolean canAttack) {
    this.canAttack = canAttack;
  }
  
  public boolean canUse() {
    return (this.canAttack && super.canUse());
  }
}
