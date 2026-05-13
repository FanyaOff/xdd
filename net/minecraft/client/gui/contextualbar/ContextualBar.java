package net.minecraft.client.gui.contextualbar;

import com.mojang.blaze3d.platform.Window;
import java.util.Objects;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

public interface ContextualBar {
  public static final int WIDTH = 182;
  
  public static final int HEIGHT = 5;
  
  public static final int MARGIN_BOTTOM = 24;
  
  public static final ContextualBar EMPTY = new ContextualBar() {
      public void extractBackground(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {}
      
      public void extractRenderState(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {}
    };
  
  default int left(Window window) {
    return (window.getGuiScaledWidth() - 182) / 2;
  }
  
  default int top(Window window) {
    return window.getGuiScaledHeight() - 24 - 5;
  }
  
  void extractBackground(GuiGraphicsExtractor paramGuiGraphicsExtractor, DeltaTracker paramDeltaTracker);
  
  void extractRenderState(GuiGraphicsExtractor paramGuiGraphicsExtractor, DeltaTracker paramDeltaTracker);
  
  static void extractExperienceLevel(GuiGraphicsExtractor graphics, Font font, int experienceLevel) {
    Component str = Component.translatable("gui.experience.level", new Object[] { experienceLevel });
    int x = (graphics.guiWidth() - font.width(str)) / 2;
    Objects.requireNonNull(font);
    int y = graphics.guiHeight() - 24 - 9 - 2;
    graphics.text(font, str, x + 1, y, -16777216, false);
    graphics.text(font, str, x - 1, y, -16777216, false);
    graphics.text(font, str, x, y + 1, -16777216, false);
    graphics.text(font, str, x, y - 1, -16777216, false);
    graphics.text(font, str, x, y, -8323296, false);
  }
}
