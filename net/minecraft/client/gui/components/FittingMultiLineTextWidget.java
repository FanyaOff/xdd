package net.minecraft.client.gui.components;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

public class FittingMultiLineTextWidget extends AbstractTextAreaWidget {
  private final MultiLineTextWidget multilineWidget;
  
  public FittingMultiLineTextWidget(int x, int y, int width, int height, Component message, Font font) {
    super(x, y, width, height, message, AbstractScrollArea.defaultSettings(9));
    this.multilineWidget = new MultiLineTextWidget(message, font).setMaxWidth(getWidth() - totalInnerPadding());
  }
  
  public void setWidth(int width) {
    super.setWidth(width);
    this.multilineWidget.setMaxWidth(getWidth() - totalInnerPadding());
  }
  
  protected int getInnerHeight() {
    return this.multilineWidget.getHeight();
  }
  
  public void minimizeHeight() {
    if (!showingScrollBar())
      setHeight(getInnerHeight() + totalInnerPadding()); 
  }
  
  protected void extractBackground(GuiGraphicsExtractor graphics) {
    super.extractBackground(graphics);
  }
  
  public boolean showingScrollBar() {
    return scrollable();
  }
  
  protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
    graphics.pose().pushMatrix();
    graphics.pose().translate((float)getInnerLeft(), (float)getInnerTop());
    this.multilineWidget.extractRenderState(graphics, mouseX, mouseY, a);
    graphics.pose().popMatrix();
  }
  
  protected void updateWidgetNarration(NarrationElementOutput output) {
    output.add(NarratedElementType.TITLE, getMessage());
  }
  
  public void setMessage(Component message) {
    super.setMessage(message);
    this.multilineWidget.setMessage(message);
  }
}
