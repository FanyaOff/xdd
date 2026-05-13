package net.minecraft.client.gui.components.events;

import com.mojang.datafixers.util.Pair;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.ListIterator;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import net.minecraft.client.gui.ComponentPath;
import net.minecraft.client.gui.navigation.FocusNavigationEvent;
import net.minecraft.client.gui.navigation.ScreenAxis;
import net.minecraft.client.gui.navigation.ScreenDirection;
import net.minecraft.client.gui.navigation.ScreenPosition;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.PreeditEvent;
import org.joml.Vector2i;

public interface ContainerEventHandler extends GuiEventListener {
  default Optional<GuiEventListener> getChildAt(double x, double y) {
    for (GuiEventListener child : children()) {
      if (child.isMouseOver(x, y))
        return Optional.of(child); 
    } 
    return Optional.empty();
  }
  
  default boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
    Optional<GuiEventListener> child = getChildAt(event.x(), event.y());
    if (child.isEmpty())
      return false; 
    GuiEventListener widget = child.get();
    if (widget.mouseClicked(event, doubleClick) && 
      widget.shouldTakeFocusAfterInteraction()) {
      setFocused(widget);
      if (event.button() == 0)
        setDragging(true); 
    } 
    return true;
  }
  
  default boolean mouseReleased(MouseButtonEvent event) {
    if (event.button() == 0 && isDragging()) {
      setDragging(false);
      if (getFocused() != null)
        return getFocused().mouseReleased(event); 
    } 
    return false;
  }
  
  default boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
    if (getFocused() != null && isDragging() && event.button() == 0)
      return getFocused().mouseDragged(event, dx, dy); 
    return false;
  }
  
  default boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
    return getChildAt(x, y).filter(child -> child.mouseScrolled(x, y, scrollX, scrollY)).isPresent();
  }
  
  default boolean keyPressed(KeyEvent event) {
    return (getFocused() != null && getFocused().keyPressed(event));
  }
  
  default boolean keyReleased(KeyEvent event) {
    return (getFocused() != null && getFocused().keyReleased(event));
  }
  
  default boolean charTyped(CharacterEvent event) {
    return (getFocused() != null && getFocused().charTyped(event));
  }
  
  default boolean preeditUpdated(PreeditEvent event) {
    return (getFocused() != null && getFocused().preeditUpdated(event));
  }
  
  default ScreenRectangle getBorderForArrowNavigation(ScreenDirection opposite) {
    GuiEventListener focused = getFocused();
    return (focused != null) ? focused.getBorderForArrowNavigation(opposite) : GuiEventListener.super.getBorderForArrowNavigation(opposite);
  }
  
  default void setFocused(boolean focused) {
    if (!focused)
      setFocused(null); 
  }
  
  default boolean isFocused() {
    return (getFocused() != null);
  }
  
  default ComponentPath getCurrentFocusPath() {
    GuiEventListener focused = getFocused();
    if (focused != null)
      return ComponentPath.path(this, focused.getCurrentFocusPath()); 
    return null;
  }
  
  default ComponentPath nextFocusPath(FocusNavigationEvent navigationEvent) {
    GuiEventListener focus = getFocused();
    if (focus != null) {
      ComponentPath focusPath = focus.nextFocusPath(navigationEvent);
      if (focusPath != null)
        return ComponentPath.path(this, focusPath); 
    } 
    if (navigationEvent instanceof FocusNavigationEvent.TabNavigation) {
      FocusNavigationEvent.TabNavigation tabNavigation = (FocusNavigationEvent.TabNavigation)navigationEvent;
      return handleTabNavigation(tabNavigation);
    } 
    if (navigationEvent instanceof FocusNavigationEvent.ArrowNavigation) {
      FocusNavigationEvent.ArrowNavigation arrowNavigation = (FocusNavigationEvent.ArrowNavigation)navigationEvent;
      return handleArrowNavigation(arrowNavigation);
    } 
    return null;
  }
  
  private ComponentPath handleTabNavigation(FocusNavigationEvent.TabNavigation tabNavigation) {
    int newIndex;
    boolean forward = tabNavigation.forward();
    GuiEventListener focus = getFocused();
    List<? extends GuiEventListener> sortedChildren = new ArrayList<>(children());
    Collections.sort(sortedChildren, Comparator.comparingInt(child -> child.getTabOrderGroup()));
    int index = sortedChildren.indexOf(focus);
    if (focus != null && index >= 0) {
      newIndex = index + (forward ? 1 : 0);
    } else if (forward) {
      newIndex = 0;
    } else {
      newIndex = sortedChildren.size();
    } 
    ListIterator<? extends GuiEventListener> iterator = sortedChildren.listIterator(newIndex);
    Objects.requireNonNull(iterator);
    Objects.requireNonNull(iterator);
    BooleanSupplier test = forward ? iterator::hasNext : iterator::hasPrevious;
    Objects.requireNonNull(iterator);
    Objects.requireNonNull(iterator);
    Supplier<? extends GuiEventListener> getter = forward ? iterator::next : iterator::previous;
    while (test.getAsBoolean()) {
      GuiEventListener child = getter.get();
      ComponentPath focusPath = child.nextFocusPath(tabNavigation);
      if (focusPath != null)
        return ComponentPath.path(this, focusPath); 
    } 
    return null;
  }
  
  private ComponentPath handleArrowNavigation(FocusNavigationEvent.ArrowNavigation arrowNavigation) {
    GuiEventListener focus = getFocused();
    ScreenDirection direction = arrowNavigation.direction();
    if (focus == null) {
      if (arrowNavigation.previousFocus() != null)
        return ComponentPath.path(this, nextFocusPathInDirection(arrowNavigation.previousFocus(), arrowNavigation.direction(), null, arrowNavigation)); 
      ScreenRectangle borderRectangle = getBorderForArrowNavigation(direction.getOpposite());
      return ComponentPath.path(this, nextFocusPathInDirection(borderRectangle, direction, null, arrowNavigation));
    } 
    ScreenRectangle focusedRectangle = focus.getBorderForArrowNavigation(direction);
    return ComponentPath.path(this, nextFocusPathInDirection(focusedRectangle, arrowNavigation.direction(), focus, arrowNavigation.with(focusedRectangle)));
  }
  
  private ComponentPath nextFocusPathInDirection(ScreenRectangle focusedRectangle, ScreenDirection direction, GuiEventListener excluded, FocusNavigationEvent.ArrowNavigation navigationEvent) {
    ScreenAxis axis = direction.getAxis();
    ScreenAxis otherAxis = axis.orthogonal();
    ScreenDirection positiveDirectionOtherAxis = otherAxis.getPositive();
    int focusedFirstBound = focusedRectangle.getBoundInDirection(direction.getOpposite());
    List<GuiEventListener> potentialChildren = new ArrayList<>();
    for (GuiEventListener child : children()) {
      if (child == excluded)
        continue; 
      ScreenRectangle childRectangle = child.getRectangle();
      if (childRectangle.overlapsInAxis(focusedRectangle, otherAxis)) {
        int childFirstBound = childRectangle.getBoundInDirection(direction.getOpposite());
        if (direction.isAfter(childFirstBound, focusedFirstBound)) {
          potentialChildren.add(child);
          continue;
        } 
        if (childFirstBound == focusedFirstBound && 
          direction.isAfter(childRectangle.getBoundInDirection(direction), focusedRectangle.getBoundInDirection(direction)))
          potentialChildren.add(child); 
      } 
    } 
    Comparator<GuiEventListener> primaryComparator = Comparator.comparing(child -> child.getRectangle().getBoundInDirection(direction.getOpposite()), (Comparator<?>)direction.coordinateValueComparator());
    Comparator<GuiEventListener> secondaryComparator = Comparator.comparing(child -> child.getRectangle().getBoundInDirection(positiveDirectionOtherAxis.getOpposite()), (Comparator<?>)positiveDirectionOtherAxis.coordinateValueComparator());
    potentialChildren.sort(primaryComparator.thenComparing(secondaryComparator));
    for (GuiEventListener child : potentialChildren) {
      ComponentPath componentPath = child.nextFocusPath(navigationEvent);
      if (componentPath != null)
        return componentPath; 
    } 
    return nextFocusPathVaguelyInDirection(focusedRectangle, direction, excluded, navigationEvent);
  }
  
  private ComponentPath nextFocusPathVaguelyInDirection(ScreenRectangle focusedRectangle, ScreenDirection direction, GuiEventListener excluded, FocusNavigationEvent navigationEvent) {
    ScreenAxis axis = direction.getAxis();
    ScreenAxis otherAxis = axis.orthogonal();
    List<Pair<GuiEventListener, Long>> potentialChildren = new ArrayList<>();
    ScreenPosition focusedSideCenter = ScreenPosition.of(axis, focusedRectangle.getBoundInDirection(direction), focusedRectangle.getCenterInAxis(otherAxis));
    for (GuiEventListener child : children()) {
      if (child == excluded)
        continue; 
      ScreenRectangle childRectangle = child.getRectangle();
      ScreenPosition childOpposingSideCenter = ScreenPosition.of(axis, childRectangle.getBoundInDirection(direction.getOpposite()), childRectangle.getCenterInAxis(otherAxis));
      if (direction.isAfter(childOpposingSideCenter.getCoordinate(axis), focusedSideCenter.getCoordinate(axis))) {
        long distanceSquared = Vector2i.distanceSquared(focusedSideCenter.x(), focusedSideCenter.y(), childOpposingSideCenter.x(), childOpposingSideCenter.y());
        potentialChildren.add(Pair.of(child, Long.valueOf(distanceSquared)));
      } 
    } 
    potentialChildren.sort(Comparator.comparingDouble(Pair::getSecond));
    for (Pair<GuiEventListener, Long> child : potentialChildren) {
      ComponentPath componentPath = ((GuiEventListener)child.getFirst()).nextFocusPath(navigationEvent);
      if (componentPath != null)
        return componentPath; 
    } 
    return null;
  }
  
  List<? extends GuiEventListener> children();
  
  boolean isDragging();
  
  void setDragging(boolean paramBoolean);
  
  GuiEventListener getFocused();
  
  void setFocused(GuiEventListener paramGuiEventListener);
}
