package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public abstract class BaseRailBlock extends Block implements SimpleWaterloggedBlock {
  public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
  
  private static final VoxelShape SHAPE_FLAT = Block.column(16.0D, 0.0D, 2.0D);
  
  private static final VoxelShape SHAPE_SLOPE = Block.column(16.0D, 0.0D, 8.0D);
  
  private final boolean isStraight;
  
  public static boolean isRail(Level level, BlockPos pos) {
    return isRail(level.getBlockState(pos));
  }
  
  public static boolean isRail(BlockState state) {
    return (state.is(BlockTags.RAILS) && state.getBlock() instanceof BaseRailBlock);
  }
  
  protected BaseRailBlock(boolean isStraight, BlockBehaviour.Properties properties) {
    super(properties);
    this.isStraight = isStraight;
  }
  
  protected abstract MapCodec<? extends BaseRailBlock> codec();
  
  public boolean isStraight() {
    return this.isStraight;
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return ((RailShape)state.getValue(getShapeProperty())).isSlope() ? SHAPE_SLOPE : SHAPE_FLAT;
  }
  
  protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
    return canSupportRigidBlock(level, pos.below());
  }
  
  protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
    if (oldState.is(state.getBlock()))
      return; 
    updateState(state, level, pos, movedByPiston);
  }
  
  protected BlockState updateState(BlockState state, Level level, BlockPos pos, boolean movedByPiston) {
    state = updateDir(level, pos, state, true);
    if (this.isStraight)
      level.neighborChanged(state, pos, this, null, movedByPiston); 
    return state;
  }
  
  protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, Orientation orientation, boolean movedByPiston) {
    if (level.isClientSide() || !level.getBlockState(pos).is(this))
      return; 
    RailShape shape = (RailShape)state.getValue(getShapeProperty());
    if (shouldBeRemoved(pos, level, shape)) {
      dropResources(state, level, pos);
      level.removeBlock(pos, movedByPiston);
    } else {
      updateState(state, level, pos, block);
    } 
  }
  
  private static boolean shouldBeRemoved(BlockPos pos, Level level, RailShape shape) {
    if (!canSupportRigidBlock(level, pos.below()))
      return true; 
    switch (shape) {
      case ASCENDING_EAST:
        return !canSupportRigidBlock(level, pos.east());
      case ASCENDING_WEST:
        return !canSupportRigidBlock(level, pos.west());
      case ASCENDING_NORTH:
        return !canSupportRigidBlock(level, pos.north());
      case ASCENDING_SOUTH:
        return !canSupportRigidBlock(level, pos.south());
      default:
        break;
    } 
    return false;
  }
  
  protected void updateState(BlockState state, Level level, BlockPos pos, Block block) {}
  
  protected BlockState updateDir(Level level, BlockPos pos, BlockState state, boolean first) {
    if (level.isClientSide())
      return state; 
    RailShape current = (RailShape)state.getValue(getShapeProperty());
    return new RailState(level, pos, state).place(level.hasNeighborSignal(pos), first, current).getState();
  }
  
  protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
    if (movedByPiston)
      return; 
    if (((RailShape)state.getValue(getShapeProperty())).isSlope())
      level.updateNeighborsAt(pos.above(), this); 
    if (this.isStraight) {
      level.updateNeighborsAt(pos, this);
      level.updateNeighborsAt(pos.below(), this);
    } 
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    FluidState replacedFluidState = context.getLevel().getFluidState(context.getClickedPos());
    boolean isWaterSource = replacedFluidState.is(Fluids.WATER);
    BlockState state = defaultBlockState();
    Direction direction = context.getHorizontalDirection();
    boolean isEastWest = (direction == Direction.EAST || direction == Direction.WEST);
    return state.setValue(getShapeProperty(), isEastWest ? RailShape.EAST_WEST : RailShape.NORTH_SOUTH).setValue(WATERLOGGED, Boolean.valueOf(isWaterSource));
  }
  
  public abstract Property<RailShape> getShapeProperty();
  
  protected RailShape rotate(RailShape shape, Rotation rotation) {
    switch (rotation) {
      case CLOCKWISE_180:
        switch (shape) {
          default:
            throw new MatchException(null, null);
          case NORTH_SOUTH:
          
          case EAST_WEST:
          
          case ASCENDING_EAST:
          
          case ASCENDING_WEST:
          
          case ASCENDING_NORTH:
          
          case ASCENDING_SOUTH:
          
          case SOUTH_EAST:
          
          case SOUTH_WEST:
          
          case NORTH_WEST:
          
          case NORTH_EAST:
            break;
        } 
      case COUNTERCLOCKWISE_90:
        switch (shape) {
          default:
            throw new MatchException(null, null);
          case NORTH_SOUTH:
          
          case EAST_WEST:
          
          case ASCENDING_EAST:
          
          case ASCENDING_WEST:
          
          case ASCENDING_NORTH:
          
          case ASCENDING_SOUTH:
          
          case SOUTH_EAST:
          
          case SOUTH_WEST:
          
          case NORTH_WEST:
          
          case NORTH_EAST:
            break;
        } 
      case CLOCKWISE_90:
        switch (shape) {
          default:
            throw new MatchException(null, null);
          case NORTH_SOUTH:
          
          case EAST_WEST:
          
          case ASCENDING_EAST:
          
          case ASCENDING_WEST:
          
          case ASCENDING_NORTH:
          
          case ASCENDING_SOUTH:
          
          case SOUTH_EAST:
          
          case SOUTH_WEST:
          
          case NORTH_WEST:
          
          case NORTH_EAST:
            break;
        } 
      default:
        break;
    } 
    return shape;
  }
  
  protected RailShape mirror(RailShape shape, Mirror mirror) {
    switch (mirror) {
      case LEFT_RIGHT:
        switch (shape) {
          case ASCENDING_NORTH:
          
          case ASCENDING_SOUTH:
          
          case SOUTH_EAST:
          
          case SOUTH_WEST:
          
          case NORTH_WEST:
          
          case NORTH_EAST:
          
        } 
      case FRONT_BACK:
        switch (shape) {
          case ASCENDING_EAST:
          
          case ASCENDING_WEST:
          
          case SOUTH_EAST:
          
          case SOUTH_WEST:
          
          case NORTH_WEST:
          
          case NORTH_EAST:
          
        } 
      default:
        break;
    } 
    return shape;
  }
  
  protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
    if ((Boolean)state.getValue(WATERLOGGED))
      ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level)); 
    return super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
  }
  
  protected FluidState getFluidState(BlockState state) {
    if ((Boolean)state.getValue(WATERLOGGED))
      return Fluids.WATER.getSource(false); 
    return super.getFluidState(state);
  }
}
