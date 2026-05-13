package net.minecraft.world.level;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;

public interface LevelWriter {
  boolean setBlock(BlockPos paramBlockPos, BlockState paramBlockState, int paramInt1, int paramInt2);
  
  default boolean setBlock(BlockPos pos, BlockState blockState, int updateFlags) {
    return setBlock(pos, blockState, updateFlags, 512);
  }
  
  boolean removeBlock(BlockPos paramBlockPos, boolean paramBoolean);
  
  default boolean destroyBlock(BlockPos pos, boolean dropResources) {
    return destroyBlock(pos, dropResources, null);
  }
  
  default boolean destroyBlock(BlockPos pos, boolean dropResources, Entity breaker) {
    return destroyBlock(pos, dropResources, breaker, 512);
  }
  
  boolean destroyBlock(BlockPos paramBlockPos, boolean paramBoolean, Entity paramEntity, int paramInt);
  
  default boolean addFreshEntity(Entity entity) {
    return false;
  }
}
