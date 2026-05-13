package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.FallingBlockEntity;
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
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class ScaffoldingBlock extends Block implements SimpleWaterloggedBlock {
  public static final MapCodec<ScaffoldingBlock> CODEC = simpleCodec(ScaffoldingBlock::new);
  
  private static final int TICK_DELAY = 1;
  
  public MapCodec<ScaffoldingBlock> codec() {
    return CODEC;
  }
  
  private static final VoxelShape SHAPE_STABLE = Shapes.or(
      Block.column(16.0D, 14.0D, 16.0D), 
      Shapes.rotateHorizontal(Block.box(0.0D, 0.0D, 0.0D, 2.0D, 16.0D, 2.0D)).values().stream().reduce(Shapes.empty(), Shapes::or));
  
  private static final VoxelShape SHAPE_UNSTABLE_BOTTOM = Block.column(16.0D, 0.0D, 2.0D);
  
  private static final VoxelShape SHAPE_UNSTABLE = Shapes.or(SHAPE_STABLE, SHAPE_UNSTABLE_BOTTOM, 

      
      Shapes.rotateHorizontal(Block.boxZ(16.0D, 0.0D, 2.0D, 0.0D, 2.0D)).values().stream().reduce(Shapes.empty(), Shapes::or));
  
  private static final VoxelShape SHAPE_BELOW_BLOCK = Shapes.block().move(0.0D, -1.0D, 0.0D).optimize();
  
  public static final int STABILITY_MAX_DISTANCE = 7;
  
  public static final IntegerProperty DISTANCE = BlockStateProperties.STABILITY_DISTANCE;
  
  public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
  
  public static final BooleanProperty BOTTOM = BlockStateProperties.BOTTOM;
  
  protected ScaffoldingBlock(BlockBehaviour.Properties properties) {
    super(properties);
    registerDefaultState(this.stateDefinition.any().setValue(DISTANCE, Integer.valueOf(7)).setValue(WATERLOGGED, Boolean.valueOf(false)).setValue(BOTTOM, Boolean.valueOf(false)));
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(DISTANCE, WATERLOGGED, BOTTOM);
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    if (!context.isHoldingItem(state.getBlock().asItem()))
      return (Boolean)state.getValue(BOTTOM) ? SHAPE_UNSTABLE : SHAPE_STABLE; 
    return Shapes.block();
  }
  
  protected VoxelShape getInteractionShape(BlockState state, BlockGetter level, BlockPos pos) {
    return Shapes.block();
  }
  
  protected boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
    return context.getItemInHand().is(asItem());
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    BlockPos pos = context.getClickedPos();
    Level level = context.getLevel();
    int distance = getDistance(level, pos);
    return defaultBlockState()
      .setValue(WATERLOGGED, Boolean.valueOf(level.getFluidState(pos).is(Fluids.WATER)))
      .setValue(DISTANCE, Integer.valueOf(distance))
      .setValue(BOTTOM, Boolean.valueOf(isBottom(level, pos, distance)));
  }
  
  protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
    if (!level.isClientSide())
      level.scheduleTick(pos, this, 1); 
  }
  
  protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
    if ((Boolean)state.getValue(WATERLOGGED))
      ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level)); 
    if (!level.isClientSide())
      ticks.scheduleTick(pos, this, 1); 
    return state;
  }
  
  protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
    int distance = getDistance(level, pos);
    BlockState newState = state.setValue(DISTANCE, Integer.valueOf(distance))
      .setValue(BOTTOM, Boolean.valueOf(isBottom(level, pos, distance)));
    if ((Integer)newState.getValue(DISTANCE) == 7) {
      if ((Integer)state.getValue(DISTANCE) == 7) {
        FallingBlockEntity.fall(level, pos, newState);
      } else {
        level.destroyBlock(pos, true);
      } 
    } else if (state != newState) {
      level.setBlock(pos, newState, 3);
    } 
  }
  
  protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
    return (getDistance(level, pos) < 7);
  }
  
  protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    if (context.isPlacement())
      return Shapes.empty(); 
    if (!context.isAbove(Shapes.block(), pos, true) || context.isDescending()) {
      if ((Integer)state.getValue(DISTANCE) != 0 && (Boolean)state.getValue(BOTTOM) && context.isAbove(SHAPE_BELOW_BLOCK, pos, true))
        return SHAPE_UNSTABLE_BOTTOM; 
      return Shapes.empty();
    } 
    return SHAPE_STABLE;
  }
  
  protected FluidState getFluidState(BlockState state) {
    if ((Boolean)state.getValue(WATERLOGGED))
      return Fluids.WATER.getSource(false); 
    return super.getFluidState(state);
  }
  
  private boolean isBottom(BlockGetter level, BlockPos pos, int distance) {
    return (distance > 0 && !level.getBlockState(pos.below()).is(this));
  }
  
  public static int getDistance(BlockGetter level, BlockPos pos) {
    BlockPos.MutableBlockPos relativePos = pos.mutable().move(Direction.DOWN);
    BlockState belowState = level.getBlockState(relativePos);
    int distance = 7;
    if (belowState.is(Blocks.SCAFFOLDING)) {
      distance = (Integer)belowState.getValue(DISTANCE);
    } else if (belowState.isFaceSturdy(level, relativePos, Direction.UP)) {
      return 0;
    } 
    for (Direction direction : (Iterable<Direction>)Direction.Plane.HORIZONTAL) {
      BlockState relativeState = level.getBlockState(relativePos.setWithOffset(pos, direction));
      if (!relativeState.is(Blocks.SCAFFOLDING))
        continue; 
      distance = Math.min(distance, (Integer)relativeState.getValue(DISTANCE) + 1);
      if (distance == 1)
        break; 
    } 
    return distance;
  }
}
