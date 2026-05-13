package net.minecraft.client.renderer.feature.phase;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.SharedConstants;
import net.minecraft.client.renderer.feature.FeatureRendererType;
import net.minecraft.client.renderer.feature.submit.BatchableSubmit;
import net.minecraft.client.renderer.feature.submit.SubmitNode;
import net.minecraft.util.Mth;
import org.apache.commons.lang3.ArrayUtils;

public class SimpleFeatureRenderPhase implements FeatureRenderPhase<SubmitNode> {
  private FeatureSubmits<?>[] submitsByFeature = new FeatureSubmits[0];
  
  public void submit(SubmitNode submit) {
    FeatureRendererType<? extends SubmitNode> type = submit.featureType();
    if (this.submitsByFeature.length <= type.id())
      this.submitsByFeature = Arrays.<FeatureSubmits>copyOf(this.submitsByFeature, Mth.roundToward(type.id() + 1, 16)); 
    FeatureSubmits<?> submits = this.submitsByFeature[type.id()];
    if (submits == null) {
      submits = new FeatureSubmits<>(type);
      this.submitsByFeature[type.id()] = submits;
    } 
    submits.addUnchecked(submit);
  }
  
  public void sortInto(FeatureRenderPhase.Output output) {
    for (FeatureSubmits<?> submits : (FeatureSubmits[])SimpleFeatureRenderPhase.<FeatureSubmits>maybeShuffle(this.submitsByFeature)) {
      if (submits != null)
        sortFeatureInto(output, (FeatureSubmits)submits); 
    } 
    clear();
  }
  
  private static <Submit extends SubmitNode> void sortFeatureInto(FeatureRenderPhase.Output output, FeatureSubmits<Submit> submits) {
    output.acceptFeatureGroup(submits.featureType, maybeShuffle(submits.unbatched), false);
    for (List<Submit> batch : (Iterable<List<Submit>>)maybeShuffle(submits.batches.values()))
      output.acceptFeatureGroup(submits.featureType, maybeShuffle(batch), false); 
  }
  
  private static <V> Collection<V> maybeShuffle(Collection<V> collection) {
    if (SharedConstants.DEBUG_SHUFFLE_MODELS) {
      List<V> shuffled = new ArrayList<>(collection);
      Collections.shuffle(shuffled);
      return shuffled;
    } 
    return collection;
  }
  
  private static <V> V[] maybeShuffle(V[] array) {
    if (SharedConstants.DEBUG_SHUFFLE_MODELS) {
      V[] shuffled = Arrays.copyOf(array, array.length);
      ArrayUtils.shuffle(shuffled);
      return shuffled;
    } 
    return array;
  }
  
  public void clear() {
    for (int i = 0; i < this.submitsByFeature.length; i++) {
      FeatureSubmits<?> submits = this.submitsByFeature[i];
      if (submits != null)
        if (submits.isEmpty()) {
          this.submitsByFeature[i] = null;
        } else {
          submits.clear();
        }  
    } 
  }
  
  public boolean isEmpty() {
    for (FeatureSubmits<?> submits : this.submitsByFeature) {
      if (submits != null && !submits.isEmpty())
        return false; 
    } 
    return true;
  }
  
  private static class FeatureSubmits<Submit extends SubmitNode> {
    private final FeatureRendererType<Submit> featureType;
    
    private final List<Submit> unbatched = new ArrayList<>();
    
    private final Map<Object, List<Submit>> batches = new HashMap<>();
    
    private FeatureSubmits(FeatureRendererType<Submit> featureType) {
      this.featureType = featureType;
    }
    
    public void addUnchecked(SubmitNode submit) {
      add((Submit)submit);
    }
    
    public void add(Submit submit) {
      Object key = batchKey(submit);
      if (key == null) {
        this.unbatched.add(submit);
      } else {
        this.batches.computeIfAbsent(key, param1Object -> new ArrayList()).add(submit);
      } 
    }
    
    private static Object batchKey(SubmitNode submit) {
      if (submit instanceof BatchableSubmit) {
        BatchableSubmit batchable = (BatchableSubmit)submit;
        return batchable.batchKey();
      } 
      return null;
    }
    
    public boolean isEmpty() {
      if (!this.unbatched.isEmpty())
        return false; 
      for (List<Submit> submits : this.batches.values()) {
        if (!submits.isEmpty())
          return false; 
      } 
      return true;
    }
    
    public void clear() {
      this.unbatched.clear();
      this.batches.values().removeIf(submits -> {
            if (submits.isEmpty())
              return true; 
            submits.clear();
            return false;
          });
    }
  }
}
