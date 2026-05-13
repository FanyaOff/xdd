package net.minecraft.world.level.levelgen.feature.featuresize;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.datafixers.util.Function4;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.OptionalInt;

public class TwoLayersFeatureSize extends FeatureSize {
  public static final MapCodec<TwoLayersFeatureSize> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        (App)Codec.intRange(0, 81).optionalFieldOf("limit", Integer.valueOf(1)).forGetter(s -> s.limit), 
        (App)Codec.intRange(0, 16).optionalFieldOf("lower_size", Integer.valueOf(0)).forGetter(s -> s.lowerSize), 
        (App)Codec.intRange(0, 16).optionalFieldOf("upper_size", Integer.valueOf(1)).forGetter(s -> s.upperSize), 
        (App)minClippedHeightCodec())
      .apply((Applicative)i, TwoLayersFeatureSize::new));
  
  private final int limit;
  
  private final int lowerSize;
  
  private final int upperSize;
  
  public TwoLayersFeatureSize(int limit, int lowerSize, int upperSize) {
    this(limit, lowerSize, upperSize, OptionalInt.empty());
  }
  
  public TwoLayersFeatureSize(int limit, int lowerSize, int upperSize, OptionalInt minClippedHeight) {
    super(minClippedHeight);
    this.limit = limit;
    this.lowerSize = lowerSize;
    this.upperSize = upperSize;
  }
  
  protected FeatureSizeType<?> type() {
    return FeatureSizeType.TWO_LAYERS_FEATURE_SIZE;
  }
  
  public int getSizeAtHeight(int treeHeight, int yo) {
    return (yo < this.limit) ? this.lowerSize : this.upperSize;
  }
}
