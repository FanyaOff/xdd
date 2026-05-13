package net.minecraft.world.level.levelgen;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.datafixers.util.Function4;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public class GeodeLayerSettings {
  private static final Codec<Double> LAYER_RANGE = Codec.doubleRange(0.01D, 50.0D);
  
  public static final Codec<GeodeLayerSettings> CODEC = RecordCodecBuilder.create(i -> i.group((App)
        LAYER_RANGE.optionalFieldOf("filling", Double.valueOf(1.7D)).forGetter(c -> c.filling), (App)
        LAYER_RANGE.optionalFieldOf("inner_layer", Double.valueOf(2.2D)).forGetter(c -> c.innerLayer), (App)
        LAYER_RANGE.optionalFieldOf("middle_layer", Double.valueOf(3.2D)).forGetter(c -> c.middleLayer), (App)
        LAYER_RANGE.optionalFieldOf("outer_layer", Double.valueOf(4.2D)).forGetter(c -> c.outerLayer))
      .apply((Applicative)i, GeodeLayerSettings::new));
  
  public final double filling;
  
  public final double innerLayer;
  
  public final double middleLayer;
  
  public final double outerLayer;
  
  public GeodeLayerSettings(double filling, double innerLayer, double middleLayer, double outerLayer) {
    this.filling = filling;
    this.innerLayer = innerLayer;
    this.middleLayer = middleLayer;
    this.outerLayer = outerLayer;
  }
}
