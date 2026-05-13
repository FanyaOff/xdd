package net.minecraft.world.entity.ai.goal;

import java.util.List;
import net.minecraft.world.entity.animal.Animal;

public class FollowParentGoal extends Goal {
  public static final int HORIZONTAL_SCAN_RANGE = 8;
  
  public static final int VERTICAL_SCAN_RANGE = 4;
  
  public static final int DONT_FOLLOW_IF_CLOSER_THAN = 3;
  
  private final Animal animal;
  
  private Animal parent;
  
  private final double speedModifier;
  
  private int timeToRecalcPath;
  
  public FollowParentGoal(Animal animal, double speedModifier) {
    this.animal = animal;
    this.speedModifier = speedModifier;
  }
  
  public boolean canUse() {
    if (this.animal.getAge() >= 0)
      return false; 
    List<? extends Animal> parents = this.animal.level().getEntitiesOfClass((Class)this.animal.getClass(), this.animal.getBoundingBox().inflate(8.0D, 4.0D, 8.0D));
    Animal closest = null;
    double closestDistSqr = Double.MAX_VALUE;
    for (Animal parent : parents) {
      if (parent.getAge() < 0)
        continue; 
      double distSqr = this.animal.distanceToSqr(parent);
      if (distSqr > closestDistSqr)
        continue; 
      closestDistSqr = distSqr;
      closest = parent;
    } 
    if (closest == null)
      return false; 
    if (closestDistSqr < 9.0D)
      return false; 
    this.parent = closest;
    return true;
  }
  
  public boolean canContinueToUse() {
    if (this.animal.getAge() >= 0)
      return false; 
    if (!this.parent.isAlive())
      return false; 
    double distSqr = this.animal.distanceToSqr(this.parent);
    if (distSqr < 9.0D || distSqr > 256.0D)
      return false; 
    return true;
  }
  
  public void start() {
    this.timeToRecalcPath = 0;
  }
  
  public void stop() {
    this.parent = null;
  }
  
  public void tick() {
    if (--this.timeToRecalcPath > 0)
      return; 
    this.timeToRecalcPath = adjustedTickDelay(10);
    this.animal.getNavigation().moveTo(this.parent, this.speedModifier);
  }
}
