package net.minecraft.client.gui.components;

import java.util.Objects;
import net.minecraft.client.gui.ComponentPath;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.navigation.FocusNavigationEvent;
import net.minecraft.client.gui.screens.LoadingDotsText;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;

public class LoadingDotsWidget extends AbstractWidget {
  private static final int Y_PADDING = 2;
  
  private final Font font;
  
  public LoadingDotsWidget(Font font, Component message) {
    super(0, 0, font.width(message), 2 + 9 + 6 + 9 + 2, message);
    this.font = font;
  }
  
  protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
    int centerX = getX() + getWidth() / 2;
    Component message = getMessage();
    graphics.text(this.font, message, centerX - this.font.width(message) / 2, getY() + 2, -1);
    String dots = LoadingDotsText.get(Util.getMillis());
    Objects.requireNonNull(this.font);
    graphics.text(this.font, dots, centerX - this.font.width(dots) / 2, getBottom() - 9 - 2, -8355712);
  }
  
  protected void updateWidgetNarration(NarrationElementOutput output) {}
  
  public void playDownSound(SoundManager soundManager) {}
  
  public boolean isActive() {
    return false;
  }
  
  public ComponentPath nextFocusPath(FocusNavigationEvent navigationEvent) {
    return null;
  }
}
