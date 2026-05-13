package net.minecraft.world.level.levelgen.feature.stateproviders;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.datafixers.util.Function8;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

public class NoiseThresholdProvider extends NoiseBasedStateProvider {
  public static final MapCodec<NoiseThresholdProvider> CODEC = RecordCodecBuilder.mapCodec(i -> 
      noiseCodec(i).and(i.group(
          (App)Codec.floatRange(-1.0F, 1.0F).fieldOf("threshold").forGetter(p -> p.threshold), 
          (App)Codec.floatRange(0.0F, 1.0F).fieldOf("high_chance").forGetter(p -> p.highChance), (App)
          BlockState.CODEC.fieldOf("default_state").forGetter(p -> p.defaultState), 
          (App)ExtraCodecs.nonEmptyList(BlockState.CODEC.listOf()).fieldOf("low_states").forGetter(p -> p.lowStates), 
          (App)ExtraCodecs.nonEmptyList(BlockState.CODEC.listOf()).fieldOf("high_states").forGetter(p -> p.highStates)))
      
      .apply((Applicative)i, NoiseThresholdProvider::new));
  
  private final float threshold;
  
  private final float highChance;
  
  private final BlockState defaultState;
  
  private final List<BlockState> lowStates;
  
  private final List<BlockState> highStates;
  
  public NoiseThresholdProvider(long seed, NormalNoise.NoiseParameters parameters, float scale, float threshold, float highChance, BlockState defaultState, List<BlockState> lowStates, List<BlockState> highStates) {
    super(seed, parameters, scale);
    this.threshold = threshold;
    this.highChance = highChance;
    this.defaultState = defaultState;
    this.lowStates = lowStates;
    this.highStates = highStates;
  }
  
  protected BlockStateProviderType<?> type() {
    return BlockStateProviderType.NOISE_THRESHOLD_PROVIDER;
  }
  
  public BlockState getState(WorldGenLevel level, RandomSource random, BlockPos pos) {
    double localValue = getNoiseValue(pos, (double)this.scale);
    if (localValue < (double)this.threshold)
      return Util.<BlockState>getRandom(this.lowStates, random); 
    if (random.nextFloat() < this.highChance)
      return Util.<BlockState>getRandom(this.highStates, random); 
    return this.defaultState;
  }
}
