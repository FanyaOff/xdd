package net.minecraft.client.renderer.feature.phase;

import java.util.Collection;
import net.minecraft.client.renderer.feature.FeatureRendererType;
import net.minecraft.client.renderer.feature.submit.SubmitNode;

public interface FeatureRenderPhase<Submit extends SubmitNode> {
  void submit(Submit paramSubmit);
  
  void sortInto(Output paramOutput);
  
  boolean isEmpty();
  
  @FunctionalInterface
  public static interface Output {
    void accept(SubmitNode param1SubmitNode, boolean param1Boolean);
    
    default <Submit extends SubmitNode> void acceptFeatureGroup(FeatureRendererType<Submit> featureType, Collection<Submit> submits, boolean strictlyOrdered) {
      for (Submit submit : (Iterable<Submit>)submits) {
        if (submit.featureType() != featureType)
          throw new IllegalArgumentException(String.valueOf(submit) + " was not of feature type " + String.valueOf(submit)); 
        accept(submit, strictlyOrdered);
      } 
    }
  }
}
