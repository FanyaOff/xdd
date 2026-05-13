package net.minecraft.world.attribute;

import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import net.minecraft.core.Holder;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class EnvironmentAttributeProbe {
  private final Map<EnvironmentAttribute<?>, ValueProbe<?>> valueProbes;
  
  private final Function<EnvironmentAttribute<?>, ValueProbe<?>> valueProbeFactory;
  
  private Level level;
  
  private Vec3 position;
  
  private final SpatialAttributeInterpolator biomeInterpolator;
  
  public EnvironmentAttributeProbe() {
    this.valueProbes = new Reference2ObjectOpenHashMap();
    this.valueProbeFactory = (x$0 -> new ValueProbe(x$0));
    this.biomeInterpolator = new SpatialAttributeInterpolator();
  }
  
  public void reset() {
    this.level = null;
    this.position = null;
    this.biomeInterpolator.clear();
    this.valueProbes.clear();
  }
  
  public void tick(Level level, Vec3 position) {
    this.level = level;
    this.position = position;
    this.valueProbes.values().removeIf(ValueProbe::tick);
    this.biomeInterpolator.clear();
    Objects.requireNonNull(level.getBiomeManager());
    GaussianSampler.sample(position.scale(0.25D), level.getBiomeManager()::getNoiseBiomeAtQuart, (weight, biome) -> 
        this.biomeInterpolator.accumulate(weight, biome.value().getAttributes()));
  }
  
  public <Value> Value getValue(EnvironmentAttribute<Value> attribute, float partialTicks) {
    ValueProbe<Value> valueProbe = (ValueProbe<Value>)this.valueProbes.computeIfAbsent(attribute, this.valueProbeFactory);
    return valueProbe.get(attribute, partialTicks);
  }
  
  private class ValueProbe<Value> {
    private Value lastValue;
    
    private Value newValue;
    
    public ValueProbe(EnvironmentAttribute<Value> attribute) {
      Value value = getValueFromLevel(attribute);
      this.lastValue = value;
      this.newValue = value;
    }
    
    private Value getValueFromLevel(EnvironmentAttribute<Value> attribute) {
      if (EnvironmentAttributeProbe.this.level == null || EnvironmentAttributeProbe.this.position == null)
        return attribute.defaultValue(); 
      return EnvironmentAttributeProbe.this.level.environmentAttributes().getValue(attribute, EnvironmentAttributeProbe.this.position, EnvironmentAttributeProbe.this.biomeInterpolator);
    }
    
    public boolean tick() {
      if (this.newValue == null)
        return true; 
      this.lastValue = this.newValue;
      this.newValue = null;
      return false;
    }
    
    public Value get(EnvironmentAttribute<Value> attribute, float partialTicks) {
      if (this.newValue == null)
        this.newValue = getValueFromLevel(attribute); 
      return attribute.type().partialTickLerp().apply(partialTicks, this.lastValue, this.newValue);
    }
  }
}
