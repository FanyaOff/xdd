package net.minecraft.client.gui.font;

import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4fc;

public interface PlainTextRenderable extends TextRenderable.Styled {
  public static final float DEFAULT_WIDTH = 8.0F;
  
  public static final float DEFAULT_HEIGHT = 8.0F;
  
  public static final float DEFUAULT_ASCENT = 8.0F;
  
  default void render(Matrix4fc pose, VertexConsumer buffer, int packedLightCoords, boolean flat) {
    float frontDepth = 0.0F;
    if (shadowColor() != 0) {
      renderSprite(pose, buffer, packedLightCoords, shadowOffset(), shadowOffset(), 0.0F, shadowColor());
      if (!flat)
        frontDepth += 0.03F; 
    } 
    renderSprite(pose, buffer, packedLightCoords, 0.0F, 0.0F, frontDepth, color());
  }
  
  void renderSprite(Matrix4fc paramMatrix4fc, VertexConsumer paramVertexConsumer, int paramInt1, float paramFloat1, float paramFloat2, float paramFloat3, int paramInt2);
  
  float x();
  
  float y();
  
  int color();
  
  int shadowColor();
  
  float shadowOffset();
  
  default float width() {
    return 8.0F;
  }
  
  default float height() {
    return 8.0F;
  }
  
  default float ascent() {
    return 8.0F;
  }
  
  default float left() {
    return x();
  }
  
  default float right() {
    return left() + width();
  }
  
  default float top() {
    return y() + 7.0F - ascent();
  }
  
  default float bottom() {
    return activeTop() + height();
  }
}
