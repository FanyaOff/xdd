package net.minecraft.client.gui.components;

import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;

public class Checkbox extends AbstractButton {
  private static final Identifier CHECKBOX_SELECTED_HIGHLIGHTED_SPRITE = Identifier.withDefaultNamespace("widget/checkbox_selected_highlighted");
  
  private static final Identifier CHECKBOX_SELECTED_SPRITE = Identifier.withDefaultNamespace("widget/checkbox_selected");
  
  private static final Identifier CHECKBOX_HIGHLIGHTED_SPRITE = Identifier.withDefaultNamespace("widget/checkbox_highlighted");
  
  private static final Identifier CHECKBOX_SPRITE = Identifier.withDefaultNamespace("widget/checkbox");
  
  private static final int SPACING = 4;
  
  private static final int ROWS = 2;
  
  private static final int BOX_PADDING = 8;
  
  private boolean selected;
  
  private final OnValueChange onValueChange;
  
  private final MultiLineTextWidget textWidget;
  
  public static interface OnValueChange {
    public static final OnValueChange NOP = (checkbox, value) -> {
      
      };
    
    void onValueChange(Checkbox param1Checkbox, boolean param1Boolean);
  }
  
  public static class Builder {
    private final Component message;
    
    private final Font font;
    
    private int maxWidth;
    
    private int x = 0;
    
    private int y = 0;
    
    private Checkbox.OnValueChange onValueChange = Checkbox.OnValueChange.NOP;
    
    private boolean selected = false;
    
    private OptionInstance<Boolean> option = null;
    
    private Tooltip tooltip = null;
    
    private Builder(Component message, Font font) {
      this.message = message;
      this.font = font;
      this.maxWidth = Checkbox.getDefaultWidth(message, font);
    }
    
    public Builder pos(int x, int y) {
      this.x = x;
      this.y = y;
      return this;
    }
    
    public Builder onValueChange(Checkbox.OnValueChange onValueChange) {
      this.onValueChange = onValueChange;
      return this;
    }
    
    public Builder selected(boolean selected) {
      this.selected = selected;
      this.option = null;
      return this;
    }
    
    public Builder selected(OptionInstance<Boolean> option) {
      this.option = option;
      this.selected = option.get();
      return this;
    }
    
    public Builder tooltip(Tooltip tooltip) {
      this.tooltip = tooltip;
      return this;
    }
    
    public Builder maxWidth(int maxWidth) {
      this.maxWidth = maxWidth;
      return this;
    }
    
    public Checkbox build() {
      Checkbox.OnValueChange onChange = (this.option == null) ? this.onValueChange : ((checkbox, value) -> {
          this.option.set(Boolean.valueOf(value));
          this.onValueChange.onValueChange(checkbox, value);
        });
      Checkbox box = new Checkbox(this.x, this.y, this.maxWidth, this.message, this.font, this.selected, onChange);
      if (box.overflowsRowLimit(this.font))
        box.setTooltip(this.tooltip); 
      return box;
    }
  }
  
  private Checkbox(int x, int y, int maxWidth, Component message, Font font, boolean selected, OnValueChange onValueChange) {
    super(x, y, 0, 0, message);
    this.textWidget = new MultiLineTextWidget(message, font);
    this.textWidget.setMaxRows(2);
    this.width = adjustWidth(maxWidth, font);
    this.height = getAdjustedHeight(font);
    this.selected = selected;
    this.onValueChange = onValueChange;
  }
  
  public int adjustWidth(int maxWidth, Font font) {
    this.width = getAdjustedWidth(maxWidth, getMessage(), font);
    this.textWidget.setMaxWidth(this.width);
    return this.width;
  }
  
  private int getAdjustedWidth(int maxWidth, Component message, Font font) {
    return Math.min(getDefaultWidth(message, font), maxWidth);
  }
  
  private int getAdjustedHeight(Font font) {
    return Math.max(getBoxSize(font), this.textWidget.getHeight());
  }
  
  private static int getDefaultWidth(Component message, Font font) {
    return getBoxSize(font) + 4 + font.width(message);
  }
  
  private boolean overflowsRowLimit(Font font) {
    return (font.getSplitter().splitLines(this.textWidget.getMessage(), this.width, Style.EMPTY).size() > 2);
  }
  
  public static Builder builder(Component message, Font font) {
    return new Builder(message, font);
  }
  
  public static int getBoxSize(Font font) {
    Objects.requireNonNull(font);
    return 9 + 8;
  }
  
  public void onPress(InputWithModifiers input) {
    this.selected = !this.selected;
    this.onValueChange.onValueChange(this, this.selected);
  }
  
  public boolean selected() {
    return this.selected;
  }
  
  public void updateWidgetNarration(NarrationElementOutput output) {
    output.add(NarratedElementType.TITLE, createNarrationMessage());
    if (this.active)
      if (isFocused()) {
        output.add(NarratedElementType.USAGE, Component.translatable(this.selected ? "narration.checkbox.usage.focused.uncheck" : "narration.checkbox.usage.focused.check"));
      } else {
        output.add(NarratedElementType.USAGE, Component.translatable(this.selected ? "narration.checkbox.usage.hovered.uncheck" : "narration.checkbox.usage.hovered.check"));
      }  
  }
  
  public void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
    Identifier sprite;
    Minecraft minecraft = Minecraft.getInstance();
    Font font = minecraft.font;
    if (this.selected) {
      sprite = isFocused() ? CHECKBOX_SELECTED_HIGHLIGHTED_SPRITE : CHECKBOX_SELECTED_SPRITE;
    } else {
      sprite = isFocused() ? CHECKBOX_HIGHLIGHTED_SPRITE : CHECKBOX_SPRITE;
    } 
    int boxSize = getBoxSize(font);
    graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, getX(), getY(), boxSize, boxSize, ARGB.white(this.alpha));
    int textX = getX() + boxSize + 4;
    int textY = getY() + boxSize / 2 - this.textWidget.getHeight() / 2;
    this.textWidget.setPosition(textX, textY);
    this.textWidget.visitLines(graphics.textRendererForWidget(this, GuiGraphicsExtractor.HoveredTextEffects.notClickable(isHovered())));
  }
}
