package net.minecraft.world.level.levelgen.placement;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.datafixers.util.Function3;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;

public class NoiseBasedCountPlacement extends RepeatingPlacement {
  public static final MapCodec<NoiseBasedCountPlacement> CODEC = RecordCodecBuilder.mapCodec(i -> i.group((App)
        Codec.INT.fieldOf("noise_to_count_ratio").forGetter(c -> c.noiseToCountRatio), (App)
        Codec.DOUBLE.fieldOf("noise_factor").forGetter(c -> c.noiseFactor), (App)
        Codec.DOUBLE.optionalFieldOf("noise_offset", Double.valueOf(0.0D)).forGetter(c -> c.noiseOffset))
      .apply((Applicative)i, NoiseBasedCountPlacement::new));
  
  private final int noiseToCountRatio;
  
  private final double noiseFactor;
  
  private final double noiseOffset;
  
  private NoiseBasedCountPlacement(int noiseToCountRatio, double noiseFactor, double noiseOffset) {
    this.noiseToCountRatio = noiseToCountRatio;
    this.noiseFactor = noiseFactor;
    this.noiseOffset = noiseOffset;
  }
  
  public static NoiseBasedCountPlacement of(int noiseToCountRatio, double noiseFactor, double noiseOffset) {
    return new NoiseBasedCountPlacement(noiseToCountRatio, noiseFactor, noiseOffset);
  }
  
  protected int count(RandomSource random, BlockPos origin) {
    double flowerNoise = Biome.BIOME_INFO_NOISE.getValue((double)origin.getX() / this.noiseFactor, (double)origin.getZ() / this.noiseFactor, false);
    return (int)Math.ceil((flowerNoise + this.noiseOffset) * (double)this.noiseToCountRatio);
  }
  
  public PlacementModifierType<?> type() {
    return PlacementModifierType.NOISE_BASED_COUNT;
  }
}
