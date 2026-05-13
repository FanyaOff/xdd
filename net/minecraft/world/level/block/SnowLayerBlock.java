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
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class SnowLayerBlock extends Block {
  public static final MapCodec<SnowLayerBlock> CODEC = simpleCodec(SnowLayerBlock::new);
  
  public static final int MAX_HEIGHT = 8;
  
  public MapCodec<SnowLayerBlock> codec() {
    return CODEC;
  }
  
  public static final IntegerProperty LAYERS = BlockStateProperties.LAYERS;
  
  private static final VoxelShape[] SHAPES = Block.boxes(8, height -> Block.column(16.0D, 0.0D, (double)(height * 2)));
  
  public static final int HEIGHT_IMPASSABLE = 5;
  
  protected SnowLayerBlock(BlockBehaviour.Properties properties) {
    super(properties);
    registerDefaultState(this.stateDefinition.any().setValue(LAYERS, Integer.valueOf(1)));
  }
  
  protected boolean isPathfindable(BlockState state, PathComputationType type) {
    if (type == PathComputationType.LAND)
      return ((Integer)state.getValue(LAYERS) < 5); 
    return false;
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return SHAPES[(Integer)state.getValue(LAYERS)];
  }
  
  protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return SHAPES[(Integer)state.getValue(LAYERS) - 1];
  }
  
  protected VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) {
    return SHAPES[(Integer)state.getValue(LAYERS)];
  }
  
  protected VoxelShape getVisualShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return SHAPES[(Integer)state.getValue(LAYERS)];
  }
  
  protected boolean useShapeForLightOcclusion(BlockState state) {
    return true;
  }
  
  protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
    return ((Integer)state.getValue(LAYERS) == 8) ? 0.2F : 1.0F;
  }
  
  protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
    BlockState belowState = level.getBlockState(pos.below());
    if (belowState.is(BlockTags.CANNOT_SUPPORT_SNOW_LAYER))
      return false; 
    if (belowState.is(BlockTags.SUPPORT_OVERRIDE_SNOW_LAYER))
      return true; 
    return (Block.isFaceFull(belowState.getCollisionShape(level, pos.below()), Direction.UP) || (belowState.is(this) && (Integer)belowState.getValue(LAYERS) == 8));
  }
  
  protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
    if (!state.canSurvive(level, pos))
      return Blocks.AIR.defaultBlockState(); 
    return super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
  }
  
  protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
    if (level.getBrightness(LightLayer.BLOCK, pos) > 11) {
      dropResources(state, level, pos);
      level.removeBlock(pos, false);
    } 
  }
  
  protected boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
    int layers = (Integer)state.getValue(LAYERS);
    if (context.getItemInHand().is(asItem()) && layers < 8) {
      if (context.replacingClickedOnBlock())
        return (context.getClickedFace() == Direction.UP); 
      return true;
    } 
    return (layers == 1);
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    BlockState state = context.getLevel().getBlockState(context.getClickedPos());
    if (state.is(this)) {
      int layers = (Integer)state.getValue(LAYERS);
      return state.setValue(LAYERS, Integer.valueOf(Math.min(8, layers + 1)));
    } 
    return super.getStateForPlacement(context);
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(LAYERS);
  }
}
