package net.minecraft.world.attribute;

import com.google.common.collect.Sets;
import java.util.Set;
import net.minecraft.util.ARGB;
import net.minecraft.world.attribute.modifier.ColorModifier;
import net.minecraft.world.attribute.modifier.FloatModifier;
import net.minecraft.world.attribute.modifier.FloatWithAlpha;
import net.minecraft.world.level.Level;
import net.minecraft.world.timeline.Timelines;

public class WeatherAttributes {
  public static final EnvironmentAttributeMap RAIN = EnvironmentAttributeMap.builder()
    .<Integer, ColorModifier.BlendToGray>modify(EnvironmentAttributes.SKY_COLOR, ColorModifier.BLEND_TO_GRAY, new ColorModifier.BlendToGray(0.6F, 0.75F))
    .<Integer, Integer>modify(EnvironmentAttributes.FOG_COLOR, ColorModifier.MULTIPLY_RGB, Integer.valueOf(ARGB.colorFromFloat(1.0F, 0.5F, 0.5F, 0.6F)))
    .<Integer, ColorModifier.BlendToGray>modify(EnvironmentAttributes.CLOUD_COLOR, ColorModifier.BLEND_TO_GRAY, new ColorModifier.BlendToGray(0.24F, 0.5F))
    .<Float, FloatWithAlpha>modify(EnvironmentAttributes.SKY_LIGHT_LEVEL, FloatModifier.ALPHA_BLEND, new FloatWithAlpha(4.0F, 0.3125F))
    .<Integer, Integer>modify(EnvironmentAttributes.SKY_LIGHT_COLOR, ColorModifier.ALPHA_BLEND, Integer.valueOf(ARGB.color(0.3125F, Timelines.NIGHT_SKY_LIGHT_COLOR)))
    .<Float, FloatWithAlpha>modify(EnvironmentAttributes.SKY_LIGHT_FACTOR, FloatModifier.ALPHA_BLEND, new FloatWithAlpha(0.24F, 0.3125F))
    .<Float>set(EnvironmentAttributes.STAR_BRIGHTNESS, Float.valueOf(0.0F))
    .<Integer, Integer>modify(EnvironmentAttributes.SUNRISE_SUNSET_COLOR, ColorModifier.MULTIPLY_ARGB, Integer.valueOf(ARGB.colorFromFloat(1.0F, 0.5F, 0.5F, 0.6F)))
    .<Boolean>set(EnvironmentAttributes.BEES_STAY_IN_HIVE, Boolean.valueOf(true))
    .build();
  
  public static final EnvironmentAttributeMap THUNDER = EnvironmentAttributeMap.builder()
    .<Integer, ColorModifier.BlendToGray>modify(EnvironmentAttributes.SKY_COLOR, ColorModifier.BLEND_TO_GRAY, new ColorModifier.BlendToGray(0.24F, 0.94F))
    .<Integer, Integer>modify(EnvironmentAttributes.FOG_COLOR, ColorModifier.MULTIPLY_RGB, Integer.valueOf(ARGB.colorFromFloat(1.0F, 0.25F, 0.25F, 0.3F)))
    .<Integer, ColorModifier.BlendToGray>modify(EnvironmentAttributes.CLOUD_COLOR, ColorModifier.BLEND_TO_GRAY, new ColorModifier.BlendToGray(0.095F, 0.94F))
    .<Float, FloatWithAlpha>modify(EnvironmentAttributes.SKY_LIGHT_LEVEL, FloatModifier.ALPHA_BLEND, new FloatWithAlpha(4.0F, 0.52734375F))
    .<Integer, Integer>modify(EnvironmentAttributes.SKY_LIGHT_COLOR, ColorModifier.ALPHA_BLEND, Integer.valueOf(ARGB.color(0.52734375F, Timelines.NIGHT_SKY_LIGHT_COLOR)))
    .<Float, FloatWithAlpha>modify(EnvironmentAttributes.SKY_LIGHT_FACTOR, FloatModifier.ALPHA_BLEND, new FloatWithAlpha(0.24F, 0.52734375F))
    .<Float>set(EnvironmentAttributes.STAR_BRIGHTNESS, Float.valueOf(0.0F))
    .<Integer, Integer>modify(EnvironmentAttributes.SUNRISE_SUNSET_COLOR, ColorModifier.MULTIPLY_ARGB, Integer.valueOf(ARGB.colorFromFloat(1.0F, 0.25F, 0.25F, 0.3F)))
    .<Boolean>set(EnvironmentAttributes.BEES_STAY_IN_HIVE, Boolean.valueOf(true))
    .build();
  
  private static final Set<EnvironmentAttribute<?>> WEATHER_ATTRIBUTES = (Set<EnvironmentAttribute<?>>)Sets.union(RAIN.keySet(), THUNDER.keySet());
  
  public static void addBuiltinLayers(EnvironmentAttributeSystem.Builder system, WeatherAccess weatherAccess) {
    for (EnvironmentAttribute<?> attribute : WEATHER_ATTRIBUTES)
      addLayer(system, weatherAccess, attribute); 
  }
  
  private static <Value> void addLayer(EnvironmentAttributeSystem.Builder system, WeatherAccess weatherAccess, EnvironmentAttribute<Value> attribute) {
    EnvironmentAttributeMap.Entry<Value, ?> rainEntry = RAIN.get(attribute);
    EnvironmentAttributeMap.Entry<Value, ?> thunderEntry = THUNDER.get(attribute);
    system.addTimeBasedLayer(attribute, (result, cacheTickId) -> {
          float thunderLevel = weatherAccess.thunderLevel();
          float rainLevel = weatherAccess.rainLevel() - thunderLevel;
          if (rainEntry != null && rainLevel > 0.0F) {
            Value rainValue = rainEntry.applyModifier(result);
            result = attribute.type().stateChangeLerp().apply(rainLevel, result, rainValue);
          } 
          if (thunderEntry != null && thunderLevel > 0.0F) {
            Value thunderValue = thunderEntry.applyModifier(result);
            result = attribute.type().stateChangeLerp().apply(thunderLevel, result, thunderValue);
          } 
          return result;
        });
  }
  
  public static interface WeatherAccess {
    static WeatherAccess from(final Level level) {
      return new WeatherAccess() {
          public float rainLevel() {
            return level.getRainLevel(1.0F);
          }
          
          public float thunderLevel() {
            return level.getThunderLevel(1.0F);
          }
        };
    }
    
    float rainLevel();
    
    float thunderLevel();
  }
}
