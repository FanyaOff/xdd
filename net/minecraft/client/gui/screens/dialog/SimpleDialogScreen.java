package net.minecraft.client.gui.screens.dialog;

import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.server.dialog.ActionButton;
import net.minecraft.server.dialog.Dialog;
import net.minecraft.server.dialog.SimpleDialog;

public class SimpleDialogScreen<T extends SimpleDialog> extends DialogScreen<T> {
  public SimpleDialogScreen(Screen previousScreen, T dialog, DialogConnectionAccess connectionAccess) {
    super(previousScreen, dialog, connectionAccess);
  }
  
  protected void updateHeaderAndFooter(HeaderAndFooterLayout layout, DialogControlSet controlSet, T dialog, DialogConnectionAccess connectionAccess) {
    super.updateHeaderAndFooter(layout, controlSet, dialog, connectionAccess);
    LinearLayout buttonLayout = LinearLayout.horizontal().spacing(8);
    for (ActionButton action : dialog.mainActions())
      buttonLayout.addChild(controlSet.createActionButton(action).build()); 
    layout.addToFooter(buttonLayout);
  }
}
