package net.minecraft.client.gui.components;

import java.util.Objects;
import java.util.Optional;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.ARGB;

public class FocusableTextWidget extends MultiLineTextWidget {
  public static final int DEFAULT_PADDING = 4;
  
  private final int padding;
  
  private final int maxWidth;
  
  private final boolean alwaysShowBorder;
  
  private final BackgroundFill backgroundFill;
  
  private FocusableTextWidget(Component message, Font font, int padding, int maxWidth, BackgroundFill backgroundFill, boolean alwaysShowBorder) {
    super(message, font);
    this.active = true;
    this.padding = padding;
    this.maxWidth = maxWidth;
    this.alwaysShowBorder = alwaysShowBorder;
    this.backgroundFill = backgroundFill;
    updateWidth();
    updateHeight();
    setCentered(true);
  }
  
  protected void updateWidgetNarration(NarrationElementOutput output) {
    output.add(NarratedElementType.TITLE, getMessage());
  }
  
  public void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
    int borderColor = (this.alwaysShowBorder && !isFocused()) ? ARGB.color(this.alpha, -6250336) : ARGB.white(this.alpha);
    switch (this.backgroundFill.ordinal()) {
      case 0:
        graphics.fill(getX() + 1, getY(), getRight(), getBottom(), ARGB.black(this.alpha));
        break;
      case 1:
        if (isFocused())
          graphics.fill(getX() + 1, getY(), getRight(), getBottom(), ARGB.black(this.alpha)); 
        break;
    } 
    if (isFocused() || this.alwaysShowBorder)
      graphics.outline(getX(), getY(), getWidth(), getHeight(), borderColor); 
    super.extractWidgetRenderState(graphics, mouseX, mouseY, a);
  }
  
  protected int getTextX() {
    return getX() + this.padding;
  }
  
  protected int getTextY() {
    return super.getTextY() + this.padding;
  }
  
  public MultiLineTextWidget setMaxWidth(int maxWidth) {
    return super.setMaxWidth(maxWidth - this.padding * 2);
  }
  
  public int getWidth() {
    return this.width;
  }
  
  public int getHeight() {
    return this.height;
  }
  
  public int getPadding() {
    return this.padding;
  }
  
  public void updateWidth() {
    if (this.maxWidth != -1) {
      setWidth(this.maxWidth);
      setMaxWidth(this.maxWidth);
    } else {
      setWidth(getFont().width(getMessage()) + this.padding * 2);
    } 
  }
  
  public void updateHeight() {
    Objects.requireNonNull(getFont());
    int textHeight = 9 * getFont().split(getMessage(), super.getWidth()).size();
    setHeight(textHeight + this.padding * 2);
  }
  
  public void setMessage(Component message) {
    int width;
    this.message = message;
    if (this.maxWidth != -1) {
      width = this.maxWidth;
    } else {
      width = getFont().width(message) + this.padding * 2;
    } 
    setWidth(width);
    updateHeight();
  }
  
  public void playDownSound(SoundManager soundManager) {}
  
  public boolean keyPressed(KeyEvent event) {
    if (isActive() && event.isSelection()) {
      Optional<Style> clickableStyle = getMessage().visit((style, text) -> 
          (style.getClickEvent() != null) ? Optional.<Style>of(style) : Optional.empty(), Style.EMPTY);
      if (clickableStyle.isPresent() && handleStyleClick(clickableStyle.get()))
        return true; 
    } 
    return super.keyPressed(event);
  }
  
  public static class Builder {
    private final Component message;
    
    private final Font font;
    
    private final int padding;
    
    private int maxWidth = -1;
    
    private boolean alwaysShowBorder = true;
    
    private FocusableTextWidget.BackgroundFill backgroundFill = FocusableTextWidget.BackgroundFill.ALWAYS;
    
    private Builder(Component message, Font font) {
      this(message, font, 4);
    }
    
    private Builder(Component message, Font font, int padding) {
      this.message = message;
      this.font = font;
      this.padding = padding;
    }
    
    public Builder maxWidth(int maxWidth) {
      this.maxWidth = maxWidth;
      return this;
    }
    
    public Builder textWidth(int textWidth) {
      this.maxWidth = textWidth + this.padding * 2;
      return this;
    }
    
    public Builder alwaysShowBorder(boolean alwaysShowBorder) {
      this.alwaysShowBorder = alwaysShowBorder;
      return this;
    }
    
    public Builder backgroundFill(FocusableTextWidget.BackgroundFill backgroundFill) {
      this.backgroundFill = backgroundFill;
      return this;
    }
    
    public FocusableTextWidget build() {
      return new FocusableTextWidget(this.message, this.font, this.padding, this.maxWidth, this.backgroundFill, this.alwaysShowBorder);
    }
  }
  
  public static Builder builder(Component message, Font font) {
    return new Builder(message, font);
  }
  
  public static Builder builder(Component message, Font font, int padding) {
    return new Builder(message, font, padding);
  }
  
  public enum BackgroundFill {
    ALWAYS, ON_FOCUS, NEVER;
  }
}
