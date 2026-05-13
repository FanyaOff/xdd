package net.minecraft.world.level.levelgen.feature.configurations;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.datafixers.util.Function3;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public class UnderwaterMagmaConfiguration implements FeatureConfiguration {
  public static final Codec<UnderwaterMagmaConfiguration> CODEC = RecordCodecBuilder.create(i -> i.group(
        (App)Codec.intRange(0, 512).fieldOf("floor_search_range").forGetter(c -> c.floorSearchRange), 
        (App)Codec.intRange(0, 64).fieldOf("placement_radius_around_floor").forGetter(c -> c.placementRadiusAroundFloor), 
        (App)Codec.floatRange(0.0F, 1.0F).fieldOf("placement_probability_per_valid_position").forGetter(c -> c.placementProbabilityPerValidPosition))
      .apply((Applicative)i, UnderwaterMagmaConfiguration::new));
  
  public final int floorSearchRange;
  
  public final int placementRadiusAroundFloor;
  
  public final float placementProbabilityPerValidPosition;
  
  public UnderwaterMagmaConfiguration(int floorSearchRange, int placementRadiusAroundFloor, float placementProbabilityPerValidPosition) {
    this.floorSearchRange = floorSearchRange;
    this.placementRadiusAroundFloor = placementRadiusAroundFloor;
    this.placementProbabilityPerValidPosition = placementProbabilityPerValidPosition;
  }
}
