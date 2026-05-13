package net.minecraft.client.gui.screens.dialog;

import java.util.stream.Stream;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.server.dialog.ActionButton;
import net.minecraft.server.dialog.ButtonListDialog;
import net.minecraft.server.dialog.MultiActionDialog;

public class MultiButtonDialogScreen extends ButtonListDialogScreen<MultiActionDialog> {
  public MultiButtonDialogScreen(Screen previousScreen, MultiActionDialog dialog, DialogConnectionAccess connectionAccess) {
    super(previousScreen, dialog, connectionAccess);
  }
  
  protected Stream<ActionButton> createListActions(MultiActionDialog dialog, DialogConnectionAccess connectionAccess) {
    return dialog.actions().stream();
  }
}
