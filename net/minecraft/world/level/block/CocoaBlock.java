package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.IntStream;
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
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class CocoaBlock extends HorizontalDirectionalBlock implements BonemealableBlock {
  public static final MapCodec<CocoaBlock> CODEC = simpleCodec(CocoaBlock::new);
  
  public static final int MAX_AGE = 2;
  
  public MapCodec<CocoaBlock> codec() {
    return CODEC;
  }
  
  public static final IntegerProperty AGE = BlockStateProperties.AGE_2;
  
  private static final List<Map<Direction, VoxelShape>> SHAPES = IntStream.rangeClosed(0, 2).mapToObj(i -> 
      Shapes.rotateHorizontal(Block.column((double)(4 + i * 2), (double)(7 - i * 2), 12.0D).move(0.0D, 0.0D, (double)(i - 5) / 16.0D).optimize()))
    .toList();
  
  public CocoaBlock(BlockBehaviour.Properties properties) {
    super(properties);
    registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(AGE, Integer.valueOf(0)));
  }
  
  protected boolean isRandomlyTicking(BlockState state) {
    return ((Integer)state.getValue(AGE) < 2);
  }
  
  protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
    if (level.getRandom().nextInt(5) == 0) {
      int age = (Integer)state.getValue(AGE);
      if (age < 2)
        level.setBlock(pos, state.setValue(AGE, Integer.valueOf(age + 1)), 2); 
    } 
  }
  
  protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
    BlockState relativeState = level.getBlockState(pos.relative((Direction)state.getValue(FACING)));
    return relativeState.is(BlockTags.SUPPORTS_COCOA);
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return (VoxelShape)SHAPES.get(((Integer)state.getValue(AGE)).intValue()).get(state.getValue(FACING));
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    BlockState state = defaultBlockState();
    LevelReader level = context.getLevel();
    BlockPos pos = context.getClickedPos();
    for (Direction direction : context.getNearestLookingDirections()) {
      if (direction.getAxis().isHorizontal()) {
        state = state.setValue(FACING, direction);
        if (state.canSurvive(level, pos))
          return state; 
      } 
    } 
    return null;
  }
  
  protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
    if (directionToNeighbour == state.getValue(FACING) && !state.canSurvive(level, pos))
      return Blocks.AIR.defaultBlockState(); 
    return super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
  }
  
  public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
    return ((Integer)state.getValue(AGE) < 2);
  }
  
  public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
    return true;
  }
  
  public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
    level.setBlock(pos, state.setValue(AGE, Integer.valueOf((Integer)state.getValue(AGE) + 1)), 2);
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(FACING, AGE);
  }
  
  protected boolean isPathfindable(BlockState state, PathComputationType type) {
    return false;
  }
}
