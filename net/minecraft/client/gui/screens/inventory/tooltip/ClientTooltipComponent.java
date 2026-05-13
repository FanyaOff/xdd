package net.minecraft.client.gui.screens.inventory.tooltip;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.inventory.tooltip.TooltipComponent;

public interface ClientTooltipComponent {
  static ClientTooltipComponent create(FormattedCharSequence charSequence) {
    return new ClientTextTooltip(charSequence);
  }
  
  static ClientTooltipComponent create(TooltipComponent component) {
    assert false : "Decompilation failed at line #16 -> offsets [0, 91]";
    assert false : "Decompilation failed at line #17 -> offsets [44]";
    assert false : "Decompilation failed at line #18 -> offsets [63]";
    assert false : "Decompilation failed at line #19 -> offsets [81]";
  }
  
  int getHeight(Font paramFont);
  
  int getWidth(Font paramFont);
  
  default boolean showTooltipWithItemInHand() {
    return false;
  }
  
  default void extractText(GuiGraphicsExtractor graphics, Font font, int x, int y) {}
  
  default void extractImage(Font font, int x, int y, int w, int h, GuiGraphicsExtractor graphics) {}
}
