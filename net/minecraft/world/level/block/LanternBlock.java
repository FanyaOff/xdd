package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class LanternBlock extends Block implements SimpleWaterloggedBlock {
  public static final MapCodec<LanternBlock> CODEC = simpleCodec(LanternBlock::new);
  
  public MapCodec<? extends LanternBlock> codec() {
    return CODEC;
  }
  
  public static final BooleanProperty HANGING = BlockStateProperties.HANGING;
  
  public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
  
  private static final VoxelShape SHAPE_STANDING = Shapes.or(
      Block.column(4.0D, 7.0D, 9.0D), 
      Block.column(6.0D, 0.0D, 7.0D));
  
  private static final VoxelShape SHAPE_HANGING = SHAPE_STANDING.move(0.0D, 0.0625D, 0.0D).optimize();
  
  public LanternBlock(BlockBehaviour.Properties properties) {
    super(properties);
    registerDefaultState(this.stateDefinition.any().setValue(HANGING, Boolean.valueOf(false)).setValue(WATERLOGGED, Boolean.valueOf(false)));
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    FluidState replacedFluidState = context.getLevel().getFluidState(context.getClickedPos());
    for (Direction direction : context.getNearestLookingDirections()) {
      if (direction.getAxis() == Direction.Axis.Y) {
        BlockState state = defaultBlockState().setValue(HANGING, Boolean.valueOf((direction == Direction.UP)));
        if (state.canSurvive(context.getLevel(), context.getClickedPos()))
          return state.setValue(WATERLOGGED, Boolean.valueOf(replacedFluidState.is(Fluids.WATER))); 
      } 
    } 
    return null;
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return (Boolean)state.getValue(HANGING) ? SHAPE_HANGING : SHAPE_STANDING;
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(HANGING, WATERLOGGED);
  }
  
  protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
    Direction direction = getConnectedDirection(state).getOpposite();
    return Block.canSupportCenter(level, pos.relative(direction), direction.getOpposite());
  }
  
  protected static Direction getConnectedDirection(BlockState state) {
    return (Boolean)state.getValue(HANGING) ? Direction.DOWN : Direction.UP;
  }
  
  protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
    if ((Boolean)state.getValue(WATERLOGGED))
      ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level)); 
    if (getConnectedDirection(state).getOpposite() == directionToNeighbour && !state.canSurvive(level, pos))
      return Blocks.AIR.defaultBlockState(); 
    return super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
  }
  
  protected FluidState getFluidState(BlockState state) {
    if ((Boolean)state.getValue(WATERLOGGED))
      return Fluids.WATER.getSource(false); 
    return super.getFluidState(state);
  }
  
  protected boolean isPathfindable(BlockState state, PathComputationType type) {
    return false;
  }
}
