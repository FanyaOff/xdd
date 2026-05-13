package net.minecraft.world.level.levelgen.feature.stateproviders;

import com.mojang.datafixers.Products;
import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.datafixers.util.Function4;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

public class NoiseProvider extends NoiseBasedStateProvider {
  protected static <P extends NoiseProvider> Products.P4<RecordCodecBuilder.Mu<P>, Long, NormalNoise.NoiseParameters, Float, List<BlockState>> noiseProviderCodec(RecordCodecBuilder.Instance<P> instance) {
    return noiseCodec(instance).and(
        (App)ExtraCodecs.nonEmptyList(BlockState.CODEC.listOf()).fieldOf("states").forGetter(p -> p.states));
  }
  
  public static final MapCodec<NoiseProvider> CODEC = RecordCodecBuilder.mapCodec(i -> noiseProviderCodec(i).apply((Applicative)i, NoiseProvider::new));
  
  protected final List<BlockState> states;
  
  public NoiseProvider(long seed, NormalNoise.NoiseParameters parameters, float scale, List<BlockState> states) {
    super(seed, parameters, scale);
    this.states = states;
  }
  
  protected BlockStateProviderType<?> type() {
    return BlockStateProviderType.NOISE_PROVIDER;
  }
  
  public BlockState getState(WorldGenLevel level, RandomSource random, BlockPos pos) {
    return getRandomState(this.states, pos, (double)this.scale);
  }
  
  protected BlockState getRandomState(List<BlockState> states, BlockPos pos, double scale) {
    double noiseValue = getNoiseValue(pos, scale);
    return getRandomState(states, noiseValue);
  }
  
  protected BlockState getRandomState(List<BlockState> states, double noiseValue) {
    double placementValue = Mth.clamp((1.0D + noiseValue) / 2.0D, 0.0D, 0.9999D);
    return states.get((int)(placementValue * (double)states.size()));
  }
}
