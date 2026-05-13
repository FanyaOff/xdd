package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.pathfinder.PathComputationType;

public class ChorusPlantBlock extends PipeBlock {
  public static final MapCodec<ChorusPlantBlock> CODEC = simpleCodec(ChorusPlantBlock::new);
  
  public MapCodec<ChorusPlantBlock> codec() {
    return CODEC;
  }
  
  protected ChorusPlantBlock(BlockBehaviour.Properties properties) {
    super(10.0F, properties);
    registerDefaultState(this.stateDefinition.any().setValue(NORTH, Boolean.valueOf(false)).setValue(EAST, Boolean.valueOf(false)).setValue(SOUTH, Boolean.valueOf(false)).setValue(WEST, Boolean.valueOf(false)).setValue(UP, Boolean.valueOf(false)).setValue(DOWN, Boolean.valueOf(false)));
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    return getStateWithConnections(context.getLevel(), context.getClickedPos(), defaultBlockState());
  }
  
  public static BlockState getStateWithConnections(BlockGetter level, BlockPos pos, BlockState defaultState) {
    BlockState down = level.getBlockState(pos.below());
    BlockState up = level.getBlockState(pos.above());
    BlockState north = level.getBlockState(pos.north());
    BlockState east = level.getBlockState(pos.east());
    BlockState south = level.getBlockState(pos.south());
    BlockState west = level.getBlockState(pos.west());
    Block block = defaultState.getBlock();
    return 
      defaultState.trySetValue(DOWN, Boolean.valueOf((down.is(block) || down.is(Blocks.CHORUS_FLOWER) || down.is(BlockTags.SUPPORTS_CHORUS_PLANT))))
      .trySetValue(UP, Boolean.valueOf((up.is(block) || up.is(Blocks.CHORUS_FLOWER))))
      .trySetValue(NORTH, Boolean.valueOf((north.is(block) || north.is(Blocks.CHORUS_FLOWER))))
      .trySetValue(EAST, Boolean.valueOf((east.is(block) || east.is(Blocks.CHORUS_FLOWER))))
      .trySetValue(SOUTH, Boolean.valueOf((south.is(block) || south.is(Blocks.CHORUS_FLOWER))))
      .trySetValue(WEST, Boolean.valueOf((west.is(block) || west.is(Blocks.CHORUS_FLOWER))));
  }
  
  protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
    if (!state.canSurvive(level, pos)) {
      ticks.scheduleTick(pos, this, 1);
      return super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
    } 
    boolean connect = (neighbourState.is(this) || neighbourState.is(Blocks.CHORUS_FLOWER) || (directionToNeighbour == Direction.DOWN && neighbourState.is(BlockTags.SUPPORTS_CHORUS_PLANT)));
    return state.setValue(PROPERTY_BY_DIRECTION.get(directionToNeighbour), Boolean.valueOf(connect));
  }
  
  protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
    if (!state.canSurvive(level, pos))
      level.destroyBlock(pos, true); 
  }
  
  protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
    BlockState belowState = level.getBlockState(pos.below());
    boolean blockAboveOrBelow = (!level.getBlockState(pos.above()).isAir() && !belowState.isAir());
    for (Direction direction : (Iterable<Direction>)Direction.Plane.HORIZONTAL) {
      BlockPos neighborPos = pos.relative(direction);
      BlockState neighborState = level.getBlockState(neighborPos);
      if (neighborState.is(this)) {
        if (blockAboveOrBelow)
          return false; 
        BlockState below = level.getBlockState(neighborPos.below());
        if (below.is(this) || below.is(BlockTags.SUPPORTS_CHORUS_PLANT))
          return true; 
      } 
    } 
    return (belowState.is(this) || belowState.is(BlockTags.SUPPORTS_CHORUS_PLANT));
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(NORTH, EAST, SOUTH, WEST, UP, DOWN);
  }
  
  protected boolean isPathfindable(BlockState state, PathComputationType type) {
    return false;
  }
}
