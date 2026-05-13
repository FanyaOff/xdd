package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.redstone.ExperimentalRedstoneUtils;
import net.minecraft.world.level.redstone.Orientation;

public class ObserverBlock extends DirectionalBlock {
  public static final MapCodec<ObserverBlock> CODEC = simpleCodec(ObserverBlock::new);
  
  public MapCodec<ObserverBlock> codec() {
    return CODEC;
  }
  
  public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
  
  public ObserverBlock(BlockBehaviour.Properties properties) {
    super(properties);
    registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.SOUTH).setValue(POWERED, Boolean.valueOf(false)));
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(FACING, POWERED);
  }
  
  protected BlockState rotate(BlockState state, Rotation rotation) {
    return state.setValue(FACING, rotation.rotate((Direction)state.getValue(FACING)));
  }
  
  protected BlockState mirror(BlockState state, Mirror mirror) {
    return state.rotate(mirror.getRotation((Direction)state.getValue(FACING)));
  }
  
  protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
    if ((Boolean)state.getValue(POWERED)) {
      level.setBlock(pos, state.setValue(POWERED, Boolean.valueOf(false)), 2);
    } else {
      level.setBlock(pos, state.setValue(POWERED, Boolean.valueOf(true)), 2);
      level.scheduleTick(pos, this, 2);
    } 
    updateNeighborsInFront(level, pos, state);
  }
  
  protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
    if (state.getValue(FACING) == directionToNeighbour && !((Boolean)state.getValue(POWERED)))
      startSignal(level, ticks, pos); 
    return super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
  }
  
  private void startSignal(LevelReader level, ScheduledTickAccess ticks, BlockPos pos) {
    if (!level.isClientSide() && !ticks.getBlockTicks().hasScheduledTick(pos, this))
      ticks.scheduleTick(pos, this, 2); 
  }
  
  protected void updateNeighborsInFront(Level level, BlockPos pos, BlockState state) {
    Direction direction = (Direction)state.getValue(FACING);
    BlockPos oppositePos = pos.relative(direction.getOpposite());
    Orientation orientation = ExperimentalRedstoneUtils.initialOrientation(level, direction.getOpposite(), null);
    level.neighborChanged(oppositePos, this, orientation);
    level.updateNeighborsAtExceptFromFacing(oppositePos, this, direction, orientation);
  }
  
  protected boolean isSignalSource(BlockState state) {
    return true;
  }
  
  protected int ownSignal(BlockState state, BlockGetter level, BlockPos pos) {
    return (Boolean)state.getValue(POWERED) ? 15 : 0;
  }
  
  protected int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
    return state.getSignal(level, pos, direction);
  }
  
  protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
    return (state.getValue(FACING) == direction) ? ownSignal(state, level, pos) : 0;
  }
  
  protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
    if (state.is(oldState.getBlock()))
      return; 
    if (!level.isClientSide() && (Boolean)state.getValue(POWERED) && !level.getBlockTicks().hasScheduledTick(pos, this)) {
      BlockState newState = state.setValue(POWERED, Boolean.valueOf(false));
      level.setBlock(pos, newState, 18);
      updateNeighborsInFront(level, pos, newState);
    } 
  }
  
  protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
    if ((Boolean)state.getValue(POWERED) && level.getBlockTicks().hasScheduledTick(pos, this))
      updateNeighborsInFront(level, pos, state.setValue(POWERED, Boolean.valueOf(false))); 
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    return defaultBlockState().setValue(FACING, context.getNearestLookingDirection().getOpposite().getOpposite());
  }
}
