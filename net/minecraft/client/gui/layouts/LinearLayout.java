package net.minecraft.client.gui.layouts;

import java.util.function.Consumer;
import net.minecraft.util.Util;

public class LinearLayout implements Layout {
  private final GridLayout wrapped;
  
  private final Orientation orientation;
  
  private int nextChildIndex = 0;
  
  private LinearLayout(Orientation orientation) {
    this(0, 0, orientation);
  }
  
  public LinearLayout(int x, int y, Orientation orientation) {
    this.wrapped = new GridLayout(x, y);
    this.orientation = orientation;
  }
  
  public LinearLayout spacing(int spacing) {
    this.orientation.setSpacing(this.wrapped, spacing);
    return this;
  }
  
  public LayoutSettings newCellSettings() {
    return this.wrapped.newCellSettings();
  }
  
  public LayoutSettings defaultCellSetting() {
    return this.wrapped.defaultCellSetting();
  }
  
  public <T extends LayoutElement> T addChild(T child, LayoutSettings cellSettings) {
    return this.orientation.addChild(this.wrapped, child, this.nextChildIndex++, cellSettings);
  }
  
  public <T extends LayoutElement> T addChild(T child) {
    return addChild(child, newCellSettings());
  }
  
  public <T extends LayoutElement> T addChild(T child, Consumer<LayoutSettings> layoutSettingsAdjustments) {
    return this.orientation.addChild(this.wrapped, child, this.nextChildIndex++, Util.<LayoutSettings>make(newCellSettings(), layoutSettingsAdjustments));
  }
  
  public void visitChildren(Consumer<LayoutElement> layoutElementVisitor) {
    this.wrapped.visitChildren(layoutElementVisitor);
  }
  
  public void removeChildren() {
    this.wrapped.removeChildren();
    this.nextChildIndex = 0;
  }
  
  public void arrangeElements() {
    this.wrapped.arrangeElements();
  }
  
  public int getWidth() {
    return this.wrapped.getWidth();
  }
  
  public int getHeight() {
    return this.wrapped.getHeight();
  }
  
  public void setX(int x) {
    this.wrapped.setX(x);
  }
  
  public void setY(int y) {
    this.wrapped.setY(y);
  }
  
  public int getX() {
    return this.wrapped.getX();
  }
  
  public int getY() {
    return this.wrapped.getY();
  }
  
  public static LinearLayout vertical() {
    return new LinearLayout(Orientation.VERTICAL);
  }
  
  public static LinearLayout horizontal() {
    return new LinearLayout(Orientation.HORIZONTAL);
  }
  
  public enum Orientation {
    HORIZONTAL, VERTICAL;
    
    private void setSpacing(GridLayout gridLayout, int spacing) {
      switch (ordinal()) {
        case 0:
          gridLayout.columnSpacing(spacing);
          break;
        case 1:
          gridLayout.rowSpacing(spacing);
          break;
      } 
    }
    
    public <T extends LayoutElement> T addChild(GridLayout gridLayout, T child, int index, LayoutSettings cellSettings) {
      switch (ordinal()) {
        default:
          throw new MatchException(null, null);
        case 0:
        
        case 1:
          break;
      } 
      return 
        
        gridLayout.addChild(child, index, 0, cellSettings);
    }
  }
}
