package net.minecraft.client.gui.screens.friends;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ActiveTextCollector;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.TabButton;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.gui.components.tabs.Tab;
import net.minecraft.client.gui.components.tabs.TabManager;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

class FriendsOverlayTabButton extends TabButton {
  public FriendsOverlayTabButton(TabManager tabManager, Tab tab, int width, int height) {
    super(tabManager, tab, width, height);
  }
  
  private final WidgetSprites sprites = new WidgetSprites(
      Identifier.withDefaultNamespace("friends/button"), 
      Identifier.withDefaultNamespace("friends/button_disabled"), 
      Identifier.withDefaultNamespace("friends/button_highlighted"), 
      Identifier.withDefaultNamespace("friends/button_highlighted"));
  
  private static final int SELECTED_OFFSET = 1;
  
  private static final int TEXT_MARGIN = 1;
  
  private static final int UNDERLINE_HEIGHT = 1;
  
  private static final int UNDERLINE_MARGIN_X = 4;
  
  private static final int UNDERLINE_MARGIN_BOTTOM = 2;
  
  public void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
    graphics.blitSprite(RenderPipelines.GUI_TEXTURED, this.sprites.get(isSelected(), isHoveredOrFocused()), getX(), getY(), this.width, this.height);
    Font font = (Minecraft.getInstance()).font;
    int underlineColor = this.active ? -1 : -6250336;
    if (isSelected())
      renderFocusUnderline(graphics, font, underlineColor); 
    renderLabel(graphics.textRendererForWidget(this, GuiGraphicsExtractor.HoveredTextEffects.NONE));
    handleCursor(graphics);
  }
  
  private void renderLabel(ActiveTextCollector output) {
    int left = getX() + 1;
    int top = getY() + (isSelected() ? 0 : 1);
    int right = getX() + getWidth() - 1;
    int bottom = getY() + getHeight();
    output.acceptScrollingWithDefaultCenter(getMessage(), left, right, top, bottom);
  }
  
  private void renderFocusUnderline(GuiGraphicsExtractor graphics, Font font, int color) {
    int width = Math.min(font.width(getMessage()), getWidth() - 4);
    int left = getX() + (getWidth() - width) / 2;
    int top = getY() + getHeight() - 2;
    graphics.fill(left, top, left + width, top + 1, color);
  }
}
