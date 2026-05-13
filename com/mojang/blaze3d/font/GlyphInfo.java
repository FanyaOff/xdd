package com.mojang.blaze3d.font;

public interface GlyphInfo {
  float getAdvance();
  
  default float getAdvance(boolean bold) {
    return getAdvance() + (bold ? getBoldOffset() : 0.0F);
  }
  
  default float getBoldOffset() {
    return 1.0F;
  }
  
  default float getShadowOffset() {
    return 1.0F;
  }
  
  static GlyphInfo simple(float advance) {
    return () -> advance;
  }
}
