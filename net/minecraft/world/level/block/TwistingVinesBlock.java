package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;

public class TwistingVinesBlock extends GrowingPlantHeadBlock {
  public static final MapCodec<TwistingVinesBlock> CODEC = simpleCodec(TwistingVinesBlock::new);
  
  public MapCodec<TwistingVinesBlock> codec() {
    return CODEC;
  }
  
  private static final VoxelShape SHAPE = Block.column(8.0D, 0.0D, 15.0D);
  
  public TwistingVinesBlock(BlockBehaviour.Properties properties) {
    super(properties, Direction.UP, SHAPE, false, 0.1D);
  }
  
  protected int getBlocksToGrowWhenBonemealed(RandomSource random) {
    return NetherVines.getBlocksToGrowWhenBonemealed(random);
  }
  
  protected Block getBodyBlock() {
    return Blocks.TWISTING_VINES_PLANT;
  }
  
  protected boolean canGrowInto(BlockState state) {
    return NetherVines.isValidGrowthState(state);
  }
}
