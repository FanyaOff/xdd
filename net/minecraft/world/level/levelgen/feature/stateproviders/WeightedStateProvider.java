package net.minecraft.world.level.levelgen.feature.stateproviders;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;

public class WeightedStateProvider extends BlockStateProvider {
  public static final MapCodec<WeightedStateProvider> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        (App)WeightedList.nonEmptyCodec(BlockState.CODEC).fieldOf("entries").forGetter(o -> o.weightedList))
      .apply((Applicative)i, WeightedStateProvider::new));
  
  private final WeightedList<BlockState> weightedList;
  
  public WeightedStateProvider(WeightedList<BlockState> weightedList) {
    if (weightedList.isEmpty())
      throw new IllegalArgumentException("Weighted list must have at least one entry"); 
    this.weightedList = weightedList;
  }
  
  public WeightedStateProvider(WeightedList.Builder<BlockState> weightedList) {
    this(weightedList.build());
  }
  
  protected BlockStateProviderType<?> type() {
    return BlockStateProviderType.WEIGHTED_STATE_PROVIDER;
  }
  
  public BlockState getState(WorldGenLevel level, RandomSource random, BlockPos pos) {
    return this.weightedList.getRandomOrThrow(random);
  }
}
