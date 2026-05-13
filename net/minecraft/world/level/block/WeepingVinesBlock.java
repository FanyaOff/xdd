package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;

public class WeepingVinesBlock extends GrowingPlantHeadBlock {
  public static final MapCodec<WeepingVinesBlock> CODEC = simpleCodec(WeepingVinesBlock::new);
  
  public MapCodec<WeepingVinesBlock> codec() {
    return CODEC;
  }
  
  private static final VoxelShape SHAPE = Block.column(8.0D, 9.0D, 16.0D);
  
  public WeepingVinesBlock(BlockBehaviour.Properties properties) {
    super(properties, Direction.DOWN, SHAPE, false, 0.1D);
  }
  
  protected int getBlocksToGrowWhenBonemealed(RandomSource random) {
    return NetherVines.getBlocksToGrowWhenBonemealed(random);
  }
  
  protected Block getBodyBlock() {
    return Blocks.WEEPING_VINES_PLANT;
  }
  
  protected boolean canGrowInto(BlockState state) {
    return NetherVines.isValidGrowthState(state);
  }
}
