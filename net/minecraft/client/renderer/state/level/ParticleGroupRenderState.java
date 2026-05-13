package net.minecraft.client.renderer.state.level;

import net.minecraft.client.renderer.SubmitNodeCollector;

public interface ParticleGroupRenderState {
  void submit(SubmitNodeCollector paramSubmitNodeCollector, CameraRenderState paramCameraRenderState);
  
  default void clear() {}
}
