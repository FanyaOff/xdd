package net.minecraft.world.entity.ai.goal;

import java.util.EnumSet;

public class WrappedGoal extends Goal {
  private final Goal goal;
  
  private final int priority;
  
  private boolean isRunning;
  
  public WrappedGoal(int priority, Goal goal) {
    this.priority = priority;
    this.goal = goal;
  }
  
  public boolean canBeReplacedBy(WrappedGoal goal) {
    return (isInterruptable() && goal.getPriority() < getPriority());
  }
  
  public boolean canUse() {
    return this.goal.canUse();
  }
  
  public boolean canContinueToUse() {
    return this.goal.canContinueToUse();
  }
  
  public boolean isInterruptable() {
    return this.goal.isInterruptable();
  }
  
  public void start() {
    if (this.isRunning)
      return; 
    this.isRunning = true;
    this.goal.start();
  }
  
  public void stop() {
    if (!this.isRunning)
      return; 
    this.isRunning = false;
    this.goal.stop();
  }
  
  public boolean requiresUpdateEveryTick() {
    return this.goal.requiresUpdateEveryTick();
  }
  
  protected int adjustedTickDelay(int ticks) {
    return this.goal.adjustedTickDelay(ticks);
  }
  
  public void tick() {
    this.goal.tick();
  }
  
  public void setFlags(EnumSet<Goal.Flag> requiredControlFlags) {
    this.goal.setFlags(requiredControlFlags);
  }
  
  public EnumSet<Goal.Flag> getFlags() {
    return this.goal.getFlags();
  }
  
  public boolean isRunning() {
    return this.isRunning;
  }
  
  public int getPriority() {
    return this.priority;
  }
  
  public Goal getGoal() {
    return this.goal;
  }
  
  public boolean equals(Object o) {
    if (this == o)
      return true; 
    if (o == null || getClass() != o.getClass())
      return false; 
    return this.goal.equals(((WrappedGoal)o).goal);
  }
  
  public int hashCode() {
    return this.goal.hashCode();
  }
}
