package net.minecraft.world.entity;

import java.util.function.Consumer;

public class AnimationState {
  private static final int STOPPED = -2147483648;
  
  private int startTick = Integer.MIN_VALUE;
  
  public void start(int tickCount) {
    this.startTick = tickCount;
  }
  
  public void startIfStopped(int tickCount) {
    if (!isStarted())
      start(tickCount); 
  }
  
  public void animateWhen(boolean condition, int tickCount) {
    if (condition) {
      startIfStopped(tickCount);
    } else {
      stop();
    } 
  }
  
  public void stop() {
    this.startTick = Integer.MIN_VALUE;
  }
  
  public void ifStarted(Consumer<AnimationState> timer) {
    if (isStarted())
      timer.accept(this); 
  }
  
  public void fastForward(int ticks, float timeScale) {
    if (!isStarted())
      return; 
    this.startTick -= (int)((float)ticks * timeScale);
  }
  
  public long getTimeInMillis(float ageInTicks) {
    float timeInTicks = ageInTicks - (float)this.startTick;
    return (long)(timeInTicks * 50.0F);
  }
  
  public boolean isStarted() {
    return (this.startTick != Integer.MIN_VALUE);
  }
  
  public void copyFrom(AnimationState state) {
    this.startTick = state.startTick;
  }
}
