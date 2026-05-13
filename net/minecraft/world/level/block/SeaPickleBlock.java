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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class SeaPickleBlock extends VegetationBlock implements SimpleWaterloggedBlock, BonemealableBlock {
  public static final MapCodec<SeaPickleBlock> CODEC = simpleCodec(SeaPickleBlock::new);
  
  public static final int MAX_PICKLES = 4;
  
  public MapCodec<SeaPickleBlock> codec() {
    return CODEC;
  }
  
  public static final IntegerProperty PICKLES = BlockStateProperties.PICKLES;
  
  public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
  
  private static final VoxelShape SHAPE_ONE = Block.column(4.0D, 0.0D, 6.0D);
  
  private static final VoxelShape SHAPE_TWO = Block.column(10.0D, 0.0D, 6.0D);
  
  private static final VoxelShape SHAPE_THREE = Block.column(12.0D, 0.0D, 6.0D);
  
  private static final VoxelShape SHAPE_FOUR = Block.column(12.0D, 0.0D, 7.0D);
  
  protected SeaPickleBlock(BlockBehaviour.Properties properties) {
    super(properties);
    registerDefaultState(this.stateDefinition.any().setValue(PICKLES, Integer.valueOf(1)).setValue(WATERLOGGED, Boolean.valueOf(true)));
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    BlockState state = context.getLevel().getBlockState(context.getClickedPos());
    if (state.is(this))
      return state.setValue(PICKLES, Integer.valueOf(Math.min(4, (Integer)state.getValue(PICKLES) + 1))); 
    FluidState replacedFluidState = context.getLevel().getFluidState(context.getClickedPos());
    boolean isWaterSource = replacedFluidState.is(Fluids.WATER);
    return super.getStateForPlacement(context).setValue(WATERLOGGED, Boolean.valueOf(isWaterSource));
  }
  
  public static boolean isDead(BlockState state) {
    return !((Boolean)state.getValue(WATERLOGGED));
  }
  
  protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
    return (!state.getCollisionShape(level, pos).getFaceShape(Direction.UP).isEmpty() || state.isFaceSturdy(level, pos, Direction.UP));
  }
  
  protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
    BlockPos belowPos = pos.below();
    return mayPlaceOn(level.getBlockState(belowPos), level, belowPos);
  }
  
  protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
    if (!state.canSurvive(level, pos))
      return Blocks.AIR.defaultBlockState(); 
    if ((Boolean)state.getValue(WATERLOGGED))
      ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level)); 
    return super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
  }
  
  protected boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
    if (!context.isSecondaryUseActive() && context.getItemInHand().is(asItem()) && (Integer)state.getValue(PICKLES) < 4)
      return true; 
    return super.canBeReplaced(state, context);
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    switch ((Integer)state.getValue(PICKLES)) {
      default:
      
      case 2:
      
      case 3:
      
      case 4:
        break;
    } 
    return 


      
      SHAPE_FOUR;
  }
  
  protected FluidState getFluidState(BlockState state) {
    if ((Boolean)state.getValue(WATERLOGGED))
      return Fluids.WATER.getSource(false); 
    return super.getFluidState(state);
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(PICKLES, WATERLOGGED);
  }
  
  public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
    return (!isDead(state) && level.getBlockState(pos.below()).is(BlockTags.CORAL_BLOCKS));
  }
  
  public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
    return true;
  }
  
  public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
    int span = 5;
    int zSpan = 1;
    int height = 2;
    int count = 0;
    int xStart = pos.getX() - 2;
    int zOffSet = 0;
    for (int x = 0; x < 5; x++) {
      for (int z = 0; z < zSpan; z++) {
        int endY = 2 + pos.getY() - 1;
        for (int startY = endY - 2; startY < endY; startY++) {
          BlockPos position = new BlockPos(xStart + x, startY, pos.getZ() - zOffSet + z);
          if (!position.equals(pos))
            if (random.nextInt(6) == 0 && level.getBlockState(position).is(Blocks.WATER)) {
              BlockState belowState = level.getBlockState(position.below());
              if (belowState.is(BlockTags.CORAL_BLOCKS))
                level.setBlock(position, Blocks.SEA_PICKLE.defaultBlockState().setValue(PICKLES, Integer.valueOf(random.nextInt(4) + 1)), 3); 
            }  
        } 
      } 
      if (count < 2) {
        zSpan += 2;
        zOffSet++;
      } else {
        zSpan -= 2;
        zOffSet--;
      } 
      count++;
    } 
    level.setBlock(pos, state.setValue(PICKLES, Integer.valueOf(4)), 2);
  }
  
  protected boolean isPathfindable(BlockState state, PathComputationType type) {
    return false;
  }
}
