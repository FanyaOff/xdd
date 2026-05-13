package net.minecraft.client.gui.components;

import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ActiveTextCollector;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;

public abstract class AbstractButton extends AbstractWidget.WithInactiveMessage {
  protected static final int TEXT_MARGIN = 2;
  
  private static final WidgetSprites SPRITES = new WidgetSprites(
      Identifier.withDefaultNamespace("widget/button"), 
      Identifier.withDefaultNamespace("widget/button_disabled"), 
      Identifier.withDefaultNamespace("widget/button_highlighted"));
  
  private Supplier<Boolean> overrideRenderHighlightedSprite;
  
  public AbstractButton(int x, int y, int width, int height, Component message) {
    super(x, y, width, height, message);
  }
  
  public abstract void onPress(InputWithModifiers paramInputWithModifiers);
  
  protected final void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
    extractContents(graphics, mouseX, mouseY, a);
    handleCursor(graphics);
  }
  
  protected abstract void extractContents(GuiGraphicsExtractor paramGuiGraphicsExtractor, int paramInt1, int paramInt2, float paramFloat);
  
  protected void extractDefaultLabel(ActiveTextCollector output) {
    extractScrollingStringOverContents(output, getMessage(), 2);
  }
  
  protected final void extractDefaultSprite(GuiGraphicsExtractor graphics) {
    graphics.blitSprite(RenderPipelines.GUI_TEXTURED, SPRITES.get(this.active, (this.overrideRenderHighlightedSprite != null) ? this.overrideRenderHighlightedSprite.get() : isHoveredOrFocused()), getX(), getY(), getWidth(), getHeight(), ARGB.white(this.alpha));
  }
  
  public void onClick(MouseButtonEvent event, boolean doubleClick) {
    onPress(event);
  }
  
  public boolean keyPressed(KeyEvent event) {
    if (!isActive())
      return false; 
    if (event.isSelection()) {
      playDownSound(Minecraft.getInstance().getSoundManager());
      onPress(event);
      return true;
    } 
    return false;
  }
  
  public void setOverrideRenderHighlightedSprite(Supplier<Boolean> overrideRenderHighlightedSprite) {
    this.overrideRenderHighlightedSprite = overrideRenderHighlightedSprite;
  }
}
