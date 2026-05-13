package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.VoxelShape;

public class KelpBlock extends GrowingPlantHeadBlock implements LiquidBlockContainer {
  public static final MapCodec<KelpBlock> CODEC = simpleCodec(KelpBlock::new);
  
  private static final double GROW_PER_TICK_PROBABILITY = 0.14D;
  
  public MapCodec<KelpBlock> codec() {
    return CODEC;
  }
  
  private static final VoxelShape SHAPE = Block.column(16.0D, 0.0D, 9.0D);
  
  protected KelpBlock(BlockBehaviour.Properties properties) {
    super(properties, Direction.UP, SHAPE, true, 0.14D);
  }
  
  protected boolean canGrowInto(BlockState state) {
    return state.is(Blocks.WATER);
  }
  
  protected Block getBodyBlock() {
    return Blocks.KELP_PLANT;
  }
  
  protected boolean canAttachTo(BlockState state) {
    return !state.is(BlockTags.CANNOT_SUPPORT_KELP);
  }
  
  public boolean canPlaceLiquid(LivingEntity user, BlockGetter level, BlockPos pos, BlockState state, Fluid type) {
    return false;
  }
  
  public boolean placeLiquid(LevelAccessor level, BlockPos pos, BlockState state, FluidState fluidState) {
    return false;
  }
  
  protected int getBlocksToGrowWhenBonemealed(RandomSource random) {
    return 1;
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    FluidState fluidState = context.getLevel().getFluidState(context.getClickedPos());
    if (fluidState.is(FluidTags.WATER) && fluidState.isFull())
      return super.getStateForPlacement(context); 
    return null;
  }
  
  protected FluidState getFluidState(BlockState state) {
    return Fluids.WATER.getSource(false);
  }
}
