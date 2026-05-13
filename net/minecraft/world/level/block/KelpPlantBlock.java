package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.Shapes;

public class KelpPlantBlock extends GrowingPlantBodyBlock implements LiquidBlockContainer {
  public static final MapCodec<KelpPlantBlock> CODEC = simpleCodec(KelpPlantBlock::new);
  
  public MapCodec<KelpPlantBlock> codec() {
    return CODEC;
  }
  
  protected KelpPlantBlock(BlockBehaviour.Properties properties) {
    super(properties, Direction.UP, Shapes.block(), true);
  }
  
  protected GrowingPlantHeadBlock getHeadBlock() {
    return (GrowingPlantHeadBlock)Blocks.KELP;
  }
  
  protected FluidState getFluidState(BlockState state) {
    return Fluids.WATER.getSource(false);
  }
  
  protected boolean canAttachTo(BlockState state) {
    return getHeadBlock().canAttachTo(state);
  }
  
  public boolean canPlaceLiquid(LivingEntity user, BlockGetter level, BlockPos pos, BlockState state, Fluid type) {
    return false;
  }
  
  public boolean placeLiquid(LevelAccessor level, BlockPos pos, BlockState state, FluidState fluidState) {
    return false;
  }
}
