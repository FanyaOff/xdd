package net.minecraft.client.gui.font;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.joml.Matrix4fc;

public interface TextRenderable {
  void render(Matrix4fc paramMatrix4fc, VertexConsumer paramVertexConsumer, int paramInt, boolean paramBoolean);
  
  RenderType renderType(Font.DisplayMode paramDisplayMode);
  
  GpuTextureView textureView();
  
  RenderPipeline guiPipeline();
  
  float left();
  
  float top();
  
  float right();
  
  float bottom();
  
  public static interface Styled extends TextRenderable, ActiveArea {
    default float activeLeft() {
      return left();
    }
    
    default float activeTop() {
      return top();
    }
    
    default float activeRight() {
      return right();
    }
    
    default float activeBottom() {
      return bottom();
    }
  }
}
