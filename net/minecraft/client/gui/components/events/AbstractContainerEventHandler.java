package net.minecraft.client.gui.components.events;

public abstract class AbstractContainerEventHandler implements ContainerEventHandler {
  private GuiEventListener focused;
  
  private boolean isDragging;
  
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
    if (this.focused == focused)
      return; 
    if (this.focused != null)
      this.focused.setFocused(false); 
    if (focused != null)
      focused.setFocused(true); 
    this.focused = focused;
  }
}
