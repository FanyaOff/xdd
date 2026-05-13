package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class LeafLitterBlock extends VegetationBlock implements SegmentableBlock {
  public static final MapCodec<LeafLitterBlock> CODEC = simpleCodec(LeafLitterBlock::new);
  
  public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
  
  private final Function<BlockState, VoxelShape> shapes;
  
  public LeafLitterBlock(BlockBehaviour.Properties properties) {
    super(properties);
    registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(getSegmentAmountProperty(), Integer.valueOf(1)));
    this.shapes = makeShapes();
  }
  
  private Function<BlockState, VoxelShape> makeShapes() {
    return getShapeForEachState(getShapeCalculator(FACING, getSegmentAmountProperty()));
  }
  
  protected MapCodec<LeafLitterBlock> codec() {
    return CODEC;
  }
  
  public BlockState rotate(BlockState state, Rotation rotation) {
    return state.setValue(FACING, rotation.rotate((Direction)state.getValue(FACING)));
  }
  
  public BlockState mirror(BlockState state, Mirror mirror) {
    return state.rotate(mirror.getRotation((Direction)state.getValue(FACING)));
  }
  
  public boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
    if (canBeReplaced(state, context, getSegmentAmountProperty()))
      return true; 
    return super.canBeReplaced(state, context);
  }
  
  protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
    BlockPos belowPos = pos.below();
    return level.getBlockState(belowPos).isFaceSturdy(level, belowPos, Direction.UP);
  }
  
  public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return this.shapes.apply(state);
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    return getStateForPlacement(context, this, getSegmentAmountProperty(), FACING);
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(FACING, getSegmentAmountProperty());
  }
}
