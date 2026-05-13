package net.minecraft.world.ticks;

import java.util.function.Function;
import net.minecraft.core.BlockPos;

public class WorldGenTickAccess<T> implements LevelTickAccess<T> {
  private final Function<BlockPos, TickContainerAccess<T>> containerGetter;
  
  public WorldGenTickAccess(Function<BlockPos, TickContainerAccess<T>> containerGetter) {
    this.containerGetter = containerGetter;
  }
  
  public boolean hasScheduledTick(BlockPos pos, T type) {
    return this.containerGetter.apply(pos).hasScheduledTick(pos, type);
  }
  
  public void schedule(ScheduledTick<T> tick) {
    this.containerGetter.apply(tick.pos()).schedule(tick);
  }
  
  public boolean willTickThisTick(BlockPos pos, T type) {
    return false;
  }
  
  public int count() {
    return 0;
  }
}
