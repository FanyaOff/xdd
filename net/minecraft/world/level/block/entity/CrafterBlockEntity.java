package net.minecraft.world.level.block.entity;

import com.google.common.annotations.VisibleForTesting;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.StackedItemContents;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.CrafterMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CrafterBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class CrafterBlockEntity extends RandomizableContainerBlockEntity implements CraftingContainer {
  public static final int CONTAINER_WIDTH = 3;
  
  public static final int CONTAINER_HEIGHT = 3;
  
  public static final int CONTAINER_SIZE = 9;
  
  public static final int SLOT_DISABLED = 1;
  
  public static final int SLOT_ENABLED = 0;
  
  public static final int DATA_TRIGGERED = 9;
  
  public static final int NUM_DATA = 10;
  
  private static final int DEFAULT_CRAFTING_TICKS_REMAINING = 0;
  
  private static final int DEFAULT_TRIGGERED = 0;
  
  private static final Component DEFAULT_NAME = Component.translatable("container.crafter");
  
  private NonNullList<ItemStack> items = NonNullList.withSize(9, ItemStack.EMPTY);
  
  private int craftingTicksRemaining = 0;
  
  protected final ContainerData containerData = new ContainerData(this) {
      private final int[] slotStates = new int[9];
      
      private int triggered = 0;
      
      public int get(int dataId) {
        return (dataId == 9) ? this.triggered : this.slotStates[dataId];
      }
      
      public void set(int dataId, int value) {
        if (dataId == 9) {
          this.triggered = value;
        } else {
          this.slotStates[dataId] = value;
        } 
      }
      
      public int getCount() {
        return 10;
      }
    };
  
  public CrafterBlockEntity(BlockPos worldPosition, BlockState blockState) {
    super(BlockEntityTypes.CRAFTER, worldPosition, blockState);
  }
  
  protected Component getDefaultName() {
    return DEFAULT_NAME;
  }
  
  protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
    return new CrafterMenu(containerId, inventory, this, this.containerData);
  }
  
  public void setSlotState(int slotId, boolean enabled) {
    if (!slotCanBeDisabled(slotId))
      return; 
    this.containerData.set(slotId, enabled ? 0 : 1);
    setChanged();
  }
  
  public boolean isSlotDisabled(int slotId) {
    if (slotId >= 0 && slotId < 9)
      return (this.containerData.get(slotId) == 1); 
    return false;
  }
  
  public boolean canPlaceItem(int slot, ItemStack itemStack) {
    if (this.containerData.get(slot) == 1)
      return false; 
    ItemStack slotStack = this.items.get(slot);
    int currentStackSize = slotStack.getCount();
    if (currentStackSize >= slotStack.getMaxStackSize())
      return false; 
    if (slotStack.isEmpty())
      return true; 
    return !smallerStackExist(currentStackSize, slotStack, slot);
  }
  
  private boolean smallerStackExist(int baseSize, ItemStack baseItem, int baseSlot) {
    for (int i = baseSlot + 1; i < 9; i++) {
      if (!isSlotDisabled(i)) {
        ItemStack slotStack = getItem(i);
        if (slotStack.isEmpty() || (slotStack.getCount() < baseSize && ItemStack.isSameItemSameComponents(slotStack, baseItem)))
          return true; 
      } 
    } 
    return false;
  }
  
  protected void loadAdditional(ValueInput input) {
    super.loadAdditional(input);
    this.craftingTicksRemaining = input.getIntOr("crafting_ticks_remaining", 0);
    this.items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
    if (!tryLoadLootTable(input))
      ContainerHelper.loadAllItems(input, this.items); 
    for (int i = 0; i < 9; i++)
      this.containerData.set(i, 0); 
    input.getIntArray("disabled_slots").ifPresent(disabledSlots -> {
          for (int i : disabledSlots) {
            if (slotCanBeDisabled(i))
              this.containerData.set(i, 1); 
          } 
        });
    this.containerData.set(9, input.getIntOr("triggered", 0));
  }
  
  protected void saveAdditional(ValueOutput output) {
    super.saveAdditional(output);
    output.putInt("crafting_ticks_remaining", this.craftingTicksRemaining);
    if (!trySaveLootTable(output))
      ContainerHelper.saveAllItems(output, this.items); 
    addDisabledSlots(output);
    addTriggered(output);
  }
  
  public int getContainerSize() {
    return 9;
  }
  
  public boolean isEmpty() {
    for (ItemStack is : this.items) {
      if (!is.isEmpty())
        return false; 
    } 
    return true;
  }
  
  public ItemStack getItem(int slot) {
    return this.items.get(slot);
  }
  
  public void setItem(int slot, ItemStack itemStack) {
    if (isSlotDisabled(slot))
      setSlotState(slot, true); 
    super.setItem(slot, itemStack);
  }
  
  public boolean stillValid(Player player) {
    return Container.stillValidBlockEntity(this, player);
  }
  
  public NonNullList<ItemStack> getItems() {
    return this.items;
  }
  
  protected void setItems(NonNullList<ItemStack> items) {
    this.items = items;
  }
  
  public int getWidth() {
    return 3;
  }
  
  public int getHeight() {
    return 3;
  }
  
  public void fillStackedContents(StackedItemContents contents) {
    for (ItemStack itemStack : this.items)
      contents.accountSimpleStack(itemStack); 
  }
  
  private void addDisabledSlots(ValueOutput output) {
    IntArrayList intArrayList = new IntArrayList();
    for (int i = 0; i < 9; i++) {
      if (isSlotDisabled(i))
        intArrayList.add(i); 
    } 
    output.putIntArray("disabled_slots", intArrayList.toIntArray());
  }
  
  private void addTriggered(ValueOutput output) {
    output.putInt("triggered", this.containerData.get(9));
  }
  
  public void setTriggered(boolean value) {
    this.containerData.set(9, value ? 1 : 0);
  }
  
  @VisibleForTesting
  public boolean isTriggered() {
    return (this.containerData.get(9) == 1);
  }
  
  public static void serverTick(Level level, BlockPos blockPos, BlockState blockState, CrafterBlockEntity entity) {
    int craftingTicksRemaining = entity.craftingTicksRemaining - 1;
    if (craftingTicksRemaining < 0)
      return; 
    entity.craftingTicksRemaining = craftingTicksRemaining;
    if (craftingTicksRemaining == 0)
      level.setBlock(blockPos, blockState.setValue(CrafterBlock.CRAFTING, Boolean.valueOf(false)), 3); 
  }
  
  public void setCraftingTicksRemaining(int maxCraftingTicks) {
    this.craftingTicksRemaining = maxCraftingTicks;
  }
  
  public int getRedstoneSignal() {
    int count = 0;
    for (int i = 0; i < getContainerSize(); i++) {
      ItemStack itemStack = getItem(i);
      if (!itemStack.isEmpty() || isSlotDisabled(i))
        count++; 
    } 
    return count;
  }
  
  private boolean slotCanBeDisabled(int slotId) {
    return (slotId > -1 && slotId < 9 && 
      
      this.items.get(slotId).isEmpty());
  }
}
