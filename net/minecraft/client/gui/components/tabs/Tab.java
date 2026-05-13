package net.minecraft.client.gui.components.tabs;

import java.util.function.Consumer;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.layouts.Layout;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.network.chat.Component;

public interface Tab {
  Component getTabTitle();
  
  Component getTabExtraNarration();
  
  void visitChildren(Consumer<AbstractWidget> paramConsumer);
  
  void doLayout(ScreenRectangle paramScreenRectangle);
  
  Layout getLayout();
}
