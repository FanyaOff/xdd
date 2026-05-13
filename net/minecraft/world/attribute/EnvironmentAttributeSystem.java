package net.minecraft.world.attribute;

import com.google.common.annotations.VisibleForTesting;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;
import net.minecraft.SharedConstants;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.clock.ClockManager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.timeline.Timeline;

public class EnvironmentAttributeSystem implements EnvironmentAttributeReader {
  private final Map<EnvironmentAttribute<?>, ValueSampler<?>> attributeSamplers = new Reference2ObjectOpenHashMap();
  
  private EnvironmentAttributeSystem(Map<EnvironmentAttribute<?>, List<EnvironmentAttributeLayer<?>>> layersByAttribute) {
    layersByAttribute.forEach((attribute, layers) -> 
        this.attributeSamplers.put(attribute, bakeLayerSampler(attribute, layers)));
  }
  
  private <Value> ValueSampler<Value> bakeLayerSampler(EnvironmentAttribute<Value> attribute, List<? extends EnvironmentAttributeLayer<?>> untypedLayers) {
    List<EnvironmentAttributeLayer<Value>> layers = new ArrayList<>((Collection)untypedLayers);
    Value constantBaseValue = attribute.defaultValue();
    while (!layers.isEmpty()) {
      EnvironmentAttributeLayer<Value> environmentAttributeLayer = layers.getFirst();
      if (environmentAttributeLayer instanceof EnvironmentAttributeLayer.Constant) {
        EnvironmentAttributeLayer.Constant<Value> constantLayer = (EnvironmentAttributeLayer.Constant<Value>)environmentAttributeLayer;
        constantBaseValue = constantLayer.applyConstant(constantBaseValue);
        layers.removeFirst();
        continue;
      } 
      break;
    } 
    boolean isAffectedByPosition = layers.stream().anyMatch(layer -> layer instanceof EnvironmentAttributeLayer.Positional);
    return new ValueSampler<>(attribute, constantBaseValue, List.copyOf(layers), isAffectedByPosition);
  }
  
  public static Builder builder() {
    return new Builder();
  }
  
  private static void addDefaultLayers(Builder builder, Level level) {
    RegistryAccess registries = level.registryAccess();
    BiomeManager biomeManager = level.getBiomeManager();
    ClockManager clockManager = level.clockManager();
    addDimensionLayer(builder, level.dimensionType());
    addBiomeLayer(builder, registries.lookupOrThrow(Registries.BIOME), biomeManager);
    level.dimensionType().timelines().forEach(timeline -> builder.addTimelineLayer(timeline, clockManager));
    if (level.canHaveWeather())
      WeatherAttributes.addBuiltinLayers(builder, WeatherAttributes.WeatherAccess.from(level)); 
  }
  
  private static void addDimensionLayer(Builder builder, DimensionType dimensionType) {
    builder.addConstantLayer(dimensionType.attributes());
  }
  
  private static void addBiomeLayer(Builder builder, HolderLookup<Biome> biomes, BiomeManager biomeManager) {
    Stream<EnvironmentAttribute<?>> attributesProvidedByBiomes = biomes.listElements()
      .flatMap(biome -> biome.value().getAttributes().keySet().stream())
      .distinct();
    attributesProvidedByBiomes.forEach(attribute -> 
        addBiomeLayerForAttribute(builder, attribute, biomeManager));
  }
  
  private static <Value> void addBiomeLayerForAttribute(Builder builder, EnvironmentAttribute<Value> attribute, BiomeManager biomeManager) {
    builder.addPositionalLayer(attribute, (baseValue, pos, biomeWeights) -> {
          if (biomeWeights != null && attribute.isSpatiallyInterpolated())
            return biomeWeights.applyAttributeLayer(attribute, baseValue); 
          Holder<Biome> biome = biomeManager.getNoiseBiomeAtPosition(pos.x, pos.y, pos.z);
          return biome.value().getAttributes().applyModifier(attribute, baseValue);
        });
  }
  
  public void invalidateTickCache() {
    this.attributeSamplers.values().forEach(ValueSampler::invalidateTickCache);
  }
  
  private <Value> ValueSampler<Value> getValueSampler(EnvironmentAttribute<Value> attribute) {
    return (ValueSampler<Value>)this.attributeSamplers.get(attribute);
  }
  
  public <Value> Value getDimensionValue(EnvironmentAttribute<Value> attribute) {
    if (SharedConstants.IS_RUNNING_IN_IDE && attribute.isPositional())
      throw new IllegalStateException("Position must always be provided for positional attribute " + String.valueOf(attribute)); 
    ValueSampler<Value> sampler = getValueSampler(attribute);
    if (sampler == null)
      return attribute.defaultValue(); 
    return sampler.getDimensionValue();
  }
  
  public <Value> Value getValue(EnvironmentAttribute<Value> attribute, Vec3 pos, SpatialAttributeInterpolator biomeInterpolator) {
    ValueSampler<Value> sampler = getValueSampler(attribute);
    if (sampler == null)
      return attribute.defaultValue(); 
    return sampler.getValue(pos, biomeInterpolator);
  }
  
  @VisibleForTesting
  <Value> Value getConstantBaseValue(EnvironmentAttribute<Value> attribute) {
    ValueSampler<Value> sampler = getValueSampler(attribute);
    return (sampler != null) ? sampler.baseValue : attribute.defaultValue();
  }
  
  @VisibleForTesting
  boolean isAffectedByPosition(EnvironmentAttribute<?> attribute) {
    ValueSampler<?> sampler = getValueSampler(attribute);
    return (sampler != null && sampler.isAffectedByPosition);
  }
  
  public static class Builder {
    private final Map<EnvironmentAttribute<?>, List<EnvironmentAttributeLayer<?>>> layersByAttribute = new HashMap<>();
    
    public Builder addDefaultLayers(Level level) {
      EnvironmentAttributeSystem.addDefaultLayers(this, level);
      return this;
    }
    
    public Builder addConstantLayer(EnvironmentAttributeMap attributeMap) {
      for (EnvironmentAttribute<?> attribute : attributeMap.keySet())
        addConstantEntry(attribute, attributeMap); 
      return this;
    }
    
    private <Value> Builder addConstantEntry(EnvironmentAttribute<Value> attribute, EnvironmentAttributeMap attributeMap) {
      EnvironmentAttributeMap.Entry<Value, ?> entry = attributeMap.get(attribute);
      if (entry == null)
        throw new IllegalArgumentException("Missing attribute " + String.valueOf(attribute)); 
      Objects.requireNonNull(entry);
      return addConstantLayer(attribute, entry::applyModifier);
    }
    
    public <Value> Builder addConstantLayer(EnvironmentAttribute<Value> attribute, EnvironmentAttributeLayer.Constant<Value> layer) {
      return addLayer(attribute, layer);
    }
    
    public <Value> Builder addTimeBasedLayer(EnvironmentAttribute<Value> attribute, EnvironmentAttributeLayer.TimeBased<Value> layer) {
      return addLayer(attribute, layer);
    }
    
    public <Value> Builder addPositionalLayer(EnvironmentAttribute<Value> attribute, EnvironmentAttributeLayer.Positional<Value> layer) {
      return addLayer(attribute, layer);
    }
    
    private <Value> Builder addLayer(EnvironmentAttribute<Value> attribute, EnvironmentAttributeLayer<Value> layer) {
      ((List<EnvironmentAttributeLayer<Value>>)this.layersByAttribute.computeIfAbsent(attribute, t -> new ArrayList())).add(layer);
      return this;
    }
    
    public Builder addTimelineLayer(Holder<Timeline> timeline, ClockManager clockManager) {
      for (EnvironmentAttribute<?> attribute : timeline.value().attributes())
        addTimelineLayerForAttribute(timeline, attribute, clockManager); 
      return this;
    }
    
    private <Value> void addTimelineLayerForAttribute(Holder<Timeline> timeline, EnvironmentAttribute<Value> attribute, ClockManager clockManager) {
      addTimeBasedLayer(attribute, timeline.value().createTrackSampler(attribute, clockManager));
    }
    
    public EnvironmentAttributeSystem build() {
      return new EnvironmentAttributeSystem(this.layersByAttribute);
    }
  }
  
  private static class ValueSampler<Value> {
    private final EnvironmentAttribute<Value> attribute;
    
    private final Value baseValue;
    
    private final List<EnvironmentAttributeLayer<Value>> layers;
    
    private final boolean isAffectedByPosition;
    
    private Value cachedTickValue;
    
    private int cacheTickId;
    
    private ValueSampler(EnvironmentAttribute<Value> attribute, Value baseValue, List<EnvironmentAttributeLayer<Value>> layers, boolean isAffectedByPosition) {
      this.attribute = attribute;
      this.baseValue = baseValue;
      this.layers = layers;
      this.isAffectedByPosition = isAffectedByPosition;
    }
    
    public void invalidateTickCache() {
      this.cachedTickValue = null;
      this.cacheTickId++;
    }
    
    public Value getDimensionValue() {
      if (this.cachedTickValue != null)
        return this.cachedTickValue; 
      Value result = computeValueNotPositional();
      this.cachedTickValue = result;
      return result;
    }
    
    public Value getValue(Vec3 pos, SpatialAttributeInterpolator biomeInterpolator) {
      if (!this.isAffectedByPosition)
        return getDimensionValue(); 
      return computeValuePositional(pos, biomeInterpolator);
    }
    
    private Value computeValuePositional(Vec3 pos, SpatialAttributeInterpolator biomeInterpolator) {
      assert false : "Decompilation failed at line #235 -> offsets [0]";
      assert false : "Decompilation failed at line #236 -> offsets [5]";
      assert false : "Decompilation failed at line #237 -> offsets [38]";
      assert false : "Decompilation failed at line #238 -> offsets [94]";
      assert false : "Decompilation failed at line #239 -> offsets [101]";
      assert false : "Decompilation failed at line #240 -> offsets [112]";
      assert false : "Decompilation failed at line #241 -> offsets [119]";
      assert false : "Decompilation failed at line #242 -> offsets [134]";
      assert false : "Decompilation failed at line #243 -> offsets [141]";
      assert false : "Decompilation failed at line #244 -> offsets [157]";
      assert false : "Decompilation failed at line #245 -> offsets [158]";
      assert false : "Decompilation failed at line #246 -> offsets [161]";
    }
    
    private Value computeValueNotPositional() {
      assert false : "Decompilation failed at line #250 -> offsets [0]";
      assert false : "Decompilation failed at line #251 -> offsets [5]";
      assert false : "Decompilation failed at line #252 -> offsets [34]";
      assert false : "Decompilation failed at line #253 -> offsets [90]";
      assert false : "Decompilation failed at line #254 -> offsets [97]";
      assert false : "Decompilation failed at line #255 -> offsets [108]";
      assert false : "Decompilation failed at line #256 -> offsets [115]";
      assert false : "Decompilation failed at line #258 -> offsets [130]";
      assert false : "Decompilation failed at line #259 -> offsets [138]";
      assert false : "Decompilation failed at line #260 -> offsets [139]";
      assert false : "Decompilation failed at line #261 -> offsets [142]";
    }
  }
}
