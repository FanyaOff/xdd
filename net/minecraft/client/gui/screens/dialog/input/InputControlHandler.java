package net.minecraft.client.gui.screens.dialog.input;

import net.minecraft.client.gui.layouts.LayoutElement;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.server.dialog.action.Action;

@FunctionalInterface
public interface InputControlHandler<T extends net.minecraft.server.dialog.input.InputControl> {
  void addControl(T paramT, Screen paramScreen, Output paramOutput);
  
  @FunctionalInterface
  public static interface Output {
    void accept(LayoutElement param1LayoutElement, Action.ValueGetter param1ValueGetter);
  }
}
