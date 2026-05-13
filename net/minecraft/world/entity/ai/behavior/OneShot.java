package net.minecraft.world.entity.ai.behavior;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.behavior.declarative.Trigger;

public abstract class OneShot<E extends LivingEntity> implements BehaviorControl<E>, Trigger<E> {
  private Behavior.Status status = Behavior.Status.STOPPED;
  
  public final Behavior.Status getStatus() {
    return this.status;
  }
  
  public final boolean tryStart(ServerLevel level, E body, long timestamp) {
    if (trigger(level, body, timestamp)) {
      this.status = Behavior.Status.RUNNING;
      return true;
    } 
    return false;
  }
  
  public final void tickOrStop(ServerLevel level, E body, long timestamp) {
    doStop(level, body, timestamp);
  }
  
  public final void doStop(ServerLevel level, E body, long timestamp) {
    this.status = Behavior.Status.STOPPED;
  }
  
  public String debugString() {
    return getClass().getSimpleName();
  }
}
