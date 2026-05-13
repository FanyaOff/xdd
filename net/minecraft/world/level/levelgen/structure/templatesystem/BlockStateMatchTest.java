package net.minecraft.world.level.levelgen.structure.templatesystem;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

public class BlockStateMatchTest extends RuleTest {
  public static final MapCodec<BlockStateMatchTest> CODEC = BlockState.CODEC.fieldOf("block_state").xmap(BlockStateMatchTest::new, t -> t.blockState);
  
  private final BlockState blockState;
  
  public BlockStateMatchTest(BlockState blockState) {
    this.blockState = blockState;
  }
  
  public boolean test(BlockState blockState, RandomSource random) {
    return (blockState == this.blockState);
  }
  
  protected RuleTestType<?> getType() {
    return RuleTestType.BLOCKSTATE_TEST;
  }
}
