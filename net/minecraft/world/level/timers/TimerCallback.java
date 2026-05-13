package net.minecraft.world.level.timers;

import com.mojang.serialization.MapCodec;

public interface TimerCallback<T> {
  void handle(T paramT, TimerQueue<T> paramTimerQueue, long paramLong);
  
  MapCodec<? extends TimerCallback<T>> codec();
}
