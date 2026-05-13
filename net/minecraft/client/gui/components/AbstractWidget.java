package net.minecraft.client.gui.components;

import com.mojang.blaze3d.platform.cursor.CursorTypes;
import java.time.Duration;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ActiveTextCollector;
import net.minecraft.client.gui.ComponentPath;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.layouts.LayoutElement;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.navigation.FocusNavigationEvent;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.sounds.SoundEvents;

public abstract class AbstractWidget implements LayoutElement, Renderable, GuiEventListener, NarratableEntry {
  protected int width;
  
  protected int height;
  
  private int x;
  
  private int y;
  
  protected Component message;
  
  protected boolean isHovered;
  
  public boolean active = true;
  
  public boolean visible = true;
  
  protected float alpha = 1.0F;
  
  private int tabOrderGroup;
  
  private boolean focused;
  
  private final WidgetTooltipHolder tooltip = new WidgetTooltipHolder();
  
  public AbstractWidget(int x, int y, int width, int height, Component message) {
    this.x = x;
    this.y = y;
    this.width = width;
    this.height = height;
    this.message = message;
  }
  
  public int getHeight() {
    return this.height;
  }
  
  public final void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
    if (!this.visible)
      return; 
    this.isHovered = (graphics.containsPointInScissor(mouseX, mouseY) && areCoordinatesInRectangle((double)mouseX, (double)mouseY));
    extractWidgetRenderState(graphics, mouseX, mouseY, a);
    extractTooltipForNextRenderPass(graphics, mouseX, mouseY);
  }
  
  protected void extractTooltipForNextRenderPass(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
    this.tooltip.refreshTooltipForNextRenderPass(graphics, mouseX, mouseY, isHovered(), isFocused(), getRectangle());
  }
  
  protected void handleCursor(GuiGraphicsExtractor graphics) {
    if (isHovered())
      graphics.requestCursor(isActive() ? CursorTypes.POINTING_HAND : CursorTypes.NOT_ALLOWED); 
  }
  
  public void setTooltip(Tooltip tooltip) {
    this.tooltip.set(tooltip);
  }
  
  public void setTooltipDelay(Duration delay) {
    this.tooltip.setDelay(delay);
  }
  
  protected MutableComponent createNarrationMessage() {
    return wrapDefaultNarrationMessage(getMessage());
  }
  
  public static MutableComponent wrapDefaultNarrationMessage(Component message) {
    return Component.translatable("gui.narrate.button", new Object[] { message });
  }
  
  protected abstract void extractWidgetRenderState(GuiGraphicsExtractor paramGuiGraphicsExtractor, int paramInt1, int paramInt2, float paramFloat);
  
  protected void extractScrollingStringOverContents(ActiveTextCollector output, Component message, int margin) {
    int left = getX() + margin;
    int right = getX() + getWidth() - margin;
    int top = getY();
    int bottom = getY() + getHeight();
    output.acceptScrollingWithDefaultCenter(message, left, right, top, bottom);
  }
  
  public void onClick(MouseButtonEvent event, boolean doubleClick) {}
  
  public void onRelease(MouseButtonEvent event) {}
  
  protected void onDrag(MouseButtonEvent event, double dx, double dy) {}
  
  public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
    if (!isActive())
      return false; 
    if (isValidClickButton(event.buttonInfo())) {
      boolean isMouseOver = isMouseOver(event.x(), event.y());
      if (isMouseOver) {
        playDownSound(Minecraft.getInstance().getSoundManager());
        onClick(event, doubleClick);
        return true;
      } 
    } 
    return false;
  }
  
  public boolean mouseReleased(MouseButtonEvent event) {
    if (isValidClickButton(event.buttonInfo())) {
      onRelease(event);
      return true;
    } 
    return false;
  }
  
  protected boolean isValidClickButton(MouseButtonInfo buttonInfo) {
    return (buttonInfo.button() == 0);
  }
  
  public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
    if (isValidClickButton(event.buttonInfo())) {
      onDrag(event, dx, dy);
      return true;
    } 
    return false;
  }
  
  public ComponentPath nextFocusPath(FocusNavigationEvent navigationEvent) {
    if (!isActive())
      return null; 
    if (!isFocused())
      return ComponentPath.leaf(this); 
    return null;
  }
  
  public boolean isMouseOver(double mouseX, double mouseY) {
    return (isActive() && areCoordinatesInRectangle(mouseX, mouseY));
  }
  
  public void playDownSound(SoundManager soundManager) {
    playButtonClickSound(soundManager);
  }
  
  public static void playButtonClickSound(SoundManager soundManager) {
    soundManager.play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
  }
  
  public int getWidth() {
    return this.width;
  }
  
  public void setWidth(int width) {
    this.width = width;
  }
  
  public void setHeight(int height) {
    this.height = height;
  }
  
  public void setAlpha(float alpha) {
    this.alpha = alpha;
  }
  
  public float getAlpha() {
    return this.alpha;
  }
  
  public void setMessage(Component message) {
    this.message = message;
  }
  
  public Component getMessage() {
    return this.message;
  }
  
  public boolean isFocused() {
    return this.focused;
  }
  
  public boolean isHovered() {
    return this.isHovered;
  }
  
  public boolean isHoveredOrFocused() {
    return (isHovered() || isFocused());
  }
  
  public boolean isActive() {
    return (this.visible && this.active);
  }
  
  public void setFocused(boolean focused) {
    this.focused = focused;
  }
  
  public NarratableEntry.NarrationPriority narrationPriority() {
    if (isFocused())
      return NarratableEntry.NarrationPriority.FOCUSED; 
    if (this.isHovered)
      return NarratableEntry.NarrationPriority.HOVERED; 
    return NarratableEntry.NarrationPriority.NONE;
  }
  
  public final void updateNarration(NarrationElementOutput output) {
    updateWidgetNarration(output);
    this.tooltip.updateNarration(output);
  }
  
  protected abstract void updateWidgetNarration(NarrationElementOutput paramNarrationElementOutput);
  
  protected void defaultButtonNarrationText(NarrationElementOutput output) {
    output.add(NarratedElementType.TITLE, createNarrationMessage());
    if (this.active)
      if (isFocused()) {
        output.add(NarratedElementType.USAGE, Component.translatable("narration.button.usage.focused"));
      } else {
        output.add(NarratedElementType.USAGE, Component.translatable("narration.button.usage.hovered"));
      }  
  }
  
  public int getX() {
    return this.x;
  }
  
  public void setX(int x) {
    this.x = x;
  }
  
  public int getY() {
    return this.y;
  }
  
  public void setY(int y) {
    this.y = y;
  }
  
  public int getRight() {
    return getX() + getWidth();
  }
  
  public int getBottom() {
    return getY() + getHeight();
  }
  
  public void visitWidgets(Consumer<AbstractWidget> widgetVisitor) {
    widgetVisitor.accept(this);
  }
  
  public void setSize(int width, int height) {
    this.width = width;
    this.height = height;
  }
  
  public ScreenRectangle getRectangle() {
    return LayoutElement.super.getRectangle();
  }
  
  private boolean areCoordinatesInRectangle(double x, double y) {
    return (x >= (double)getX() && y >= (double)getY() && x < (double)getRight() && y < (double)getBottom());
  }
  
  public void setRectangle(int width, int height, int x, int y) {
    setSize(width, height);
    setPosition(x, y);
  }
  
  public int getTabOrderGroup() {
    return this.tabOrderGroup;
  }
  
  public void setTabOrderGroup(int tabOrderGroup) {
    this.tabOrderGroup = tabOrderGroup;
  }
  
  public static abstract class WithInactiveMessage extends AbstractWidget {
    private Component inactiveMessage;
    
    public static Component defaultInactiveMessage(Component activeMessage) {
      return ComponentUtils.mergeStyles(activeMessage, Style.EMPTY.withColor(-6250336));
    }
    
    public WithInactiveMessage(int x, int y, int width, int height, Component message) {
      super(x, y, width, height, message);
      this.inactiveMessage = defaultInactiveMessage(message);
    }
    
    public Component getMessage() {
      return this.active ? super.getMessage() : this.inactiveMessage;
    }
    
    public void setMessage(Component message) {
      super.setMessage(message);
      this.inactiveMessage = defaultInactiveMessage(message);
    }
  }
}
