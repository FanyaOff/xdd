package net.minecraft.world.level.levelgen.heightproviders;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.function.Function;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.level.levelgen.WorldGenerationContext;

public class WeightedListHeight extends HeightProvider {
  public static final MapCodec<WeightedListHeight> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        (App)WeightedList.nonEmptyCodec(HeightProvider.CODEC).fieldOf("distribution").forGetter(c -> c.distribution))
      .apply((Applicative)i, WeightedListHeight::new));
  
  private final WeightedList<HeightProvider> distribution;
  
  public WeightedListHeight(WeightedList<HeightProvider> distribution) {
    this.distribution = distribution;
  }
  
  public int sample(RandomSource random, WorldGenerationContext heightAccessor) {
    return this.distribution.getRandomOrThrow(random).sample(random, heightAccessor);
  }
  
  public HeightProviderType<?> getType() {
    return HeightProviderType.WEIGHTED_LIST;
  }
}
