package net.minecraft.client.gui.components;

import net.minecraft.client.gui.ComponentPath;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.navigation.FocusNavigationEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public abstract class AbstractContainerWidget extends AbstractScrollArea implements ContainerEventHandler {
  private GuiEventListener focused;
  
  private boolean isDragging;
  
  public AbstractContainerWidget(int x, int y, int width, int height, Component message) {
    super(x, y, width, height, message, AbstractScrollArea.ScrollbarSettings.NO_SCROLL);
  }
  
  public AbstractContainerWidget(int x, int y, int width, int height, Component message, AbstractScrollArea.ScrollbarSettings scrollbarSettings) {
    super(x, y, width, height, message, scrollbarSettings);
  }
  
  public final boolean isDragging() {
    return this.isDragging;
  }
  
  public final void setDragging(boolean dragging) {
    this.isDragging = dragging;
  }
  
  public GuiEventListener getFocused() {
    return this.focused;
  }
  
  public void setFocused(GuiEventListener focused) {
    if (this.focused != null)
      this.focused.setFocused(false); 
    if (focused != null)
      focused.setFocused(true); 
    this.focused = focused;
  }
  
  public ComponentPath nextFocusPath(FocusNavigationEvent navigationEvent) {
    return ContainerEventHandler.super.nextFocusPath(navigationEvent);
  }
  
  public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
    boolean scrolling = updateScrolling(event);
    return (ContainerEventHandler.super.mouseClicked(event, doubleClick) || scrolling);
  }
  
  public boolean mouseReleased(MouseButtonEvent event) {
    super.mouseReleased(event);
    return ContainerEventHandler.super.mouseReleased(event);
  }
  
  public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
    super.mouseDragged(event, dx, dy);
    return ContainerEventHandler.super.mouseDragged(event, dx, dy);
  }
  
  public boolean isFocused() {
    return ContainerEventHandler.super.isFocused();
  }
  
  public void setFocused(boolean focused) {
    ContainerEventHandler.super.setFocused(focused);
  }
}
