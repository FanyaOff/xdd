package net.minecraft.client.gui.components;

import java.util.Objects;
import net.minecraft.client.gui.ActiveTextCollector;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;

public class StringWidget extends AbstractStringWidget {
  private static final int TEXT_MARGIN = 2;
  
  private int maxWidth = 0;
  
  private int cachedWidth = 0;
  
  private boolean cachedWidthDirty = true;
  
  private TextOverflow textOverflow = TextOverflow.CLAMPED;
  
  public StringWidget(Component message, Font font) {
    this(0, 0, font.width(message.getVisualOrderText()), 9, message, font);
  }
  
  public StringWidget(int width, int height, Component message, Font font) {
    this(0, 0, width, height, message, font);
  }
  
  public StringWidget(int x, int y, int width, int height, Component message, Font font) {
    super(x, y, width, height, message, font);
    this.active = false;
  }
  
  public void setMessage(Component message) {
    super.setMessage(message);
    this.cachedWidthDirty = true;
  }
  
  public StringWidget setMaxWidth(int maxWidth) {
    return setMaxWidth(maxWidth, TextOverflow.CLAMPED);
  }
  
  public StringWidget setMaxWidth(int maxWidth, TextOverflow textOverflow) {
    this.maxWidth = maxWidth;
    this.textOverflow = textOverflow;
    return this;
  }
  
  public int getWidth() {
    if (this.maxWidth > 0) {
      if (this.cachedWidthDirty) {
        this.cachedWidth = Math.min(this.maxWidth, getFont().width(getMessage().getVisualOrderText()));
        this.cachedWidthDirty = false;
      } 
      return this.cachedWidth;
    } 
    return super.getWidth();
  }
  
  public void visitLines(ActiveTextCollector output) {
    Component message = getMessage();
    Font font = getFont();
    int maxWidth = (this.maxWidth > 0) ? this.maxWidth : getWidth();
    int textWidth = font.width(message);
    int x = getX();
    Objects.requireNonNull(font);
    int y = getY() + (getHeight() - 9) / 2;
    boolean textOverflow = (textWidth > maxWidth);
    if (textOverflow) {
      switch (this.textOverflow.ordinal()) {
        case 0:
          output.accept(x, y, ComponentRenderUtils.clipText(message, font, maxWidth));
          break;
        case 1:
          extractScrollingStringOverContents(output, message, 2);
          break;
      } 
    } else {
      output.accept(x, y, message.getVisualOrderText());
    } 
  }
  
  public enum TextOverflow {
    CLAMPED, SCROLLING;
  }
}
