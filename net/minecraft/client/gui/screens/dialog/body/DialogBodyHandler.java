package net.minecraft.client.gui.screens.dialog.body;

import net.minecraft.client.gui.layouts.LayoutElement;
import net.minecraft.client.gui.screens.dialog.DialogScreen;

public interface DialogBodyHandler<T extends net.minecraft.server.dialog.body.DialogBody> {
  LayoutElement createControls(DialogScreen<?> paramDialogScreen, T paramT);
}
