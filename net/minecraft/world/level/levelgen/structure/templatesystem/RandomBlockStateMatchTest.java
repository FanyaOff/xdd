package net.minecraft.world.level.levelgen.structure.templatesystem;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.function.BiFunction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

public class RandomBlockStateMatchTest extends RuleTest {
  public static final MapCodec<RandomBlockStateMatchTest> CODEC = RecordCodecBuilder.mapCodec(i -> i.group((App)
        BlockState.CODEC.fieldOf("block_state").forGetter(t -> t.blockState), (App)
        Codec.FLOAT.fieldOf("probability").forGetter(t -> t.probability))
      .apply((Applicative)i, RandomBlockStateMatchTest::new));
  
  private final BlockState blockState;
  
  private final float probability;
  
  public RandomBlockStateMatchTest(BlockState blockState, float probability) {
    this.blockState = blockState;
    this.probability = probability;
  }
  
  public boolean test(BlockState blockState, RandomSource random) {
    return (blockState == this.blockState && random.nextFloat() < this.probability);
  }
  
  protected RuleTestType<?> getType() {
    return RuleTestType.RANDOM_BLOCKSTATE_TEST;
  }
}
