package net.minecraft.world.level.levelgen.feature.featuresize;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.datafixers.util.Function6;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.OptionalInt;

public class ThreeLayersFeatureSize extends FeatureSize {
  public static final MapCodec<ThreeLayersFeatureSize> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        (App)Codec.intRange(0, 80).optionalFieldOf("limit", Integer.valueOf(1)).forGetter(s -> s.limit), 
        (App)Codec.intRange(0, 80).optionalFieldOf("upper_limit", Integer.valueOf(1)).forGetter(s -> s.upperLimit), 
        (App)Codec.intRange(0, 16).optionalFieldOf("lower_size", Integer.valueOf(0)).forGetter(s -> s.lowerSize), 
        (App)Codec.intRange(0, 16).optionalFieldOf("middle_size", Integer.valueOf(1)).forGetter(s -> s.middleSize), 
        (App)Codec.intRange(0, 16).optionalFieldOf("upper_size", Integer.valueOf(1)).forGetter(s -> s.upperSize), 
        (App)minClippedHeightCodec())
      .apply((Applicative)i, ThreeLayersFeatureSize::new));
  
  private final int limit;
  
  private final int upperLimit;
  
  private final int lowerSize;
  
  private final int middleSize;
  
  private final int upperSize;
  
  public ThreeLayersFeatureSize(int limit, int upperLimit, int lowerSize, int middleSize, int upperSize, OptionalInt minClippedHeight) {
    super(minClippedHeight);
    this.limit = limit;
    this.upperLimit = upperLimit;
    this.lowerSize = lowerSize;
    this.middleSize = middleSize;
    this.upperSize = upperSize;
  }
  
  protected FeatureSizeType<?> type() {
    return FeatureSizeType.THREE_LAYERS_FEATURE_SIZE;
  }
  
  public int getSizeAtHeight(int treeHeight, int yo) {
    if (yo < this.limit)
      return this.lowerSize; 
    if (yo >= treeHeight - this.upperLimit)
      return this.upperSize; 
    return this.middleSize;
  }
}
