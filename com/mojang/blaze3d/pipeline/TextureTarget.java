package com.mojang.blaze3d.pipeline;

import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.systems.RenderSystem;

public class TextureTarget extends RenderTarget {
  public TextureTarget(String label, int width, int height, boolean useDepth, GpuFormat format) {
    super(label, useDepth, format);
    RenderSystem.assertOnRenderThread();
    resize(width, height);
  }
}
