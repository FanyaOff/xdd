package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class TallSeagrassBlock extends DoublePlantBlock implements LiquidBlockContainer {
  public static final MapCodec<TallSeagrassBlock> CODEC = simpleCodec(TallSeagrassBlock::new);
  
  public MapCodec<TallSeagrassBlock> codec() {
    return CODEC;
  }
  
  public static final EnumProperty<DoubleBlockHalf> HALF = DoublePlantBlock.HALF;
  
  private static final VoxelShape SHAPE = Block.column(12.0D, 0.0D, 16.0D);
  
  public TallSeagrassBlock(BlockBehaviour.Properties properties) {
    super(properties);
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return SHAPE;
  }
  
  protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
    return (state.isFaceSturdy(level, pos, Direction.UP) && !state.is(BlockTags.CANNOT_SUPPORT_SEAGRASS));
  }
  
  protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
    return new ItemStack(Blocks.SEAGRASS);
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    BlockState state = super.getStateForPlacement(context);
    if (state != null) {
      FluidState fluidState = context.getLevel().getFluidState(context.getClickedPos().above());
      if (fluidState.is(FluidTags.WATER) && fluidState.isFull())
        return state; 
    } 
    return null;
  }
  
  protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
    if (state.getValue(HALF) == DoubleBlockHalf.UPPER) {
      BlockState belowState = level.getBlockState(pos.below());
      return (belowState.is(this) && belowState.getValue(HALF) == DoubleBlockHalf.LOWER);
    } 
    FluidState fluidState = level.getFluidState(pos);
    return (super.canSurvive(state, level, pos) && fluidState.is(FluidTags.WATER) && fluidState.isFull());
  }
  
  protected FluidState getFluidState(BlockState state) {
    return Fluids.WATER.getSource(false);
  }
  
  public boolean canPlaceLiquid(LivingEntity user, BlockGetter level, BlockPos pos, BlockState state, Fluid type) {
    return false;
  }
  
  public boolean placeLiquid(LevelAccessor level, BlockPos pos, BlockState state, FluidState fluidState) {
    return false;
  }
}
