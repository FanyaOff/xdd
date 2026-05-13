package net.minecraft.client.gui.layouts;

import java.util.function.Consumer;
import net.minecraft.client.gui.components.AbstractWidget;

public interface Layout extends LayoutElement {
  default void visitWidgets(Consumer<AbstractWidget> widgetVisitor) {
    visitChildren(child -> child.visitWidgets(widgetVisitor));
  }
  
  default void arrangeElements() {
    visitChildren(child -> {
          if (child instanceof Layout) {
            Layout layout = (Layout)child;
            layout.arrangeElements();
          } 
        });
  }
  
  void visitChildren(Consumer<LayoutElement> paramConsumer);
  
  void removeChildren();
}
