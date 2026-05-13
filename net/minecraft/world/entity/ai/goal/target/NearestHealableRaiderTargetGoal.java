package net.minecraft.world.entity.ai.goal.target;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.raid.Raider;

public class NearestHealableRaiderTargetGoal<T extends LivingEntity> extends NearestAttackableTargetGoal<T> {
  private static final int DEFAULT_COOLDOWN = 200;
  
  private int cooldown;
  
  public NearestHealableRaiderTargetGoal(Raider raider, Class<T> targetType, boolean mustSee, TargetingConditions.Selector subselector) {
    super(raider, targetType, 500, mustSee, false, subselector);
    this.cooldown = 0;
  }
  
  public int getCooldown() {
    return this.cooldown;
  }
  
  public void decrementCooldown() {
    this.cooldown--;
  }
  
  public boolean canUse() {
    if (this.cooldown > 0 || !this.mob.getRandom().nextBoolean())
      return false; 
    if (!((Raider)this.mob).hasActiveRaid())
      return false; 
    findTarget();
    return (this.target != null);
  }
  
  public void start() {
    this.cooldown = reducedTickDelay(200);
    super.start();
  }
}
