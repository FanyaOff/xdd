package net.minecraft.world.level.redstone;

import com.google.common.collect.Sets;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RedStoneWireBlock;
import net.minecraft.world.level.block.state.BlockState;

public class DefaultRedstoneWireEvaluator extends RedstoneWireEvaluator {
  public DefaultRedstoneWireEvaluator(RedStoneWireBlock wireBlock) {
    super(wireBlock);
  }
  
  public void updatePowerStrength(Level level, BlockPos pos, BlockState state, Orientation orientation, boolean skipShapeUpdates) {
    int targetStrength = calculateTargetStrength(level, pos);
    if ((Integer)state.getValue(RedStoneWireBlock.POWER) != targetStrength) {
      if (level.getBlockState(pos) == state)
        level.setBlock(pos, state.setValue(RedStoneWireBlock.POWER, Integer.valueOf(targetStrength)), 2); 
      Set<BlockPos> toUpdate = Sets.newHashSet();
      toUpdate.add(pos);
      for (Direction direction : Direction.values())
        toUpdate.add(pos.relative(direction)); 
      for (BlockPos blockPos : toUpdate)
        level.updateNeighborsAt(blockPos, this.wireBlock); 
    } 
  }
  
  private int calculateTargetStrength(Level level, BlockPos pos) {
    int blockSignal = getBlockSignal(level, pos);
    if (blockSignal == 15)
      return blockSignal; 
    return Math.max(blockSignal, getIncomingWireSignal(level, pos));
  }
}
