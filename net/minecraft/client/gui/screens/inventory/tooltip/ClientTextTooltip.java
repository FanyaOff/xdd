package net.minecraft.client.gui.screens.inventory.tooltip;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.FormattedCharSequence;

public class ClientTextTooltip implements ClientTooltipComponent {
  private final FormattedCharSequence text;
  
  public ClientTextTooltip(FormattedCharSequence text) {
    this.text = text;
  }
  
  public int getWidth(Font font) {
    return font.width(this.text);
  }
  
  public int getHeight(Font font) {
    return 10;
  }
  
  public void extractText(GuiGraphicsExtractor graphics, Font font, int x, int y) {
    graphics.text(font, this.text, x, y, -1, true);
  }
}
