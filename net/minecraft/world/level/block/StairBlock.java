package net.minecraft.world.level.block;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.math.OctahedralGroup;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Map;
import java.util.function.BiFunction;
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
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.properties.StairsShape;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class StairBlock extends Block implements SimpleWaterloggedBlock {
  public static final MapCodec<StairBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group((App)
        BlockState.CODEC.fieldOf("base_state").forGetter(b -> b.baseState), 
        (App)propertiesCodec())
      .apply((Applicative)i, StairBlock::new));
  
  public MapCodec<? extends StairBlock> codec() {
    return CODEC;
  }
  
  public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
  
  public static final EnumProperty<Half> HALF = BlockStateProperties.HALF;
  
  public static final EnumProperty<StairsShape> SHAPE = BlockStateProperties.STAIRS_SHAPE;
  
  public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
  
  private static final VoxelShape SHAPE_OUTER = Shapes.or(
      Block.column(16.0D, 0.0D, 8.0D), 
      Block.box(0.0D, 8.0D, 0.0D, 8.0D, 16.0D, 8.0D));
  
  private static final VoxelShape SHAPE_STRAIGHT = Shapes.or(SHAPE_OUTER, Shapes.rotate(SHAPE_OUTER, OctahedralGroup.BLOCK_ROT_Y_90));
  
  private static final VoxelShape SHAPE_INNER = Shapes.or(SHAPE_STRAIGHT, Shapes.rotate(SHAPE_STRAIGHT, OctahedralGroup.BLOCK_ROT_Y_90));
  
  private static final Map<Direction, VoxelShape> SHAPE_BOTTOM_OUTER = Shapes.rotateHorizontal(SHAPE_OUTER);
  
  private static final Map<Direction, VoxelShape> SHAPE_BOTTOM_STRAIGHT = Shapes.rotateHorizontal(SHAPE_STRAIGHT);
  
  private static final Map<Direction, VoxelShape> SHAPE_BOTTOM_INNER = Shapes.rotateHorizontal(SHAPE_INNER);
  
  private static final Map<Direction, VoxelShape> SHAPE_TOP_OUTER = Shapes.rotateHorizontal(SHAPE_OUTER, OctahedralGroup.INVERT_Y);
  
  private static final Map<Direction, VoxelShape> SHAPE_TOP_STRAIGHT = Shapes.rotateHorizontal(SHAPE_STRAIGHT, OctahedralGroup.INVERT_Y);
  
  private static final Map<Direction, VoxelShape> SHAPE_TOP_INNER = Shapes.rotateHorizontal(SHAPE_INNER, OctahedralGroup.INVERT_Y);
  
  private final Block base;
  
  protected final BlockState baseState;
  
  protected StairBlock(BlockState baseState, BlockBehaviour.Properties properties) {
    super(properties);
    registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(HALF, Half.BOTTOM).setValue(SHAPE, StairsShape.STRAIGHT).setValue(WATERLOGGED, Boolean.valueOf(false)));
    this.base = baseState.getBlock();
    this.baseState = baseState;
  }
  
  protected boolean useShapeForLightOcclusion(BlockState state) {
    return true;
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    boolean isBottom = (state.getValue(HALF) == Half.BOTTOM);
    Direction facing = (Direction)state.getValue(FACING);
    switch ((StairsShape)state.getValue(SHAPE)) {
      default:
        throw new MatchException(null, null);
      case STRAIGHT:
        return (VoxelShape)(isBottom ? SHAPE_BOTTOM_STRAIGHT : SHAPE_TOP_STRAIGHT);
      case INNER_RIGHT:
      case INNER_LEFT:
        return (VoxelShape)(isBottom ? SHAPE_BOTTOM_INNER : SHAPE_TOP_INNER);
      case OUTER_LEFT:
      case OUTER_RIGHT:
        if (isBottom)
          return (VoxelShape)SHAPE_BOTTOM_OUTER; 
        break;
    } 
    switch ((StairsShape)state.getValue(SHAPE)) {
      default:
        throw new MatchException(null, null);
      case STRAIGHT:
      case OUTER_LEFT:
      case INNER_RIGHT:
      
      case INNER_LEFT:
      
      case OUTER_RIGHT:
        break;
    } 
    return SHAPE_TOP_OUTER.get(

        
        facing.getClockWise());
  }
  
  public float getExplosionResistance() {
    return this.base.getExplosionResistance();
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    Direction clickedFace = context.getClickedFace();
    BlockPos pos = context.getClickedPos();
    FluidState replacedFluidState = context.getLevel().getFluidState(pos);
    BlockState state = defaultBlockState()
      .setValue(FACING, context.getHorizontalDirection())
      .setValue(HALF, (clickedFace == Direction.DOWN || (clickedFace != Direction.UP && (context.getClickLocation()).y - (double)pos.getY() > 0.5D)) ? Half.TOP : Half.BOTTOM)
      .setValue(WATERLOGGED, Boolean.valueOf(replacedFluidState.is(Fluids.WATER)));
    return state.setValue(SHAPE, getStairsShape(state, context.getLevel(), pos));
  }
  
  protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
    if ((Boolean)state.getValue(WATERLOGGED))
      ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level)); 
    if (directionToNeighbour.getAxis().isHorizontal())
      return state.setValue(SHAPE, getStairsShape(state, level, pos)); 
    return super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
  }
  
  private static StairsShape getStairsShape(BlockState state, BlockGetter level, BlockPos pos) {
    Direction facing = (Direction)state.getValue(FACING);
    BlockState behindState = level.getBlockState(pos.relative(facing));
    if (isStairs(behindState) && state.getValue(HALF) == behindState.getValue(HALF)) {
      Direction behindFacing = (Direction)behindState.getValue(FACING);
      if (behindFacing.getAxis() != ((Direction)state.getValue(FACING)).getAxis() && canTakeShape(state, level, pos, behindFacing.getOpposite())) {
        if (behindFacing == facing.getCounterClockWise())
          return StairsShape.OUTER_LEFT; 
        return StairsShape.OUTER_RIGHT;
      } 
    } 
    BlockState frontState = level.getBlockState(pos.relative(facing.getOpposite()));
    if (isStairs(frontState) && state.getValue(HALF) == frontState.getValue(HALF)) {
      Direction frontFacing = (Direction)frontState.getValue(FACING);
      if (frontFacing.getAxis() != ((Direction)state.getValue(FACING)).getAxis() && canTakeShape(state, level, pos, frontFacing)) {
        if (frontFacing == facing.getCounterClockWise())
          return StairsShape.INNER_LEFT; 
        return StairsShape.INNER_RIGHT;
      } 
    } 
    return StairsShape.STRAIGHT;
  }
  
  private static boolean canTakeShape(BlockState state, BlockGetter level, BlockPos pos, Direction neighbour) {
    BlockState neighborState = level.getBlockState(pos.relative(neighbour));
    return (!isStairs(neighborState) || neighborState.getValue(FACING) != state.getValue(FACING) || neighborState.getValue(HALF) != state.getValue(HALF));
  }
  
  public static boolean isStairs(BlockState state) {
    return state.getBlock() instanceof StairBlock;
  }
  
  protected BlockState rotate(BlockState state, Rotation rotation) {
    return state.setValue(FACING, rotation.rotate((Direction)state.getValue(FACING)));
  }
  
  protected BlockState mirror(BlockState state, Mirror mirror) {
    Direction direction = (Direction)state.getValue(FACING);
    StairsShape shape = (StairsShape)state.getValue(SHAPE);
    switch (mirror) {
      case LEFT_RIGHT:
        if (direction.getAxis() == Direction.Axis.Z) {
          switch (shape) {
            case INNER_LEFT:
              return state.rotate(Rotation.CLOCKWISE_180).setValue(SHAPE, StairsShape.INNER_RIGHT);
            case INNER_RIGHT:
              return state.rotate(Rotation.CLOCKWISE_180).setValue(SHAPE, StairsShape.INNER_LEFT);
            case OUTER_LEFT:
              return state.rotate(Rotation.CLOCKWISE_180).setValue(SHAPE, StairsShape.OUTER_RIGHT);
            case OUTER_RIGHT:
              return state.rotate(Rotation.CLOCKWISE_180).setValue(SHAPE, StairsShape.OUTER_LEFT);
          } 
          return state.rotate(Rotation.CLOCKWISE_180);
        } 
        break;
      case FRONT_BACK:
        if (direction.getAxis() == Direction.Axis.X)
          switch (shape) {
            case INNER_LEFT:
              return state.rotate(Rotation.CLOCKWISE_180).setValue(SHAPE, StairsShape.INNER_LEFT);
            case INNER_RIGHT:
              return state.rotate(Rotation.CLOCKWISE_180).setValue(SHAPE, StairsShape.INNER_RIGHT);
            case OUTER_LEFT:
              return state.rotate(Rotation.CLOCKWISE_180).setValue(SHAPE, StairsShape.OUTER_RIGHT);
            case OUTER_RIGHT:
              return state.rotate(Rotation.CLOCKWISE_180).setValue(SHAPE, StairsShape.OUTER_LEFT);
            case STRAIGHT:
              return state.rotate(Rotation.CLOCKWISE_180);
          }  
        break;
    } 
    return super.mirror(state, mirror);
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(FACING, HALF, SHAPE, WATERLOGGED);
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
