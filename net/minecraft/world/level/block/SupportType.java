package net.minecraft.world.level.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public enum SupportType {
  FULL {
    public boolean isSupporting(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
      return Block.isFaceFull(state.getBlockSupportShape(level, pos), direction);
    }
  },
  CENTER {
    private final VoxelShape CENTER_SUPPORT_SHAPE;
    
    public boolean isSupporting(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
      return !Shapes.joinIsNotEmpty(state.getBlockSupportShape(level, pos).getFaceShape(direction), this.CENTER_SUPPORT_SHAPE, BooleanOp.ONLY_SECOND);
    }
  },
  RIGID {
    private final VoxelShape RIGID_SUPPORT_SHAPE;
    
    public boolean isSupporting(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
      return !Shapes.joinIsNotEmpty(state.getBlockSupportShape(level, pos).getFaceShape(direction), this.RIGID_SUPPORT_SHAPE, BooleanOp.ONLY_SECOND);
    }
  };
  
  public abstract boolean isSupporting(BlockState paramBlockState, BlockGetter paramBlockGetter, BlockPos paramBlockPos, Direction paramDirection);
}
