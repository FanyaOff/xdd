package net.minecraft.world.inventory;

import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public abstract class ItemCombinerMenu extends AbstractContainerMenu {
  private static final int INVENTORY_SLOTS_PER_ROW = 9;
  
  private static final int INVENTORY_ROWS = 3;
  
  private static final int INPUT_SLOT_START = 0;
  
  protected final ContainerLevelAccess access;
  
  protected final Player player;
  
  protected final Container inputSlots;
  
  protected final ResultContainer resultSlots = new ResultContainer() {
      public void setChanged() {
        ItemCombinerMenu.this.slotsChanged(this);
      }
    };
  
  private final int resultSlotIndex;
  
  protected boolean mayPickup(Player player, boolean hasItem) {
    return true;
  }
  
  public ItemCombinerMenu(MenuType<?> menuType, int containerId, Inventory inventory, ContainerLevelAccess access, ItemCombinerMenuSlotDefinition itemInputSlots) {
    super(menuType, containerId);
    this.access = access;
    this.player = inventory.player;
    this.inputSlots = createContainer(itemInputSlots.getNumOfInputSlots());
    this.resultSlotIndex = itemInputSlots.getResultSlotIndex();
    createInputSlots(itemInputSlots);
    createResultSlot(itemInputSlots);
    addStandardInventorySlots(inventory, 8, 84);
  }
  
  private void createInputSlots(ItemCombinerMenuSlotDefinition itemInputSlots) {
    for (final ItemCombinerMenuSlotDefinition.SlotDefinition slot : itemInputSlots.getSlots()) {
      addSlot(new Slot(this, this.inputSlots, slot.slotIndex(), slot.x(), slot.y()) {
            public boolean mayPlace(ItemStack itemStack) {
              return slot.mayPlace().test(itemStack);
            }
          });
    } 
  }
  
  private void createResultSlot(ItemCombinerMenuSlotDefinition itemInputSlots) {
    addSlot(new Slot(this.resultSlots, itemInputSlots.getResultSlot().slotIndex(), itemInputSlots.getResultSlot().x(), itemInputSlots.getResultSlot().y()) {
          public boolean mayPlace(ItemStack itemStack) {
            return false;
          }
          
          public boolean mayPickup(Player player) {
            return ItemCombinerMenu.this.mayPickup(player, hasItem());
          }
          
          public void onTake(Player player, ItemStack carried) {
            ItemCombinerMenu.this.onTake(player, carried);
          }
        });
  }
  
  private SimpleContainer createContainer(int size) {
    return new SimpleContainer(size) {
        public void setChanged() {
          super.setChanged();
          ItemCombinerMenu.this.slotsChanged(this);
        }
      };
  }
  
  public void slotsChanged(Container container) {
    super.slotsChanged(container);
    if (container == this.inputSlots)
      createResult(); 
  }
  
  public void removed(Player player) {
    super.removed(player);
    this.access.execute((level, pos) -> clearContainer(player, this.inputSlots));
  }
  
  public boolean stillValid(Player player) {
    return this.access.evaluate((level, pos) -> {
          if (!isValidBlock(level.getBlockState(pos)))
            return false; 
          return player.isWithinBlockInteractionRange(pos, 4.0D);
        }, Boolean.valueOf(true));
  }
  
  public ItemStack quickMoveStack(Player player, int slotIndex) {
    ItemStack clicked = ItemStack.EMPTY;
    Slot slot = this.slots.get(slotIndex);
    if (slot != null && slot.hasItem()) {
      ItemStack stack = slot.getItem();
      clicked = stack.copy();
      int inventorySlotStart = getInventorySlotStart();
      int useRowSlotEnd = getUseRowEnd();
      if (slotIndex == getResultSlot()) {
        if (!moveItemStackTo(stack, inventorySlotStart, useRowSlotEnd, true))
          return ItemStack.EMPTY; 
        slot.onQuickCraft(stack, clicked);
      } else if (slotIndex >= 0 && slotIndex < getResultSlot()) {
        if (!moveItemStackTo(stack, inventorySlotStart, useRowSlotEnd, false))
          return ItemStack.EMPTY; 
      } else if (canMoveIntoInputSlots(stack) && slotIndex >= getInventorySlotStart() && slotIndex < getUseRowEnd()) {
        if (!moveItemStackTo(stack, 0, getResultSlot(), false))
          return ItemStack.EMPTY; 
      } else if (slotIndex >= getInventorySlotStart() && slotIndex < getInventorySlotEnd()) {
        if (!moveItemStackTo(stack, getUseRowStart(), getUseRowEnd(), false))
          return ItemStack.EMPTY; 
      } else if (slotIndex >= getUseRowStart() && slotIndex < getUseRowEnd() && 
        !moveItemStackTo(stack, getInventorySlotStart(), getInventorySlotEnd(), false)) {
        return ItemStack.EMPTY;
      } 
      if (stack.isEmpty()) {
        slot.setByPlayer(ItemStack.EMPTY);
      } else {
        slot.setChanged();
      } 
      if (stack.getCount() == clicked.getCount())
        return ItemStack.EMPTY; 
      slot.onTake(player, stack);
    } 
    return clicked;
  }
  
  protected boolean canMoveIntoInputSlots(ItemStack stack) {
    return true;
  }
  
  public int getResultSlot() {
    return this.resultSlotIndex;
  }
  
  private int getInventorySlotStart() {
    return getResultSlot() + 1;
  }
  
  private int getInventorySlotEnd() {
    return getInventorySlotStart() + 27;
  }
  
  private int getUseRowStart() {
    return getInventorySlotEnd();
  }
  
  private int getUseRowEnd() {
    return getUseRowStart() + 9;
  }
  
  protected abstract void onTake(Player paramPlayer, ItemStack paramItemStack);
  
  protected abstract boolean isValidBlock(BlockState paramBlockState);
  
  public abstract void createResult();
}
