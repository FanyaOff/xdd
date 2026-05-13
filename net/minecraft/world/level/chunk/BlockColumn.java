package net.minecraft.world.level.chunk;

import net.minecraft.world.level.block.state.BlockState;

public interface BlockColumn {
  BlockState getBlock(int paramInt);
  
  void setBlock(int paramInt, BlockState paramBlockState);
}
