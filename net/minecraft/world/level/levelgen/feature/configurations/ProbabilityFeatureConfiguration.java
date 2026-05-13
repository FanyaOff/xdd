package net.minecraft.world.level.levelgen.feature.configurations;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.function.Function;

public class ProbabilityFeatureConfiguration implements FeatureConfiguration {
  public static final Codec<ProbabilityFeatureConfiguration> CODEC = RecordCodecBuilder.create(i -> i.group(
        (App)Codec.floatRange(0.0F, 1.0F).fieldOf("probability").forGetter(c -> c.probability))
      .apply((Applicative)i, ProbabilityFeatureConfiguration::new));
  
  public final float probability;
  
  public ProbabilityFeatureConfiguration(float probability) {
    this.probability = probability;
  }
}
