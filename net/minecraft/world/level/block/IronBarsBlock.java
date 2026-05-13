package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class IronBarsBlock extends CrossCollisionBlock {
  public static final MapCodec<IronBarsBlock> CODEC = simpleCodec(IronBarsBlock::new);
  
  public MapCodec<? extends IronBarsBlock> codec() {
    return CODEC;
  }
  
  protected IronBarsBlock(BlockBehaviour.Properties properties) {
    super(2.0F, 16.0F, 2.0F, 16.0F, 16.0F, properties);
    registerDefaultState(this.stateDefinition.any().setValue(NORTH, Boolean.valueOf(false)).setValue(EAST, Boolean.valueOf(false)).setValue(SOUTH, Boolean.valueOf(false)).setValue(WEST, Boolean.valueOf(false)).setValue(WATERLOGGED, Boolean.valueOf(false)));
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    BlockGetter level = context.getLevel();
    BlockPos pos = context.getClickedPos();
    FluidState replacedFluidState = context.getLevel().getFluidState(context.getClickedPos());
    BlockPos north = pos.north();
    BlockPos south = pos.south();
    BlockPos west = pos.west();
    BlockPos east = pos.east();
    BlockState northState = level.getBlockState(north);
    BlockState southState = level.getBlockState(south);
    BlockState westState = level.getBlockState(west);
    BlockState eastState = level.getBlockState(east);
    return defaultBlockState()
      .setValue(NORTH, Boolean.valueOf(attachsTo(northState, northState.isFaceSturdy(level, north, Direction.SOUTH))))
      .setValue(SOUTH, Boolean.valueOf(attachsTo(southState, southState.isFaceSturdy(level, south, Direction.NORTH))))
      .setValue(WEST, Boolean.valueOf(attachsTo(westState, westState.isFaceSturdy(level, west, Direction.EAST))))
      .setValue(EAST, Boolean.valueOf(attachsTo(eastState, eastState.isFaceSturdy(level, east, Direction.WEST))))
      .setValue(WATERLOGGED, Boolean.valueOf(replacedFluidState.is(Fluids.WATER)));
  }
  
  protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
    if ((Boolean)state.getValue(WATERLOGGED))
      ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level)); 
    if (directionToNeighbour.getAxis().isHorizontal())
      return state.setValue(PROPERTY_BY_DIRECTION.get(directionToNeighbour), Boolean.valueOf(attachsTo(neighbourState, neighbourState.isFaceSturdy(level, neighbourPos, directionToNeighbour.getOpposite())))); 
    return super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
  }
  
  protected VoxelShape getVisualShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return Shapes.empty();
  }
  
  protected boolean skipRendering(BlockState state, BlockState neighborState, Direction direction) {
    if (neighborState.is(this) || (neighborState.is(BlockTags.BARS) && state.is(BlockTags.BARS) && neighborState.hasProperty(PROPERTY_BY_DIRECTION.get(direction.getOpposite())))) {
      if (!direction.getAxis().isHorizontal())
        return true; 
      if ((Boolean)state.getValue(PROPERTY_BY_DIRECTION.get(direction)) && (Boolean)neighborState.getValue(PROPERTY_BY_DIRECTION.get(direction.getOpposite())))
        return true; 
    } 
    return super.skipRendering(state, neighborState, direction);
  }
  
  public final boolean attachsTo(BlockState state, boolean faceSolid) {
    return ((!isExceptionForConnection(state) && faceSolid) || state.getBlock() instanceof IronBarsBlock || state.is(BlockTags.WALLS));
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(NORTH, EAST, WEST, SOUTH, WATERLOGGED);
  }
}
