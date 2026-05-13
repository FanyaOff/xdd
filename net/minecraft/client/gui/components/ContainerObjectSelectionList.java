package net.minecraft.client.gui.components;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ComponentPath;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.navigation.FocusNavigationEvent;
import net.minecraft.client.gui.navigation.ScreenAxis;
import net.minecraft.client.gui.navigation.ScreenDirection;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

public abstract class ContainerObjectSelectionList<E extends ContainerObjectSelectionList.Entry<E>> extends AbstractSelectionList<E> {
  public ContainerObjectSelectionList(Minecraft minecraft, int width, int height, int y, int itemHeight) {
    super(minecraft, width, height, y, itemHeight);
  }
  
  public ComponentPath nextFocusPath(FocusNavigationEvent navigationEvent) {
    if (getItemCount() == 0)
      return null; 
    if (navigationEvent instanceof FocusNavigationEvent.ArrowNavigation) {
      FocusNavigationEvent.ArrowNavigation arrowNavigation = (FocusNavigationEvent.ArrowNavigation)navigationEvent;
      E focused = getFocused();
      if (arrowNavigation.direction().getAxis() == ScreenAxis.HORIZONTAL && focused != null)
        return ComponentPath.path(this, focused.nextFocusPath(navigationEvent)); 
      int index = -1;
      ScreenDirection direction = arrowNavigation.direction();
      if (focused != null)
        index = focused.children().indexOf(focused.getFocused()); 
      if (index == -1)
        switch (direction) {
          case LEFT:
            index = Integer.MAX_VALUE;
            direction = ScreenDirection.DOWN;
            break;
          case RIGHT:
            index = 0;
            direction = ScreenDirection.DOWN;
            break;
          default:
            index = 0;
            break;
        }  
      E entry = focused;
      while (true) {
        entry = nextEntry(direction, e -> !e.children().isEmpty(), entry);
        if (entry == null)
          return null; 
        ComponentPath componentPath = entry.focusPathAtIndex(arrowNavigation, index);
        if (componentPath != null)
          return ComponentPath.path(this, componentPath); 
      } 
    } 
    return super.nextFocusPath(navigationEvent);
  }
  
  public void setFocused(GuiEventListener focused) {
    if (getFocused() == focused)
      return; 
    super.setFocused(focused);
    if (focused == null)
      setSelected(null); 
  }
  
  public NarratableEntry.NarrationPriority narrationPriority() {
    if (isFocused())
      return NarratableEntry.NarrationPriority.FOCUSED; 
    return super.narrationPriority();
  }
  
  protected boolean entriesCanBeSelected() {
    return false;
  }
  
  public void updateWidgetNarration(NarrationElementOutput output) {
    E hovered = getHovered();
    if (hovered != null) {
      hovered.updateNarration(output.nest());
      narrateListElementPosition(output, hovered);
    } else {
      E focused = getFocused();
      if (focused != null) {
        focused.updateNarration(output.nest());
        narrateListElementPosition(output, focused);
      } 
    } 
  }
  
  public static abstract class Entry<E extends Entry<E>> extends AbstractSelectionList.Entry<E> implements ContainerEventHandler {
    private GuiEventListener focused;
    
    private NarratableEntry lastNarratable;
    
    private boolean dragging;
    
    public boolean isDragging() {
      return this.dragging;
    }
    
    public void setDragging(boolean dragging) {
      this.dragging = dragging;
    }
    
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      return ContainerEventHandler.super.mouseClicked(event, doubleClick);
    }
    
    public void setFocused(GuiEventListener focused) {
      if (this.focused != null)
        this.focused.setFocused(false); 
      if (focused != null)
        focused.setFocused(true); 
      this.focused = focused;
    }
    
    public GuiEventListener getFocused() {
      return this.focused;
    }
    
    public ComponentPath focusPathAtIndex(FocusNavigationEvent navigationEvent, int currentIndex) {
      if (children().isEmpty())
        return null; 
      ComponentPath componentPath = children().get(Math.min(currentIndex, children().size() - 1)).nextFocusPath(navigationEvent);
      return ComponentPath.path(this, componentPath);
    }
    
    public ComponentPath nextFocusPath(FocusNavigationEvent navigationEvent) {
      if (navigationEvent instanceof FocusNavigationEvent.ArrowNavigation) {
        FocusNavigationEvent.ArrowNavigation arrowNavigation = (FocusNavigationEvent.ArrowNavigation)navigationEvent;
        switch (arrowNavigation.direction()) {
          default:
            throw new MatchException(null, null);
          case UP:
          case DOWN:
          
          case LEFT:
          
          case RIGHT:
            break;
        } 
        int delta = 1;
        if (delta == 0)
          return null; 
        int index = Mth.clamp(delta + children().indexOf(getFocused()), 0, children().size() - 1);
        for (int i = index; i >= 0 && i < children().size(); i += delta) {
          GuiEventListener child = children().get(i);
          ComponentPath componentPath = child.nextFocusPath(navigationEvent);
          if (componentPath != null)
            return ComponentPath.path(this, componentPath); 
        } 
      } 
      return ContainerEventHandler.super.nextFocusPath(navigationEvent);
    }
    
    void updateNarration(NarrationElementOutput output) {
      List<? extends NarratableEntry> narratables = narratables();
      Screen.NarratableSearchResult result = Screen.findNarratableWidget(narratables, this.lastNarratable);
      if (result != null) {
        if (result.priority().isTerminal())
          this.lastNarratable = result.entry(); 
        if (narratables.size() > 1)
          output.add(NarratedElementType.POSITION, Component.translatable("narrator.position.object_list", new Object[] { result.index() + 1, narratables.size() })); 
        result.entry().updateNarration(output.nest());
      } 
    }
    
    public abstract List<? extends NarratableEntry> narratables();
  }
}
