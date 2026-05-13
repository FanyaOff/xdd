package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class SeagrassBlock extends VegetationBlock implements BonemealableBlock, LiquidBlockContainer {
  public static final MapCodec<SeagrassBlock> CODEC = simpleCodec(SeagrassBlock::new);
  
  public MapCodec<SeagrassBlock> codec() {
    return CODEC;
  }
  
  private static final VoxelShape SHAPE = Block.column(12.0D, 0.0D, 12.0D);
  
  protected SeagrassBlock(BlockBehaviour.Properties properties) {
    super(properties);
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return SHAPE;
  }
  
  protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
    return (state.isFaceSturdy(level, pos, Direction.UP) && !state.is(BlockTags.CANNOT_SUPPORT_SEAGRASS));
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    FluidState fluidState = context.getLevel().getFluidState(context.getClickedPos());
    if (fluidState.is(FluidTags.WATER) && fluidState.isFull())
      return super.getStateForPlacement(context); 
    return null;
  }
  
  protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction directionToNeighbour, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
    BlockState result = super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
    if (!result.isAir())
      ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level)); 
    return result;
  }
  
  public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
    return level.getBlockState(pos.above()).is(Blocks.WATER);
  }
  
  public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
    return true;
  }
  
  protected FluidState getFluidState(BlockState state) {
    return Fluids.WATER.getSource(false);
  }
  
  public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
    BlockState lowerState = Blocks.TALL_SEAGRASS.defaultBlockState();
    BlockState upperState = lowerState.setValue(TallSeagrassBlock.HALF, DoubleBlockHalf.UPPER);
    BlockPos above = pos.above();
    level.setBlock(pos, lowerState, 2);
    level.setBlock(above, upperState, 2);
  }
  
  public boolean canPlaceLiquid(LivingEntity user, BlockGetter level, BlockPos pos, BlockState state, Fluid type) {
    return false;
  }
  
  public boolean placeLiquid(LevelAccessor level, BlockPos pos, BlockState state, FluidState fluidState) {
    return false;
  }
}
