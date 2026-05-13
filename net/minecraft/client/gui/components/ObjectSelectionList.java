package net.minecraft.client.gui.components;

import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ComponentPath;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.narration.NarrationSupplier;
import net.minecraft.client.gui.navigation.FocusNavigationEvent;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public abstract class ObjectSelectionList<E extends ObjectSelectionList.Entry<E>> extends AbstractSelectionList<E> {
  private static final Component USAGE_NARRATION = Component.translatable("narration.selection.usage");
  
  public ObjectSelectionList(Minecraft minecraft, int width, int height, int y, int itemHeight) {
    super(minecraft, width, height, y, itemHeight);
  }
  
  public ComponentPath nextFocusPath(FocusNavigationEvent navigationEvent) {
    if (getItemCount() == 0)
      return null; 
    if (isFocused() && navigationEvent instanceof FocusNavigationEvent.ArrowNavigation) {
      FocusNavigationEvent.ArrowNavigation arrowNavigation = (FocusNavigationEvent.ArrowNavigation)navigationEvent;
      E entry = nextEntry(arrowNavigation.direction());
      if (entry != null)
        return ComponentPath.path(this, ComponentPath.leaf((GuiEventListener)entry)); 
      setFocused(null);
      setSelected(null);
      return null;
    } 
    if (!isFocused()) {
      E entry = getSelected();
      if (entry == null)
        entry = nextEntry(navigationEvent.getVerticalDirectionForInitialFocus()); 
      if (entry == null)
        return null; 
      return ComponentPath.path(this, ComponentPath.leaf((GuiEventListener)entry));
    } 
    return null;
  }
  
  public void updateWidgetNarration(NarrationElementOutput output) {
    E hovered = getHovered();
    if (hovered != null) {
      narrateListElementPosition(output.nest(), hovered);
      hovered.updateNarration(output);
    } else {
      E selected = getSelected();
      if (selected != null) {
        narrateListElementPosition(output.nest(), selected);
        selected.updateNarration(output);
      } 
    } 
    if (isFocused())
      output.add(NarratedElementType.USAGE, USAGE_NARRATION); 
  }
  
  public static abstract class Entry<E extends Entry<E>> extends AbstractSelectionList.Entry<E> implements NarrationSupplier {
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      return true;
    }
    
    public void updateNarration(NarrationElementOutput output) {
      output.add(NarratedElementType.TITLE, getNarration());
    }
    
    public abstract Component getNarration();
  }
}
