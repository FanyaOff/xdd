package net.minecraft.client.gui.layouts;

import java.util.function.Consumer;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.navigation.ScreenRectangle;

public interface LayoutElement {
  void setX(int paramInt);
  
  void setY(int paramInt);
  
  int getX();
  
  int getY();
  
  int getWidth();
  
  int getHeight();
  
  default ScreenRectangle getRectangle() {
    return new ScreenRectangle(getX(), getY(), getWidth(), getHeight());
  }
  
  default void setPosition(int x, int y) {
    setX(x);
    setY(y);
  }
  
  void visitWidgets(Consumer<AbstractWidget> paramConsumer);
}
