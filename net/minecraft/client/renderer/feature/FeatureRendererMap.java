package net.minecraft.client.renderer.feature;

import com.google.common.collect.Iterables;
import java.util.Arrays;
import java.util.Objects;
import net.minecraft.util.Mth;

public class FeatureRendererMap implements AutoCloseable {
  private FeatureRenderer<?>[] renderers = new FeatureRenderer[0];
  
  public <Submit extends net.minecraft.client.renderer.feature.submit.SubmitNode> void put(FeatureRendererType<Submit> type, FeatureRenderer<Submit> renderer) {
    if (this.renderers.length <= type.id())
      this.renderers = Arrays.<FeatureRenderer>copyOf(this.renderers, Mth.roundToward(type.id() + 1, 16)); 
    this.renderers[type.id()] = renderer;
  }
  
  public <Submit extends net.minecraft.client.renderer.feature.submit.SubmitNode> FeatureRenderer<Submit> get(FeatureRendererType<Submit> type) {
    if (type.id() >= this.renderers.length)
      return null; 
    return (FeatureRenderer<Submit>)this.renderers[type.id()];
  }
  
  public <Submit extends net.minecraft.client.renderer.feature.submit.SubmitNode> FeatureRenderer<Submit> getOrThrow(FeatureRendererType<Submit> type) {
    FeatureRenderer<Submit> renderer = get(type);
    if (renderer == null)
      throw new IllegalArgumentException("No FeatureRenderer for type " + String.valueOf(type)); 
    return renderer;
  }
  
  public Iterable<FeatureRenderer<?>> values() {
    return Iterables.filter(Arrays.asList(this.renderers), Objects::nonNull);
  }
  
  public void close() {
    for (FeatureRenderer<?> renderer : this.renderers) {
      if (renderer != null)
        renderer.close(); 
    } 
  }
}
