package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class SlabBlock extends Block implements SimpleWaterloggedBlock {
  public static final MapCodec<SlabBlock> CODEC = simpleCodec(SlabBlock::new);
  
  public MapCodec<? extends SlabBlock> codec() {
    return CODEC;
  }
  
  public static final EnumProperty<SlabType> TYPE = BlockStateProperties.SLAB_TYPE;
  
  public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
  
  private static final VoxelShape SHAPE_BOTTOM = Block.column(16.0D, 0.0D, 8.0D);
  
  private static final VoxelShape SHAPE_TOP = Block.column(16.0D, 8.0D, 16.0D);
  
  public SlabBlock(BlockBehaviour.Properties properties) {
    super(properties);
    registerDefaultState(defaultBlockState().setValue(TYPE, SlabType.BOTTOM).setValue(WATERLOGGED, Boolean.valueOf(false)));
  }
  
  protected boolean useShapeForLightOcclusion(BlockState state) {
    return (state.getValue(TYPE) != SlabType.DOUBLE);
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(TYPE, WATERLOGGED);
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    switch ((SlabType)state.getValue(TYPE)) {
      default:
        throw new MatchException(null, null);
      case TOP:
      
      case BOTTOM:
      
      case DOUBLE:
        break;
    } 
    return 

      
      Shapes.block();
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    BlockPos pos = context.getClickedPos();
    BlockState replacedBlockState = context.getLevel().getBlockState(pos);
    if (replacedBlockState.is(this))
      return replacedBlockState.setValue(TYPE, SlabType.DOUBLE).setValue(WATERLOGGED, Boolean.valueOf(false)); 
    FluidState replacedFluidState = context.getLevel().getFluidState(pos);
    BlockState result = defaultBlockState().setValue(TYPE, SlabType.BOTTOM).setValue(WATERLOGGED, Boolean.valueOf(replacedFluidState.is(Fluids.WATER)));
    Direction clickedFace = context.getClickedFace();
    if (clickedFace == Direction.DOWN || (clickedFace != Direction.UP && (context.getClickLocation()).y - (double)pos.getY() > 0.5D))
      return result.setValue(TYPE, SlabType.TOP); 
    return result;
  }
  
  protected boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
    ItemStack itemStack = context.getItemInHand();
    SlabType type = (SlabType)state.getValue(TYPE);
    if (type == SlabType.DOUBLE || !itemStack.is(asItem()))
      return false; 
    if (context.replacingClickedOnBlock()) {
      boolean above = ((context.getClickLocation()).y - (double)context.getClickedPos().getY() > 0.5D);
      Direction clickedFace = context.getClickedFace();
      if (type == SlabType.BOTTOM)
        return (clickedFace == Direction.UP || (above && clickedFace.getAxis().isHorizontal())); 
      return (clickedFace == Direction.DOWN || (!above && clickedFace.getAxis().isHorizontal()));
    } 
    return true;
  }
  
  protected FluidState getFluidState(BlockState state) {
    if ((Boolean)state.getValue(WATERLOGGED))
      return Fluids.WATER.getSource(false); 
    return super.getFluidState(state);
  }
  
  public boolean placeLiquid(LevelAccessor level, BlockPos pos, BlockState state, FluidState fluidState) {
    if (state.getValue(TYPE) != SlabType.DOUBLE)
      return SimpleWaterloggedBlock.super.placeLiquid(level, pos, state, fluidState); 
    return false;
  }
  
  public boolean canPlaceLiquid(LivingEntity user, BlockGetter level, BlockPos pos, BlockState state, Fluid type) {
    if (state.getValue(TYPE) != SlabType.DOUBLE)
      return SimpleWaterloggedBlock.super.canPlaceLiquid(user, level, pos, state, type); 
    return false;
  }
  
  protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
    if ((Boolean)state.getValue(WATERLOGGED))
      ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level)); 
    return super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
  }
  
  protected boolean isPathfindable(BlockState state, PathComputationType type) {
    switch (type) {
      case LAND:
      
      case WATER:
      
      case AIR:
      
      default:
        break;
    } 
    return 


      
      false;
  }
}
