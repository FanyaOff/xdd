package net.minecraft.client.gui.components;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public abstract class AbstractTextAreaWidget extends AbstractScrollArea {
  private static final WidgetSprites BACKGROUND_SPRITES = new WidgetSprites(Identifier.withDefaultNamespace("widget/text_field"), Identifier.withDefaultNamespace("widget/text_field_highlighted"));
  
  private static final int INNER_PADDING = 4;
  
  public static final int DEFAULT_TOTAL_PADDING = 8;
  
  private boolean showBackground = true;
  
  private boolean showDecorations = true;
  
  public AbstractTextAreaWidget(int x, int y, int width, int height, Component narration, AbstractScrollArea.ScrollbarSettings scrollbarSettings) {
    super(x, y, width, height, narration, scrollbarSettings);
  }
  
  public AbstractTextAreaWidget(int x, int y, int width, int height, Component narration, AbstractScrollArea.ScrollbarSettings scrollbarSettings, boolean showBackground, boolean showDecorations) {
    this(x, y, width, height, narration, scrollbarSettings);
    this.showBackground = showBackground;
    this.showDecorations = showDecorations;
  }
  
  public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
    boolean scrolling = updateScrolling(event);
    return (super.mouseClicked(event, doubleClick) || scrolling);
  }
  
  public boolean keyPressed(KeyEvent event) {
    boolean isUp = event.isUp();
    boolean isDown = event.isDown();
    if (isUp || isDown) {
      double previousScrollAmount = scrollAmount();
      setScrollAmount(scrollAmount() + (double)(isUp ? -1 : true) * scrollRate());
      if (previousScrollAmount != scrollAmount())
        return true; 
    } 
    return super.keyPressed(event);
  }
  
  public void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
    if (!this.visible)
      return; 
    if (this.showBackground)
      extractBackground(graphics); 
    graphics.enableScissor(getX() + 1, getY() + 1, getX() + this.width - 1, getY() + this.height - 1);
    graphics.pose().pushMatrix();
    graphics.pose().translate(0.0F, (float)-scrollAmount());
    extractContents(graphics, mouseX, mouseY, a);
    graphics.pose().popMatrix();
    graphics.disableScissor();
    extractScrollbar(graphics, mouseX, mouseY);
    if (this.showDecorations)
      extractDecorations(graphics); 
  }
  
  protected void extractDecorations(GuiGraphicsExtractor graphics) {}
  
  protected int innerPadding() {
    return 4;
  }
  
  protected int totalInnerPadding() {
    return innerPadding() * 2;
  }
  
  public boolean isMouseOver(double mouseX, double mouseY) {
    return (this.active && this.visible && mouseX >= (double)getX() && mouseY >= (double)getY() && mouseX < (double)(getRight() + scrollbarWidth()) && mouseY < (double)getBottom());
  }
  
  protected int scrollBarX() {
    return getRight();
  }
  
  protected int contentHeight() {
    return getInnerHeight() + totalInnerPadding();
  }
  
  protected void extractBackground(GuiGraphicsExtractor graphics) {
    extractBorder(graphics, getX(), getY(), getWidth(), getHeight());
  }
  
  protected void extractBorder(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
    Identifier sprite = BACKGROUND_SPRITES.get(isActive(), isFocused());
    graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y, width, height);
  }
  
  protected boolean withinContentAreaTopBottom(int top, int bottom) {
    return ((double)bottom - scrollAmount() >= (double)getY() && (double)top - scrollAmount() <= (double)(getY() + this.height));
  }
  
  protected abstract int getInnerHeight();
  
  protected abstract void extractContents(GuiGraphicsExtractor paramGuiGraphicsExtractor, int paramInt1, int paramInt2, float paramFloat);
  
  protected int getInnerLeft() {
    return getX() + innerPadding();
  }
  
  protected int getInnerTop() {
    return getY() + innerPadding();
  }
  
  public void playDownSound(SoundManager soundManager) {}
}
