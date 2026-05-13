package net.minecraft.client.gui.components;

import com.mojang.blaze3d.platform.cursor.CursorTypes;
import net.minecraft.client.InputType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;

public abstract class AbstractSliderButton extends AbstractWidget.WithInactiveMessage {
  private static final Identifier SLIDER_SPRITE = Identifier.withDefaultNamespace("widget/slider");
  
  private static final Identifier HIGHLIGHTED_SPRITE = Identifier.withDefaultNamespace("widget/slider_highlighted");
  
  private static final Identifier SLIDER_HANDLE_SPRITE = Identifier.withDefaultNamespace("widget/slider_handle");
  
  private static final Identifier SLIDER_HANDLE_HIGHLIGHTED_SPRITE = Identifier.withDefaultNamespace("widget/slider_handle_highlighted");
  
  protected static final int TEXT_MARGIN = 2;
  
  public static final int DEFAULT_HEIGHT = 20;
  
  protected static final int HANDLE_WIDTH = 8;
  
  private static final int HANDLE_HALF_WIDTH = 4;
  
  protected double value;
  
  protected boolean canChangeValue;
  
  private boolean dragging;
  
  public AbstractSliderButton(int x, int y, int width, int height, Component message, double initialValue) {
    super(x, y, width, height, message);
    this.value = initialValue;
  }
  
  private Identifier getSprite() {
    if (isActive() && isFocused() && !this.canChangeValue)
      return HIGHLIGHTED_SPRITE; 
    return SLIDER_SPRITE;
  }
  
  private Identifier getHandleSprite() {
    if (isActive() && (this.isHovered || this.canChangeValue))
      return SLIDER_HANDLE_HIGHLIGHTED_SPRITE; 
    return SLIDER_HANDLE_SPRITE;
  }
  
  protected MutableComponent createNarrationMessage() {
    return Component.translatable("gui.narrate.slider", new Object[] { getMessage() });
  }
  
  public void updateWidgetNarration(NarrationElementOutput output) {
    output.add(NarratedElementType.TITLE, createNarrationMessage());
    if (this.active)
      if (isFocused()) {
        if (this.canChangeValue) {
          output.add(NarratedElementType.USAGE, Component.translatable("narration.slider.usage.focused"));
        } else {
          output.add(NarratedElementType.USAGE, Component.translatable("narration.slider.usage.focused.keyboard_cannot_change_value"));
        } 
      } else {
        output.add(NarratedElementType.USAGE, Component.translatable("narration.slider.usage.hovered"));
      }  
  }
  
  public void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
    graphics.blitSprite(RenderPipelines.GUI_TEXTURED, getSprite(), getX(), getY(), getWidth(), getHeight(), ARGB.white(this.alpha));
    graphics.blitSprite(RenderPipelines.GUI_TEXTURED, getHandleSprite(), getX() + (int)(this.value * (double)(this.width - 8)), getY(), 8, getHeight(), ARGB.white(this.alpha));
    extractScrollingStringOverContents(graphics.textRendererForWidget(this, GuiGraphicsExtractor.HoveredTextEffects.NONE), getMessage(), 2);
    handleCursor(graphics);
  }
  
  protected void handleCursor(GuiGraphicsExtractor graphics) {
    if (isHovered())
      graphics.requestCursor(isActive() ? (this.dragging ? CursorTypes.RESIZE_EW : CursorTypes.POINTING_HAND) : CursorTypes.NOT_ALLOWED); 
  }
  
  public void onClick(MouseButtonEvent event, boolean doubleClick) {
    this.dragging = this.active;
    setValueFromMouse(event);
  }
  
  public void setFocused(boolean focused) {
    super.setFocused(focused);
    if (!focused) {
      this.canChangeValue = false;
      return;
    } 
    InputType lastInputType = Minecraft.getInstance().getLastInputType();
    if (lastInputType == InputType.MOUSE || lastInputType == InputType.KEYBOARD_TAB)
      this.canChangeValue = true; 
  }
  
  public boolean keyPressed(KeyEvent event) {
    if (event.isSelection()) {
      this.canChangeValue = !this.canChangeValue;
      return true;
    } 
    if (this.canChangeValue) {
      boolean left = event.isLeft();
      boolean right = event.isRight();
      if (left || right) {
        float direction = left ? -1.0F : 1.0F;
        setValue(this.value + (double)(direction / (float)(this.width - 8)));
        return true;
      } 
    } 
    return false;
  }
  
  private void setValueFromMouse(MouseButtonEvent event) {
    setValue((event.x() - (double)(getX() + 4)) / (double)(this.width - 8));
  }
  
  protected void setValue(double newValue) {
    double oldValue = this.value;
    this.value = Mth.clamp(newValue, 0.0D, 1.0D);
    if (oldValue != this.value)
      applyValue(); 
    updateMessage();
  }
  
  protected void onDrag(MouseButtonEvent event, double dx, double dy) {
    setValueFromMouse(event);
    super.onDrag(event, dx, dy);
  }
  
  public void playDownSound(SoundManager soundManager) {}
  
  public void onRelease(MouseButtonEvent event) {
    this.dragging = false;
    super.playDownSound(Minecraft.getInstance().getSoundManager());
  }
  
  protected abstract void updateMessage();
  
  protected abstract void applyValue();
}
