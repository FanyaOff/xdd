package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;

public abstract class FaceAttachedHorizontalDirectionalBlock extends HorizontalDirectionalBlock {
  public static final EnumProperty<AttachFace> FACE = BlockStateProperties.ATTACH_FACE;
  
  protected FaceAttachedHorizontalDirectionalBlock(BlockBehaviour.Properties properties) {
    super(properties);
  }
  
  protected abstract MapCodec<? extends FaceAttachedHorizontalDirectionalBlock> codec();
  
  protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
    return canAttach(level, pos, getConnectedDirection(state).getOpposite());
  }
  
  public static boolean canAttach(LevelReader level, BlockPos pos, Direction direction) {
    BlockPos relative = pos.relative(direction);
    return level.getBlockState(relative).isFaceSturdy(level, relative, direction.getOpposite());
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    for (Direction direction : context.getNearestLookingDirections()) {
      BlockState state;
      if (direction.getAxis() == Direction.Axis.Y) {
        state = defaultBlockState().setValue(FACE, (direction == Direction.UP) ? AttachFace.CEILING : AttachFace.FLOOR).setValue(FACING, context.getHorizontalDirection());
      } else {
        state = defaultBlockState().setValue(FACE, AttachFace.WALL).setValue(FACING, direction.getOpposite());
      } 
      if (state.canSurvive(context.getLevel(), context.getClickedPos()))
        return state; 
    } 
    return null;
  }
  
  protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
    if (getConnectedDirection(state).getOpposite() == directionToNeighbour && !state.canSurvive(level, pos))
      return Blocks.AIR.defaultBlockState(); 
    return super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
  }
  
  protected static Direction getConnectedDirection(BlockState state) {
    switch ((AttachFace)state.getValue(FACE)) {
      case CEILING:
      
      case FLOOR:
      
      default:
        break;
    } 
    return 

      
      (Direction)state.getValue(FACING);
  }
}
