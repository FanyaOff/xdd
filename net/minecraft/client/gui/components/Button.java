package net.minecraft.client.gui.components;

import java.util.function.Supplier;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

public abstract class Button extends AbstractButton {
  public static final int SMALL_WIDTH = 120;
  
  public static final int DEFAULT_WIDTH = 150;
  
  public static final int BIG_WIDTH = 200;
  
  public static final int DEFAULT_HEIGHT = 20;
  
  public static final int DEFAULT_SPACING = 8;
  
  protected static final CreateNarration DEFAULT_NARRATION = defaultNarrationSupplier -> defaultNarrationSupplier.get();
  
  protected final OnPress onPress;
  
  protected final CreateNarration createNarration;
  
  public static class Plain extends Button {
    protected Plain(int x, int y, int width, int height, Component message, Button.OnPress onPress, Button.CreateNarration createNarration) {
      super(x, y, width, height, message, onPress, createNarration);
    }
    
    protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
      extractDefaultSprite(graphics);
      extractDefaultLabel(graphics.textRendererForWidget(this, GuiGraphicsExtractor.HoveredTextEffects.NONE));
    }
  }
  
  public static interface CreateNarration {
    MutableComponent createNarrationMessage(Supplier<MutableComponent> param1Supplier);
  }
  
  public static interface OnPress {
    void onPress(Button param1Button);
  }
  
  public static class Builder {
    private final Component message;
    
    private final Button.OnPress onPress;
    
    private Tooltip tooltip;
    
    private int x;
    
    private int y;
    
    private int width = 150;
    
    private int height = 20;
    
    private Button.CreateNarration createNarration = Button.DEFAULT_NARRATION;
    
    public Builder(Component message, Button.OnPress onPress) {
      this.message = message;
      this.onPress = onPress;
    }
    
    public Builder pos(int x, int y) {
      this.x = x;
      this.y = y;
      return this;
    }
    
    public Builder width(int width) {
      this.width = width;
      return this;
    }
    
    public Builder size(int width, int height) {
      this.width = width;
      this.height = height;
      return this;
    }
    
    public Builder bounds(int x, int y, int width, int height) {
      return pos(x, y).size(width, height);
    }
    
    public Builder tooltip(Tooltip tooltip) {
      this.tooltip = tooltip;
      return this;
    }
    
    public Builder createNarration(Button.CreateNarration createNarration) {
      this.createNarration = createNarration;
      return this;
    }
    
    public Button build() {
      Button button = new Button.Plain(this.x, this.y, this.width, this.height, this.message, this.onPress, this.createNarration);
      button.setTooltip(this.tooltip);
      return button;
    }
  }
  
  public static Builder builder(Component message, OnPress onPress) {
    return new Builder(message, onPress);
  }
  
  protected Button(int x, int y, int width, int height, Component message, OnPress onPress, CreateNarration createNarration) {
    super(x, y, width, height, message);
    this.onPress = onPress;
    this.createNarration = createNarration;
  }
  
  public void onPress(InputWithModifiers input) {
    this.onPress.onPress(this);
  }
  
  protected MutableComponent createNarrationMessage() {
    return this.createNarration.createNarrationMessage(() -> super.createNarrationMessage());
  }
  
  public void updateWidgetNarration(NarrationElementOutput output) {
    defaultButtonNarrationText(output);
  }
}
