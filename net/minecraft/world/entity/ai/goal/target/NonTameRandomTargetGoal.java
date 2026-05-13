package net.minecraft.world.entity.ai.goal.target;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;

public class NonTameRandomTargetGoal<T extends LivingEntity> extends NearestAttackableTargetGoal<T> {
  private final TamableAnimal tamableMob;
  
  public NonTameRandomTargetGoal(TamableAnimal mob, Class<T> targetType, boolean mustSee, TargetingConditions.Selector subselector) {
    super(mob, targetType, 10, mustSee, false, subselector);
    this.tamableMob = mob;
  }
  
  public boolean canUse() {
    return (!this.tamableMob.isTame() && super.canUse());
  }
  
  public boolean canContinueToUse() {
    if (this.targetConditions != null)
      return this.targetConditions.test(getServerLevel(this.mob), this.mob, this.target); 
    return super.canContinueToUse();
  }
}
