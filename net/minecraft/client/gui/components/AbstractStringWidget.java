package net.minecraft.client.gui.components;

import java.util.function.Consumer;
import net.minecraft.client.gui.ActiveTextCollector;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;

public abstract class AbstractStringWidget extends AbstractWidget {
  private Consumer<Style> componentClickHandler = null;
  
  private final Font font;
  
  public AbstractStringWidget(int x, int y, int width, int height, Component message, Font font) {
    super(x, y, width, height, message);
    this.font = font;
  }
  
  public abstract void visitLines(ActiveTextCollector paramActiveTextCollector);
  
  public void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
    GuiGraphicsExtractor.HoveredTextEffects effects;
    if (isHovered()) {
      if (this.componentClickHandler != null) {
        effects = GuiGraphicsExtractor.HoveredTextEffects.TOOLTIP_AND_CURSOR;
      } else {
        effects = GuiGraphicsExtractor.HoveredTextEffects.TOOLTIP_ONLY;
      } 
    } else {
      effects = GuiGraphicsExtractor.HoveredTextEffects.NONE;
    } 
    visitLines(graphics.textRendererForWidget(this, effects));
  }
  
  public void onClick(MouseButtonEvent event, boolean doubleClick) {
    if (this.componentClickHandler != null) {
      ActiveTextCollector.ClickableStyleFinder finder = new ActiveTextCollector.ClickableStyleFinder(getFont(), (int)event.x(), (int)event.y());
      visitLines(finder);
      Style clickedStyle = finder.result();
      if (clickedStyle != null) {
        this.componentClickHandler.accept(clickedStyle);
        return;
      } 
    } 
    super.onClick(event, doubleClick);
  }
  
  protected void updateWidgetNarration(NarrationElementOutput output) {}
  
  protected final Font getFont() {
    return this.font;
  }
  
  public void setMessage(Component message) {
    super.setMessage(message);
    setWidth(getFont().width(message.getVisualOrderText()));
  }
  
  public AbstractStringWidget setComponentClickHandler(Consumer<Style> clickEventConsumer) {
    this.componentClickHandler = clickEventConsumer;
    return this;
  }
  
  protected boolean handleStyleClick(Style style) {
    if (this.componentClickHandler != null && style.getClickEvent() != null) {
      this.componentClickHandler.accept(style);
      return true;
    } 
    return false;
  }
}
