package net.minecraft.client.gui.screens;

import java.util.Objects;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.FocusableTextWidget;
import net.minecraft.network.chat.Component;

public class GenericMessageScreen extends Screen {
  private FocusableTextWidget textWidget;
  
  public GenericMessageScreen(Component title) {
    super(title);
  }
  
  protected void init() {
    this.textWidget = addRenderableWidget(FocusableTextWidget.builder(this.title, this.font, 12).textWidth(this.font.width(this.title)).build());
    repositionElements();
  }
  
  protected void repositionElements() {
    if (this.textWidget != null) {
      Objects.requireNonNull(this.font);
      this.textWidget.setPosition(this.width / 2 - this.textWidget.getWidth() / 2, this.height / 2 - 9 / 2);
    } 
  }
  
  public boolean shouldCloseOnEsc() {
    return false;
  }
  
  protected boolean shouldNarrateNavigation() {
    return false;
  }
  
  public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
    extractPanorama(graphics, a);
    extractBlurredBackground(graphics);
    extractMenuBackground(graphics);
  }
}
