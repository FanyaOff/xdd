package net.minecraft.client.gui.spectator;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

public interface SpectatorMenuItem {
  void selectItem(SpectatorMenu paramSpectatorMenu);
  
  Component getName();
  
  void extractIcon(GuiGraphicsExtractor paramGuiGraphicsExtractor, float paramFloat1, float paramFloat2);
  
  boolean isEnabled();
}
