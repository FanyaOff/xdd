package com.mojang.blaze3d.systems;

import com.mojang.blaze3d.GLFWErrorCapture;
import com.mojang.blaze3d.shaders.GpuDebugOptions;
import com.mojang.blaze3d.shaders.ShaderSource;

public interface GpuBackend {
  String getName();
  
  void setWindowHints();
  
  void handleWindowCreationErrors(GLFWErrorCapture.Error paramError) throws BackendCreationException;
  
  GpuDevice createDevice(long paramLong, ShaderSource paramShaderSource, GpuDebugOptions paramGpuDebugOptions, Runnable paramRunnable) throws BackendCreationException;
}
