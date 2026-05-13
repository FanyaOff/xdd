package net.minecraft.client.gui.layouts;

import java.util.function.Consumer;
import net.minecraft.client.gui.components.AbstractWidget;

public class SpacerElement implements LayoutElement {
  private int x;
  
  private int y;
  
  private final int width;
  
  private final int height;
  
  public SpacerElement(int width, int height) {
    this(0, 0, width, height);
  }
  
  public SpacerElement(int x, int y, int width, int height) {
    this.x = x;
    this.y = y;
    this.width = width;
    this.height = height;
  }
  
  public static SpacerElement width(int width) {
    return new SpacerElement(width, 0);
  }
  
  public static SpacerElement height(int height) {
    return new SpacerElement(0, height);
  }
  
  public void setX(int x) {
    this.x = x;
  }
  
  public void setY(int y) {
    this.y = y;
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
}
