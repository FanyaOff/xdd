package net.minecraft.world.inventory;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public class LecternMenu extends AbstractContainerMenu {
  private static final int DATA_COUNT = 1;
  
  private static final int SLOT_COUNT = 1;
  
  public static final int BUTTON_PREV_PAGE = 1;
  
  public static final int BUTTON_NEXT_PAGE = 2;
  
  public static final int BUTTON_TAKE_BOOK = 3;
  
  public static final int BUTTON_PAGE_JUMP_RANGE_START = 100;
  
  private final Container lectern;
  
  private final ContainerData lecternData;
  
  public LecternMenu(int containerId) {
    this(containerId, new SimpleContainer(1), new SimpleContainerData(1));
  }
  
  public LecternMenu(int containerId, Container lectern, ContainerData lecternData) {
    super(MenuType.LECTERN, containerId);
    checkContainerSize(lectern, 1);
    checkContainerDataCount(lecternData, 1);
    this.lectern = lectern;
    this.lecternData = lecternData;
    addSlot(new Slot(lectern, 0, 0, 0) {
          public void setChanged() {
            super.setChanged();
            LecternMenu.this.slotsChanged(this.container);
          }
        });
    addDataSlots(lecternData);
  }
  
  public boolean clickMenuButton(Player player, int buttonId) {
    int currentPage;
    ItemStack book;
    if (buttonId >= 100) {
      int pageToSet = buttonId - 100;
      setData(0, pageToSet);
      return true;
    } 
    switch (buttonId) {
      case 2:
        currentPage = this.lecternData.get(0);
        setData(0, currentPage + 1);
        return true;
      case 1:
        currentPage = this.lecternData.get(0);
        setData(0, currentPage - 1);
        return true;
      case 3:
        if (!player.mayBuild())
          return false; 
        book = this.lectern.removeItemNoUpdate(0);
        this.lectern.setChanged();
        if (!player.getInventory().add(book))
          player.drop(book, false); 
        return true;
    } 
    return false;
  }
  
  public ItemStack quickMoveStack(Player player, int slotIndex) {
    return ItemStack.EMPTY;
  }
  
  public void setData(int id, int value) {
    super.setData(id, value);
    broadcastChanges();
  }
  
  public boolean stillValid(Player player) {
    return this.lectern.stillValid(player);
  }
  
  public ItemStack getBook() {
    return this.lectern.getItem(0);
  }
  
  public int getPage() {
    return this.lecternData.get(0);
  }
}
