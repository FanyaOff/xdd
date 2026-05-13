package net.minecraft.client.gui.components;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.layouts.Layout;
import net.minecraft.client.gui.layouts.LayoutElement;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.navigation.ScreenDirection;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.network.chat.CommonComponents;

public class ScrollableLayout implements Layout {
  private static final int DEFAULT_SCROLLBAR_SPACING = 4;
  
  private final Layout content;
  
  private final Container container;
  
  private final ReserveStrategy reserveStrategy;
  
  private final int scrollbarSpacing;
  
  private int minWidth;
  
  private int minHeight;
  
  private int maxHeight;
  
  public ScrollableLayout(Minecraft minecraft, Layout content, int maxHeight) {
    this(minecraft, content, maxHeight, ReserveStrategy.BOTH);
  }
  
  public ScrollableLayout(Minecraft minecraft, Layout content, int maxHeight, ReserveStrategy reserveStrategy) {
    this.content = content;
    this.maxHeight = maxHeight;
    this.reserveStrategy = reserveStrategy;
    this.scrollbarSpacing = 4;
    this.container = new Container(minecraft, 0, maxHeight, AbstractScrollArea.defaultSettings(10));
  }
  
  public void setMinWidth(int minWidth) {
    this.minWidth = minWidth;
    this.container.setWidth(Math.max(this.content.getWidth(), minWidth));
  }
  
  public void setMinHeight(int minHeight) {
    this.minHeight = minHeight;
    this.container.setHeight(Math.max(this.content.getHeight(), minHeight));
  }
  
  public void setMaxHeight(int maxHeight) {
    this.maxHeight = maxHeight;
    this.container.setHeight(Math.min(this.content.getHeight(), maxHeight));
    this.container.refreshScrollAmount();
  }
  
  public void arrangeElements() {
    this.content.arrangeElements();
    int contentWidth = this.content.getWidth();
    switch (this.reserveStrategy.ordinal()) {
      default:
        throw new MatchException(null, null);
      case 0:
      
      case 1:
        break;
    } 
    int scrollbarReserve = 2 * this.container.scrollbarReserve();
    this.container.setWidth(Math.max(contentWidth, this.minWidth) + scrollbarReserve);
    this.container.setHeight(Math.clamp((long)this.container.getHeight(), this.minHeight, this.maxHeight));
    this.container.refreshChildren();
    this.container.refreshScrollAmount();
  }
  
  public void visitChildren(Consumer<LayoutElement> layoutElementVisitor) {
    layoutElementVisitor.accept(this.container);
  }
  
  public void removeChildren() {
    this.container.children().clear();
    this.content.removeChildren();
  }
  
  public void setX(int x) {
    this.container.setX(x);
  }
  
  public void setY(int y) {
    this.container.setY(y);
  }
  
  public int getX() {
    return this.container.getX();
  }
  
  public int getY() {
    return this.container.getY();
  }
  
  public int getWidth() {
    return this.container.getWidth();
  }
  
  public int getHeight() {
    return this.container.getHeight();
  }
  
  private class Container extends AbstractContainerWidget {
    private final Minecraft minecraft;
    
    private final List<AbstractWidget> children = new ArrayList<>();
    
    public Container(Minecraft minecraft, int width, int height, AbstractScrollArea.ScrollbarSettings scrollbarSettings) {
      super(0, 0, width, height, CommonComponents.EMPTY, scrollbarSettings);
      this.minecraft = minecraft;
      refreshChildren();
    }
    
    public void refreshChildren() {
      this.children.clear();
      Objects.requireNonNull(this.children);
      ScrollableLayout.this.content.visitWidgets(this.children::add);
    }
    
    protected int contentHeight() {
      return ScrollableLayout.this.content.getHeight();
    }
    
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
      graphics.enableScissor(getX(), getY(), getX() + this.width, getY() + this.height);
      for (AbstractWidget child : this.children)
        child.extractRenderState(graphics, mouseX, mouseY, a); 
      graphics.disableScissor();
      extractScrollbar(graphics, mouseX, mouseY);
    }
    
    protected void updateWidgetNarration(NarrationElementOutput output) {}
    
    public ScreenRectangle getBorderForArrowNavigation(ScreenDirection opposite) {
      GuiEventListener focused = getFocused();
      return (focused != null) ? focused.getBorderForArrowNavigation(opposite) : new ScreenRectangle(getX(), getY(), this.width, contentHeight()).getBorder(opposite);
    }
    
    public void setFocused(GuiEventListener focused) {
      super.setFocused(focused);
      if (focused == null || !this.minecraft.getLastInputType().isKeyboard())
        return; 
      ScreenRectangle area = getRectangle();
      ScreenRectangle focusedRect = focused.getRectangle();
      int topDelta = focusedRect.top() - area.top();
      int bottomDelta = focusedRect.bottom() - area.bottom();
      double scrollRate = scrollRate();
      if (topDelta < 0) {
        setScrollAmount(scrollAmount() + (double)topDelta - scrollRate);
      } else if (bottomDelta > 0) {
        setScrollAmount(scrollAmount() + (double)bottomDelta + scrollRate);
      } 
    }
    
    public void setX(int x) {
      super.setX(x);
      ScrollableLayout.this.content.setX(x + ((ScrollableLayout.this.reserveStrategy == ScrollableLayout.ReserveStrategy.BOTH) ? scrollbarReserve() : 0));
    }
    
    public void setY(int y) {
      super.setY(y);
      ScrollableLayout.this.content.setY(y - (int)scrollAmount());
    }
    
    private int scrollbarReserve() {
      return ScrollableLayout.this.scrollbarSpacing + scrollbarWidth();
    }
    
    public void setScrollAmount(double scrollAmount) {
      super.setScrollAmount(scrollAmount);
      ScrollableLayout.this.content.setY(getRectangle().top() - (int)scrollAmount());
    }
    
    public List<? extends GuiEventListener> children() {
      return this.children;
    }
    
    public Collection<? extends NarratableEntry> getNarratables() {
      return this.children;
    }
  }
  
  public enum ReserveStrategy {
    RIGHT, BOTH;
  }
}
