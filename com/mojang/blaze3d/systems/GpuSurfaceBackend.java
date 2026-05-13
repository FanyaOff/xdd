package com.mojang.blaze3d.systems;

import com.mojang.blaze3d.textures.GpuTextureView;
import java.util.Collection;

public interface GpuSurfaceBackend extends AutoCloseable {
  void configure(GpuSurface.Configuration paramConfiguration) throws SurfaceException;
  
  boolean isSuboptimal();
  
  void acquireNextTexture() throws SurfaceException;
  
  void blitFromTexture(CommandEncoderBackend paramCommandEncoderBackend, GpuTextureView paramGpuTextureView);
  
  void present();
  
  void close();
  
  Collection<GpuSurface.PresentMode> supportedPresentModes();
}
