package net.minecraft.client.gui.components;

import net.minecraft.client.gui.ComponentPath;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.navigation.FocusNavigationEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.resources.Identifier;

public abstract class ImageWidget extends AbstractWidget {
  private ImageWidget(int x, int y, int width, int height) {
    super(x, y, width, height, CommonComponents.EMPTY);
  }
  
  public static ImageWidget texture(int width, int height, Identifier texture, int textureWidth, int textureHeight) {
    return new Texture(0, 0, width, height, texture, textureWidth, textureHeight);
  }
  
  public static ImageWidget sprite(int width, int height, Identifier sprite) {
    return new Sprite(0, 0, width, height, sprite);
  }
  
  protected void updateWidgetNarration(NarrationElementOutput output) {}
  
  public void playDownSound(SoundManager soundManager) {}
  
  public boolean isActive() {
    return false;
  }
  
  public abstract void updateResource(Identifier paramIdentifier);
  
  public ComponentPath nextFocusPath(FocusNavigationEvent navigationEvent) {
    return null;
  }
  
  private static class Sprite extends ImageWidget {
    private Identifier sprite;
    
    public Sprite(int x, int y, int width, int height, Identifier sprite) {
      super(x, y, width, height);
      this.sprite = sprite;
    }
    
    public void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
      graphics.blitSprite(RenderPipelines.GUI_TEXTURED, this.sprite, getX(), getY(), getWidth(), getHeight());
    }
    
    public void updateResource(Identifier identifier) {
      this.sprite = identifier;
    }
  }
  
  private static class Texture extends ImageWidget {
    private Identifier texture;
    
    private final int textureWidth;
    
    private final int textureHeight;
    
    public Texture(int x, int y, int width, int height, Identifier texture, int textureWidth, int textureHeight) {
      super(x, y, width, height);
      this.texture = texture;
      this.textureWidth = textureWidth;
      this.textureHeight = textureHeight;
    }
    
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
      graphics.blit(RenderPipelines.GUI_TEXTURED, this.texture, getX(), getY(), 0.0F, 0.0F, getWidth(), getHeight(), this.textureWidth, this.textureHeight);
    }
    
    public void updateResource(Identifier identifier) {
      this.texture = identifier;
    }
  }
}
