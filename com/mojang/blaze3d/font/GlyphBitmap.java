package com.mojang.blaze3d.font;

import com.mojang.blaze3d.textures.GpuTexture;

public interface GlyphBitmap {
  int getPixelWidth();
  
  int getPixelHeight();
  
  void upload(int paramInt1, int paramInt2, GpuTexture paramGpuTexture);
  
  boolean isColored();
  
  float getOversample();
  
  default float getLeft() {
    return getBearingLeft();
  }
  
  default float getRight() {
    return getLeft() + (float)getPixelWidth() / getOversample();
  }
  
  default float getTop() {
    return 7.0F - getBearingTop();
  }
  
  default float getBottom() {
    return getTop() + (float)getPixelHeight() / getOversample();
  }
  
  default float getBearingLeft() {
    return 0.0F;
  }
  
  default float getBearingTop() {
    return 7.0F;
  }
}
