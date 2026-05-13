package net.minecraft.world.ticks;

import net.minecraft.core.BlockPos;

public interface TickAccess<T> {
  void schedule(ScheduledTick<T> paramScheduledTick);
  
  boolean hasScheduledTick(BlockPos paramBlockPos, T paramT);
  
  int count();
}
