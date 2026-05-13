package net.minecraft.world.level;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.ticks.LevelTickAccess;
import net.minecraft.world.ticks.ScheduledTick;
import net.minecraft.world.ticks.TickPriority;

public interface ScheduledTickAccess {
  <T> ScheduledTick<T> createTick(BlockPos paramBlockPos, T paramT, int paramInt, TickPriority paramTickPriority);
  
  <T> ScheduledTick<T> createTick(BlockPos paramBlockPos, T paramT, int paramInt);
  
  LevelTickAccess<Block> getBlockTicks();
  
  default void scheduleTick(BlockPos pos, Block type, int tickDelay, TickPriority priority) {
    getBlockTicks().schedule(createTick(pos, type, tickDelay, priority));
  }
  
  default void scheduleTick(BlockPos pos, Block type, int tickDelay) {
    getBlockTicks().schedule(createTick(pos, type, tickDelay));
  }
  
  LevelTickAccess<Fluid> getFluidTicks();
  
  default void scheduleTick(BlockPos pos, Fluid type, int tickDelay, TickPriority priority) {
    getFluidTicks().schedule(createTick(pos, type, tickDelay, priority));
  }
  
  default void scheduleTick(BlockPos pos, Fluid type, int tickDelay) {
    getFluidTicks().schedule(createTick(pos, type, tickDelay));
  }
}
