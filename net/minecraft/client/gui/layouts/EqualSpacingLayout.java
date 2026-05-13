package net.minecraft.client.gui.layouts;

import com.mojang.math.Divisor;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.util.Util;

public class EqualSpacingLayout extends AbstractLayout {
  private final Orientation orientation;
  
  private final List<ChildContainer> children = new ArrayList<>();
  
  private final LayoutSettings defaultChildLayoutSettings = LayoutSettings.defaults();
  
  public EqualSpacingLayout(int width, int height, Orientation orientation) {
    this(0, 0, width, height, orientation);
  }
  
  public EqualSpacingLayout(int x, int y, int width, int height, Orientation orientation) {
    super(x, y, width, height);
    this.orientation = orientation;
  }
  
  public void arrangeElements() {
    super.arrangeElements();
    if (this.children.isEmpty())
      return; 
    int totalChildPrimaryLength = 0;
    int maxChildSecondaryLength = this.orientation.getSecondaryLength(this);
    for (ChildContainer child : this.children) {
      totalChildPrimaryLength += this.orientation.getPrimaryLength(child);
      maxChildSecondaryLength = Math.max(maxChildSecondaryLength, this.orientation.getSecondaryLength(child));
    } 
    int remainingSpace = this.orientation.getPrimaryLength(this) - totalChildPrimaryLength;
    int position = this.orientation.getPrimaryPosition(this);
    Iterator<ChildContainer> childIterator = this.children.iterator();
    ChildContainer firstChild = childIterator.next();
    this.orientation.setPrimaryPosition(firstChild, position);
    position += this.orientation.getPrimaryLength(firstChild);
    if (this.children.size() >= 2) {
      Divisor divisor = new Divisor(remainingSpace, this.children.size() - 1);
      while (divisor.hasNext()) {
        position += divisor.nextInt();
        ChildContainer child = childIterator.next();
        this.orientation.setPrimaryPosition(child, position);
        position += this.orientation.getPrimaryLength(child);
      } 
    } 
    int thisSecondaryPosition = this.orientation.getSecondaryPosition(this);
    for (ChildContainer child : this.children)
      this.orientation.setSecondaryPosition(child, thisSecondaryPosition, maxChildSecondaryLength); 
    switch (this.orientation.ordinal()) {
      case 0:
        this.height = maxChildSecondaryLength;
        break;
      case 1:
        this.width = maxChildSecondaryLength;
        break;
    } 
  }
  
  public void visitChildren(Consumer<LayoutElement> layoutElementVisitor) {
    this.children.forEach(wrapper -> layoutElementVisitor.accept(wrapper.child));
  }
  
  public void removeChildren() {
    this.children.clear();
  }
  
  public LayoutSettings newChildLayoutSettings() {
    return this.defaultChildLayoutSettings.copy();
  }
  
  public LayoutSettings defaultChildLayoutSetting() {
    return this.defaultChildLayoutSettings;
  }
  
  public <T extends LayoutElement> T addChild(T child) {
    return addChild(child, newChildLayoutSettings());
  }
  
  public <T extends LayoutElement> T addChild(T child, LayoutSettings layoutSettings) {
    this.children.add(new ChildContainer(child, layoutSettings));
    return child;
  }
  
  public <T extends LayoutElement> T addChild(T child, Consumer<LayoutSettings> layoutSettingsAdjustments) {
    return addChild(child, Util.<LayoutSettings>make(newChildLayoutSettings(), layoutSettingsAdjustments));
  }
  
  public enum Orientation {
    HORIZONTAL, VERTICAL;
    
    private int getPrimaryLength(LayoutElement widget) {
      switch (ordinal()) {
        default:
          throw new MatchException(null, null);
        case 0:
        
        case 1:
          break;
      } 
      return 
        
        widget.getHeight();
    }
    
    private int getPrimaryLength(EqualSpacingLayout.ChildContainer childContainer) {
      switch (ordinal()) {
        default:
          throw new MatchException(null, null);
        case 0:
        
        case 1:
          break;
      } 
      return 
        
        childContainer.getHeight();
    }
    
    private int getSecondaryLength(LayoutElement widget) {
      switch (ordinal()) {
        default:
          throw new MatchException(null, null);
        case 0:
        
        case 1:
          break;
      } 
      return 
        
        widget.getWidth();
    }
    
    private int getSecondaryLength(EqualSpacingLayout.ChildContainer childContainer) {
      switch (ordinal()) {
        default:
          throw new MatchException(null, null);
        case 0:
        
        case 1:
          break;
      } 
      return 
        
        childContainer.getWidth();
    }
    
    private void setPrimaryPosition(EqualSpacingLayout.ChildContainer childContainer, int position) {
      switch (ordinal()) {
        case 0:
          childContainer.setX(position, childContainer.getWidth());
          break;
        case 1:
          childContainer.setY(position, childContainer.getHeight());
          break;
      } 
    }
    
    private void setSecondaryPosition(EqualSpacingLayout.ChildContainer childContainer, int position, int availableSpace) {
      switch (ordinal()) {
        case 0:
          childContainer.setY(position, availableSpace);
          break;
        case 1:
          childContainer.setX(position, availableSpace);
          break;
      } 
    }
    
    private int getPrimaryPosition(LayoutElement widget) {
      switch (ordinal()) {
        default:
          throw new MatchException(null, null);
        case 0:
        
        case 1:
          break;
      } 
      return 
        
        widget.getY();
    }
    
    private int getSecondaryPosition(LayoutElement widget) {
      switch (ordinal()) {
        default:
          throw new MatchException(null, null);
        case 0:
        
        case 1:
          break;
      } 
      return 
        
        widget.getX();
    }
  }
  
  private static class ChildContainer extends AbstractLayout.AbstractChildWrapper {
    protected ChildContainer(LayoutElement child, LayoutSettings layoutSettings) {
      super(child, layoutSettings);
    }
  }
}
