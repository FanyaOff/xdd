package net.minecraft.world.level;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DiodeBlock;
import net.minecraft.world.level.block.RedStoneWireBlock;
import net.minecraft.world.level.block.state.BlockState;

public interface SignalGetter extends BlockGetter {
  public static final Direction[] DIRECTIONS = Direction.values();
  
  default int getDirectSignal(BlockPos pos, Direction direction) {
    return getBlockState(pos).getDirectSignal(this, pos, direction);
  }
  
  default int getDirectSignalTo(BlockPos pos) {
    int result = 0;
    result = Math.max(result, getDirectSignal(pos.below(), Direction.DOWN));
    if (result >= 15)
      return result; 
    result = Math.max(result, getDirectSignal(pos.above(), Direction.UP));
    if (result >= 15)
      return result; 
    result = Math.max(result, getDirectSignal(pos.north(), Direction.NORTH));
    if (result >= 15)
      return result; 
    result = Math.max(result, getDirectSignal(pos.south(), Direction.SOUTH));
    if (result >= 15)
      return result; 
    result = Math.max(result, getDirectSignal(pos.west(), Direction.WEST));
    if (result >= 15)
      return result; 
    result = Math.max(result, getDirectSignal(pos.east(), Direction.EAST));
    if (result >= 15)
      return result; 
    return result;
  }
  
  default int getControlInputSignal(BlockPos pos, Direction direction, boolean onlyDiodes) {
    BlockState blockState = getBlockState(pos);
    if (onlyDiodes)
      return DiodeBlock.isDiode(blockState) ? getDirectSignal(pos, direction) : 0; 
    if (blockState.is(Blocks.REDSTONE_BLOCK))
      return 15; 
    if (blockState.is(Blocks.REDSTONE_WIRE))
      return (Integer)blockState.getValue(RedStoneWireBlock.POWER); 
    if (blockState.isSignalSource())
      return getDirectSignal(pos, direction); 
    return 0;
  }
  
  default boolean hasSignal(BlockPos pos, Direction direction) {
    return (getSignal(pos, direction) > 0);
  }
  
  default int getSignal(BlockPos pos, Direction direction) {
    BlockState state = getBlockState(pos);
    int signal = state.getSignal(this, pos, direction);
    if (state.isRedstoneConductor(this, pos))
      return Math.max(signal, getDirectSignalTo(pos)); 
    return signal;
  }
  
  default int getBestOwnOrNeighbourSignal(BlockPos pos) {
    BlockState blockState = getBlockState(pos);
    return Math.max(getBestNeighborSignal(pos), blockState.isSignalSource() ? blockState.getOwnSignal(this, pos) : 0);
  }
  
  default boolean hasNeighborSignal(BlockPos blockPos) {
    if (getSignal(blockPos.below(), Direction.DOWN) > 0)
      return true; 
    if (getSignal(blockPos.above(), Direction.UP) > 0)
      return true; 
    if (getSignal(blockPos.north(), Direction.NORTH) > 0)
      return true; 
    if (getSignal(blockPos.south(), Direction.SOUTH) > 0)
      return true; 
    if (getSignal(blockPos.west(), Direction.WEST) > 0)
      return true; 
    return (getSignal(blockPos.east(), Direction.EAST) > 0);
  }
  
  default int getBestNeighborSignal(BlockPos pos) {
    int best = 0;
    for (Direction direction : DIRECTIONS) {
      int signal = getSignal(pos.relative(direction), direction);
      if (signal >= 15)
        return 15; 
      if (signal > best)
        best = signal; 
    } 
    return best;
  }
}
