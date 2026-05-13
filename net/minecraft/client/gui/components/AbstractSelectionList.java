package net.minecraft.client.gui.components;

import com.google.common.collect.Lists;
import java.util.AbstractList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.layouts.LayoutElement;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.navigation.ScreenDirection;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

public abstract class AbstractSelectionList<E extends AbstractSelectionList.Entry<E>> extends AbstractContainerWidget {
  private static final Identifier MENU_LIST_BACKGROUND = Identifier.withDefaultNamespace("textures/gui/menu_list_background.png");
  
  private static final Identifier INWORLD_MENU_LIST_BACKGROUND = Identifier.withDefaultNamespace("textures/gui/inworld_menu_list_background.png");
  
  private static final int SEPARATOR_HEIGHT = 2;
  
  protected final Minecraft minecraft;
  
  protected final int defaultEntryHeight;
  
  private final List<E> children = new TrackedList();
  
  protected boolean centerListVertically = true;
  
  private E selected;
  
  private E hovered;
  
  public AbstractSelectionList(Minecraft minecraft, int width, int height, int y, int defaultEntryHeight) {
    super(0, y, width, height, CommonComponents.EMPTY, AbstractScrollArea.defaultSettings(defaultEntryHeight / 2));
    this.minecraft = minecraft;
    this.defaultEntryHeight = defaultEntryHeight;
  }
  
  public E getSelected() {
    return this.selected;
  }
  
  public void setSelected(E selected) {
    this.selected = selected;
    if (selected != null) {
      boolean topClipped = (selected.getContentY() < getY());
      boolean bottomClipped = (selected.getContentBottom() > getBottom());
      if (this.minecraft.getLastInputType().isKeyboard() || topClipped || bottomClipped)
        scrollToEntry(selected); 
    } 
  }
  
  public E getFocused() {
    return (E)super.getFocused();
  }
  
  public final List<E> children() {
    return Collections.unmodifiableList(this.children);
  }
  
  protected void sort(Comparator<E> comparator) {
    this.children.sort(comparator);
    repositionEntries();
  }
  
  protected void swap(int firstIndex, int secondIndex) {
    Collections.swap(this.children, firstIndex, secondIndex);
    repositionEntries();
    scrollToEntry(this.children.get(secondIndex));
  }
  
  protected void clearEntries() {
    this.children.clear();
    this.selected = null;
  }
  
  protected void clearEntriesExcept(E exception) {
    this.children.removeIf(entry -> (entry != exception));
    if (this.selected != exception)
      setSelected(null); 
  }
  
  public void replaceEntries(Collection<E> newChildren) {
    clearEntries();
    for (E newChild : (Iterable<E>)newChildren)
      addEntry(newChild); 
  }
  
  private int getFirstEntryY() {
    return getY() + 2;
  }
  
  public int getNextY() {
    int y = getFirstEntryY() - (int)scrollAmount();
    for (E child : (Iterable<E>)this.children)
      y += child.getHeight(); 
    return y;
  }
  
  protected int addEntry(E entry) {
    return addEntry(entry, this.defaultEntryHeight);
  }
  
  protected int addEntry(E entry, int height) {
    entry.setX(getRowLeft());
    entry.setWidth(getRowWidth());
    entry.setY(getNextY());
    entry.setHeight(height);
    this.children.add(entry);
    return this.children.size() - 1;
  }
  
  protected void addEntryToTop(E entry) {
    addEntryToTop(entry, this.defaultEntryHeight);
  }
  
  protected void addEntryToTop(E entry, int height) {
    double scrollFromBottom = (double)maxScrollAmount() - scrollAmount();
    entry.setHeight(height);
    this.children.addFirst(entry);
    repositionEntries();
    setScrollAmount((double)maxScrollAmount() - scrollFromBottom);
  }
  
  private void repositionEntries() {
    int y = getFirstEntryY() - (int)scrollAmount();
    for (E child : (Iterable<E>)this.children) {
      child.setY(y);
      y += child.getHeight();
      child.setX(getRowLeft());
      child.setWidth(getRowWidth());
    } 
  }
  
  protected void removeEntryFromTop(E entry) {
    double scrollFromBottom = (double)maxScrollAmount() - scrollAmount();
    removeEntry(entry);
    setScrollAmount((double)maxScrollAmount() - scrollFromBottom);
  }
  
  protected int getItemCount() {
    return children().size();
  }
  
  protected boolean entriesCanBeSelected() {
    return true;
  }
  
  protected final E getEntryAtPosition(double posX, double posY) {
    for (E child : (Iterable<E>)this.children) {
      if (child.isMouseOver(posX, posY))
        return child; 
    } 
    return null;
  }
  
  public void updateSize(int width, HeaderAndFooterLayout layout) {
    updateSizeAndPosition(width, layout.getContentHeight(), layout.getHeaderHeight());
  }
  
  public void updateSizeAndPosition(int width, int height, int y) {
    updateSizeAndPosition(width, height, 0, y);
  }
  
  public void updateSizeAndPosition(int width, int height, int x, int y) {
    setSize(width, height);
    setPosition(x, y);
    repositionEntries();
    if (getSelected() != null)
      scrollToEntry(getSelected()); 
    refreshScrollAmount();
  }
  
  protected int contentHeight() {
    int totalHeight = 0;
    for (E child : (Iterable<E>)this.children)
      totalHeight += child.getHeight(); 
    return totalHeight + 4;
  }
  
  public void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
    this.hovered = isMouseOver((double)mouseX, (double)mouseY) ? getEntryAtPosition((double)mouseX, (double)mouseY) : null;
    extractListBackground(graphics);
    enableScissor(graphics);
    extractListItems(graphics, mouseX, mouseY, a);
    graphics.disableScissor();
    extractListSeparators(graphics);
    extractScrollbar(graphics, mouseX, mouseY);
  }
  
  protected void extractListSeparators(GuiGraphicsExtractor graphics) {
    Identifier headerSeparator = (this.minecraft.level == null) ? Screen.HEADER_SEPARATOR : Screen.INWORLD_HEADER_SEPARATOR;
    Identifier footerSeparator = (this.minecraft.level == null) ? Screen.FOOTER_SEPARATOR : Screen.INWORLD_FOOTER_SEPARATOR;
    graphics.blit(RenderPipelines.GUI_TEXTURED, headerSeparator, getX(), getY() - 2, 0.0F, 0.0F, getWidth(), 2, 32, 2);
    graphics.blit(RenderPipelines.GUI_TEXTURED, footerSeparator, getX(), getBottom(), 0.0F, 0.0F, getWidth(), 2, 32, 2);
  }
  
  protected void extractListBackground(GuiGraphicsExtractor graphics) {
    Identifier menuListBackground = (this.minecraft.level == null) ? MENU_LIST_BACKGROUND : INWORLD_MENU_LIST_BACKGROUND;
    graphics.blit(RenderPipelines.GUI_TEXTURED, menuListBackground, getX(), getY(), (float)getRight(), (float)(getBottom() + (int)scrollAmount()), getWidth(), getHeight(), 32, 32);
  }
  
  protected void enableScissor(GuiGraphicsExtractor graphics) {
    graphics.enableScissor(Mth.clamp(getX(), 0, graphics.guiWidth()), Mth.clamp(getY(), 0, graphics.guiHeight()), Mth.clamp(getRight(), 0, graphics.guiWidth()), Mth.clamp(getBottom(), 0, graphics.guiHeight()));
  }
  
  protected void scrollToEntry(E entry) {
    int topDelta = entry.getY() - getY() - 2;
    if (topDelta < 0)
      scroll(topDelta); 
    int bottomDelta = getBottom() - entry.getY() - entry.getHeight() - 2;
    if (bottomDelta < 0)
      scroll(-bottomDelta); 
  }
  
  protected void centerScrollOn(E entry) {
    int y = 0;
    for (E child : (Iterable<E>)this.children) {
      if (child == entry) {
        y += child.getHeight() / 2;
        break;
      } 
      y += child.getHeight();
    } 
    setScrollAmount((double)y - (double)this.height / 2.0D);
  }
  
  private void scroll(int amount) {
    setScrollAmount(scrollAmount() + (double)amount);
  }
  
  public void setScrollAmount(double scrollAmount) {
    super.setScrollAmount(scrollAmount);
    repositionEntries();
  }
  
  protected int scrollBarX() {
    return getRowRight() + scrollbarWidth() + 2;
  }
  
  public Optional<GuiEventListener> getChildAt(double x, double y) {
    return Optional.ofNullable((GuiEventListener)getEntryAtPosition(x, y));
  }
  
  public void setFocused(GuiEventListener focused) {
    E oldFocus = getFocused();
    if (oldFocus != focused && oldFocus instanceof ContainerEventHandler) {
      ContainerEventHandler oldFocusContainer = (ContainerEventHandler)oldFocus;
      oldFocusContainer.setFocused(null);
    } 
    super.setFocused(focused);
    int index = this.children.indexOf(focused);
    if (index >= 0) {
      E magicallyCastEntry = this.children.get(index);
      setSelected(magicallyCastEntry);
    } 
  }
  
  protected E nextEntry(ScreenDirection dir) {
    return nextEntry(dir, entry -> true);
  }
  
  protected E nextEntry(ScreenDirection dir, Predicate<E> canSelect) {
    return nextEntry(dir, canSelect, getSelected());
  }
  
  protected E nextEntry(ScreenDirection dir, Predicate<E> canSelect, E startEntry) {
    switch (dir) {
      default:
        throw new MatchException(null, null);
      case RIGHT:
      case LEFT:
      
      case UP:
      
      case DOWN:
        break;
    } 
    int delta = 1;
    if (!children().isEmpty() && delta != 0) {
      int index;
      if (startEntry == null) {
        index = (delta > 0) ? 0 : (children().size() - 1);
      } else {
        index = children().indexOf(startEntry) + delta;
      } 
      for (int i = index; i >= 0 && i < this.children.size(); i += delta) {
        E selected = children().get(i);
        if (canSelect.test(selected))
          return selected; 
      } 
    } 
    return null;
  }
  
  protected void extractListItems(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
    for (E child : (Iterable<E>)this.children) {
      if (child.getY() + child.getHeight() >= getY() && child.getY() <= getBottom())
        extractItem(graphics, mouseX, mouseY, a, child); 
    } 
  }
  
  protected void extractItem(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a, E entry) {
    if (entriesCanBeSelected() && getSelected() == entry) {
      int outlineColor = isFocused() ? -1 : -8355712;
      extractSelection(graphics, entry, outlineColor);
    } 
    entry.extractContent(graphics, mouseX, mouseY, Objects.equals(this.hovered, entry), a);
  }
  
  protected void extractSelection(GuiGraphicsExtractor graphics, E entry, int outlineColor) {
    int outlineX0 = entry.getX();
    int outlineY0 = entry.getY();
    int outlineX1 = outlineX0 + entry.getWidth();
    int outlineY1 = outlineY0 + entry.getHeight();
    graphics.fill(outlineX0, outlineY0, outlineX1, outlineY1, outlineColor);
    graphics.fill(outlineX0 + 1, outlineY0 + 1, outlineX1 - 1, outlineY1 - 1, -16777216);
  }
  
  public int getRowLeft() {
    return getX() + this.width / 2 - getRowWidth() / 2;
  }
  
  public int getRowRight() {
    return getRowLeft() + getRowWidth();
  }
  
  public int getRowTop(int row) {
    return this.children.get(row).getY();
  }
  
  public int getRowBottom(int row) {
    E child = this.children.get(row);
    return child.getY() + child.getHeight();
  }
  
  public int getRowWidth() {
    return 220;
  }
  
  public NarratableEntry.NarrationPriority narrationPriority() {
    if (isFocused())
      return NarratableEntry.NarrationPriority.FOCUSED; 
    if (this.hovered != null)
      return NarratableEntry.NarrationPriority.HOVERED; 
    return NarratableEntry.NarrationPriority.NONE;
  }
  
  protected void removeEntries(List<E> entries) {
    entries.forEach(this::removeEntry);
  }
  
  protected void removeEntry(E entry) {
    boolean removed = this.children.remove(entry);
    if (removed) {
      repositionEntries();
      if (entry == getSelected())
        setSelected(null); 
    } 
  }
  
  protected E getHovered() {
    return this.hovered;
  }
  
  private void bindEntryToSelf(Entry<E> entry) {
    entry.list = this;
  }
  
  protected void narrateListElementPosition(NarrationElementOutput output, E element) {
    List<E> children = children();
    if (children.size() > 1) {
      int index = children.indexOf(element);
      if (index != -1)
        output.add(NarratedElementType.POSITION, Component.translatable("narrator.position.list", new Object[] { index + 1, children.size() })); 
    } 
  }
  
  protected static abstract class Entry<E extends Entry<E>> implements LayoutElement, GuiEventListener {
    public static final int CONTENT_PADDING = 2;
    
    private int x = 0;
    
    private int y = 0;
    
    private int width = 0;
    
    private int height;
    
    @Deprecated
    private AbstractSelectionList<E> list;
    
    public void setFocused(boolean focused) {}
    
    public boolean isFocused() {
      return (this.list.getFocused() == this);
    }
    
    public abstract void extractContent(GuiGraphicsExtractor param1GuiGraphicsExtractor, int param1Int1, int param1Int2, boolean param1Boolean, float param1Float);
    
    public boolean isMouseOver(double mx, double my) {
      return getRectangle().containsPoint((int)mx, (int)my);
    }
    
    public void setX(int x) {
      this.x = x;
    }
    
    public void setY(int y) {
      this.y = y;
    }
    
    public void setWidth(int width) {
      this.width = width;
    }
    
    public void setHeight(int height) {
      this.height = height;
    }
    
    public int getContentX() {
      return getX() + 2;
    }
    
    public int getContentY() {
      return getY() + 2;
    }
    
    public int getContentHeight() {
      return getHeight() - 4;
    }
    
    public int getContentYMiddle() {
      return getContentY() + getContentHeight() / 2;
    }
    
    public int getContentBottom() {
      return getContentY() + getContentHeight();
    }
    
    public int getContentWidth() {
      return getWidth() - 4;
    }
    
    public int getContentXMiddle() {
      return getContentX() + getContentWidth() / 2;
    }
    
    public int getContentRight() {
      return getContentX() + getContentWidth();
    }
    
    public int getX() {
      return this.x;
    }
    
    public int getY() {
      return this.y;
    }
    
    public int getWidth() {
      return this.width;
    }
    
    public int getHeight() {
      return this.height;
    }
    
    public void visitWidgets(Consumer<AbstractWidget> widgetVisitor) {}
    
    public ScreenRectangle getRectangle() {
      return LayoutElement.super.getRectangle();
    }
  }
  
  private class TrackedList extends AbstractList<E> {
    private final List<E> delegate = Lists.newArrayList();
    
    public E get(int index) {
      return this.delegate.get(index);
    }
    
    public int size() {
      return this.delegate.size();
    }
    
    public E set(int index, E element) {
      E entry = this.delegate.set(index, element);
      AbstractSelectionList.this.bindEntryToSelf(element);
      return entry;
    }
    
    public void add(int index, E element) {
      this.delegate.add(index, element);
      AbstractSelectionList.this.bindEntryToSelf(element);
    }
    
    public E remove(int index) {
      return this.delegate.remove(index);
    }
  }
}
