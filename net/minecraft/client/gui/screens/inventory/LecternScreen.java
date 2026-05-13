package net.minecraft.client.gui.screens.inventory;

import java.util.Objects;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerListener;
import net.minecraft.world.inventory.LecternMenu;
import net.minecraft.world.item.ItemStack;

public class LecternScreen extends BookViewScreen implements MenuAccess<LecternMenu> {
  private static final int MENU_BUTTON_MARGIN = 4;
  
  private static final int MENU_BUTTON_SIZE = 98;
  
  private static final Component TAKE_BOOK_LABEL = Component.translatable("lectern.take_book");
  
  private final LecternMenu menu;
  
  private final ContainerListener listener = new ContainerListener() {
      public void slotChanged(AbstractContainerMenu container, int slotIndex, ItemStack itemStack) {
        LecternScreen.this.bookChanged();
      }
      
      public void dataChanged(AbstractContainerMenu container, int id, int value) {
        if (id == 0)
          LecternScreen.this.pageChanged(); 
      }
    };
  
  public LecternScreen(LecternMenu menu, Inventory inventory, Component title) {
    this.menu = menu;
  }
  
  public LecternMenu getMenu() {
    return this.menu;
  }
  
  protected void init() {
    super.init();
    this.menu.addSlotListener(this.listener);
  }
  
  public void onClose() {
    this.minecraft.player.closeContainer();
    super.onClose();
  }
  
  public void removed() {
    super.removed();
    this.menu.removeSlotListener(this.listener);
  }
  
  protected void createMenuControls() {
    if (this.minecraft.player.mayBuild()) {
      int buttonY = menuControlsTop();
      int middle = this.width / 2;
      addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> onClose()).pos(middle - 98 - 2, buttonY).width(98).build());
      addRenderableWidget(Button.builder(TAKE_BOOK_LABEL, button -> sendButtonClick(3)).pos(middle + 2, buttonY).width(98).build());
    } else {
      super.createMenuControls();
    } 
  }
  
  protected void pageBack() {
    sendButtonClick(1);
  }
  
  protected void pageForward() {
    sendButtonClick(2);
  }
  
  protected boolean forcePage(int page) {
    if (page != this.menu.getPage()) {
      sendButtonClick(100 + page);
      return true;
    } 
    return false;
  }
  
  private void sendButtonClick(int button) {
    this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, button);
  }
  
  public boolean isPauseScreen() {
    return false;
  }
  
  private void bookChanged() {
    ItemStack book = this.menu.getBook();
    setBookAccess(Objects.<BookViewScreen.BookAccess>requireNonNullElse(BookViewScreen.BookAccess.fromItem(book), BookViewScreen.EMPTY_ACCESS));
  }
  
  private void pageChanged() {
    setPage(this.menu.getPage());
  }
  
  protected void closeContainerOnServer() {
    this.minecraft.player.closeContainer();
  }
}
