package net.minecraft.client.gui.screens.dialog;

import com.mojang.serialization.MapCodec;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.server.dialog.ConfirmationDialog;
import net.minecraft.server.dialog.Dialog;
import net.minecraft.server.dialog.DialogListDialog;
import net.minecraft.server.dialog.MultiActionDialog;
import net.minecraft.server.dialog.NoticeDialog;
import net.minecraft.server.dialog.ServerLinksDialog;

public class DialogScreens {
  private static final Map<MapCodec<? extends Dialog>, Factory<?>> FACTORIES = new HashMap<>();
  
  private static <T extends Dialog> void register(MapCodec<T> type, Factory<? super T> factory) {
    FACTORIES.put(type, factory);
  }
  
  public static <T extends Dialog> DialogScreen<T> createFromData(T dialog, Screen previousScreen, DialogConnectionAccess connectionAccess) {
    Factory<T> factory = (Factory<T>)FACTORIES.get(dialog.codec());
    if (factory != null)
      return factory.create(previousScreen, dialog, connectionAccess); 
    return null;
  }
  
  public static void bootstrap() {
    register(ConfirmationDialog.MAP_CODEC, SimpleDialogScreen::new);
    register(NoticeDialog.MAP_CODEC, SimpleDialogScreen::new);
    register(DialogListDialog.MAP_CODEC, DialogListDialogScreen::new);
    register(MultiActionDialog.MAP_CODEC, MultiButtonDialogScreen::new);
    register(ServerLinksDialog.MAP_CODEC, ServerLinksDialogScreen::new);
  }
  
  @FunctionalInterface
  public static interface Factory<T extends Dialog> {
    DialogScreen<T> create(Screen param1Screen, T param1T, DialogConnectionAccess param1DialogConnectionAccess);
  }
}
