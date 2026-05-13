package net.minecraft.world.level.levelgen.heightproviders;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.function.BiFunction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.WorldGenerationContext;
import org.slf4j.Logger;

public class UniformHeight extends HeightProvider {
  public static final MapCodec<UniformHeight> CODEC = RecordCodecBuilder.mapCodec(i -> i.group((App)
        VerticalAnchor.CODEC.fieldOf("min_inclusive").forGetter(u -> u.minInclusive), (App)
        VerticalAnchor.CODEC.fieldOf("max_inclusive").forGetter(u -> u.maxInclusive))
      .apply((Applicative)i, UniformHeight::new));
  
  private static final Logger LOGGER = LogUtils.getLogger();
  
  private final VerticalAnchor minInclusive;
  
  private final VerticalAnchor maxInclusive;
  
  private final LongSet warnedFor = new LongOpenHashSet();
  
  private UniformHeight(VerticalAnchor minInclusive, VerticalAnchor maxInclusive) {
    this.minInclusive = minInclusive;
    this.maxInclusive = maxInclusive;
  }
  
  public static UniformHeight of(VerticalAnchor minInclusive, VerticalAnchor maxInclusive) {
    return new UniformHeight(minInclusive, maxInclusive);
  }
  
  public int sample(RandomSource random, WorldGenerationContext context) {
    int min = this.minInclusive.resolveY(context);
    int max = this.maxInclusive.resolveY(context);
    if (min > max) {
      if (this.warnedFor.add((long)min << 32L | (long)max))
        LOGGER.warn("Empty height range: {}", this); 
      return min;
    } 
    return Mth.randomBetweenInclusive(random, min, max);
  }
  
  public HeightProviderType<?> getType() {
    return HeightProviderType.UNIFORM;
  }
  
  public String toString() {
    return "[" + String.valueOf(this.minInclusive) + "-" + String.valueOf(this.maxInclusive) + "]";
  }
}
