package net.minecraft.world.ticks;

import net.minecraft.core.BlockPos;

public class BlackholeTickAccess {
  private static final TickContainerAccess<Object> CONTAINER_BLACKHOLE = new TickContainerAccess<>() {
      public void schedule(ScheduledTick<Object> tick) {}
      
      public boolean hasScheduledTick(BlockPos pos, Object type) {
        return false;
      }
      
      public int count() {
        return 0;
      }
    };
  
  private static final LevelTickAccess<Object> LEVEL_BLACKHOLE = new LevelTickAccess<>() {
      public void schedule(ScheduledTick<Object> tick) {}
      
      public boolean hasScheduledTick(BlockPos pos, Object type) {
        return false;
      }
      
      public boolean willTickThisTick(BlockPos pos, Object type) {
        return false;
      }
      
      public int count() {
        return 0;
      }
    };
  
  public static <T> TickContainerAccess<T> emptyContainer() {
    return (TickContainerAccess<T>)CONTAINER_BLACKHOLE;
  }
  
  public static <T> LevelTickAccess<T> emptyLevelList() {
    return (LevelTickAccess<T>)LEVEL_BLACKHOLE;
  }
}
