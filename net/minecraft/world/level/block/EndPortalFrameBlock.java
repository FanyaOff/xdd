package net.minecraft.world.level.block;

import com.google.common.base.Predicates;
import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.pattern.BlockInWorld;
import net.minecraft.world.level.block.state.pattern.BlockPattern;
import net.minecraft.world.level.block.state.pattern.BlockPatternBuilder;
import net.minecraft.world.level.block.state.predicate.BlockStatePredicate;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class EndPortalFrameBlock extends Block {
  public static final MapCodec<EndPortalFrameBlock> CODEC = simpleCodec(EndPortalFrameBlock::new);
  
  public MapCodec<EndPortalFrameBlock> codec() {
    return CODEC;
  }
  
  public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
  
  public static final BooleanProperty HAS_EYE = BlockStateProperties.EYE;
  
  private static final VoxelShape SHAPE_EMPTY = Block.column(16.0D, 0.0D, 13.0D);
  
  private static final VoxelShape SHAPE_FULL = Shapes.or(SHAPE_EMPTY, 
      
      Block.column(8.0D, 13.0D, 16.0D));
  
  private static BlockPattern portalShape;
  
  public EndPortalFrameBlock(BlockBehaviour.Properties properties) {
    super(properties);
    registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(HAS_EYE, Boolean.valueOf(false)));
  }
  
  protected boolean useShapeForLightOcclusion(BlockState state) {
    return true;
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return (Boolean)state.getValue(HAS_EYE) ? SHAPE_FULL : SHAPE_EMPTY;
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite()).setValue(HAS_EYE, Boolean.valueOf(false));
  }
  
  protected boolean hasAnalogOutputSignal(BlockState state) {
    return true;
  }
  
  protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
    if ((Boolean)state.getValue(HAS_EYE))
      return 15; 
    return 0;
  }
  
  protected BlockState rotate(BlockState state, Rotation rotation) {
    return state.setValue(FACING, rotation.rotate((Direction)state.getValue(FACING)));
  }
  
  protected BlockState mirror(BlockState state, Mirror mirror) {
    return state.rotate(mirror.getRotation((Direction)state.getValue(FACING)));
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(FACING, HAS_EYE);
  }
  
  public static BlockPattern getOrCreatePortalShape() {
    if (portalShape == null)
      portalShape = BlockPatternBuilder.start().aisle("?vvv?", ">???<", ">???<", ">???<", "?^^^?").where('?', BlockInWorld.hasState(BlockStatePredicate.ANY)).where('^', BlockInWorld.hasState(BlockStatePredicate.forBlock(Blocks.END_PORTAL_FRAME).where((Property<Comparable>)HAS_EYE, (Predicate)Predicates.equalTo(Boolean.valueOf(true))).where(FACING, (Predicate)Predicates.equalTo(Direction.SOUTH)))).where('>', BlockInWorld.hasState(BlockStatePredicate.forBlock(Blocks.END_PORTAL_FRAME).where((Property<Comparable>)HAS_EYE, (Predicate)Predicates.equalTo(Boolean.valueOf(true))).where(FACING, (Predicate)Predicates.equalTo(Direction.WEST)))).where('v', BlockInWorld.hasState(BlockStatePredicate.forBlock(Blocks.END_PORTAL_FRAME).where((Property<Comparable>)HAS_EYE, (Predicate)Predicates.equalTo(Boolean.valueOf(true))).where(FACING, (Predicate)Predicates.equalTo(Direction.NORTH)))).where('<', BlockInWorld.hasState(BlockStatePredicate.forBlock(Blocks.END_PORTAL_FRAME).where((Property<Comparable>)HAS_EYE, (Predicate)Predicates.equalTo(Boolean.valueOf(true))).where(FACING, (Predicate)Predicates.equalTo(Direction.EAST)))).build(); 
    return portalShape;
  }
  
  protected boolean isPathfindable(BlockState state, PathComputationType type) {
    return false;
  }
}
