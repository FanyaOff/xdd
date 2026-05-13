package net.minecraft.world.level.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DispenserMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class DispenserBlockEntity extends RandomizableContainerBlockEntity {
  public static final int CONTAINER_SIZE = 9;
  
  private static final Component DEFAULT_NAME = Component.translatable("container.dispenser");
  
  private NonNullList<ItemStack> items = NonNullList.withSize(9, ItemStack.EMPTY);
  
  protected DispenserBlockEntity(BlockEntityType<?> type, BlockPos worldPosition, BlockState blockState) {
    super(type, worldPosition, blockState);
  }
  
  public DispenserBlockEntity(BlockPos worldPosition, BlockState blockState) {
    this(BlockEntityTypes.DISPENSER, worldPosition, blockState);
  }
  
  public int getContainerSize() {
    return 9;
  }
  
  public int getRandomSlot(RandomSource random) {
    unpackLootTable(null);
    int replaceSlot = -1;
    int replaceOdds = 1;
    for (int i = 0; i < this.items.size(); i++) {
      if (!this.items.get(i).isEmpty() && random.nextInt(replaceOdds++) == 0)
        replaceSlot = i; 
    } 
    return replaceSlot;
  }
  
  public ItemStack insertItem(ItemStack itemStack) {
    int maxStackSize = getMaxStackSize(itemStack);
    for (int i = 0; i < this.items.size(); i++) {
      ItemStack targetStack = this.items.get(i);
      if (targetStack.isEmpty() || ItemStack.isSameItemSameComponents(itemStack, targetStack)) {
        int transferCount = Math.min(itemStack.getCount(), maxStackSize - targetStack.getCount());
        if (transferCount > 0)
          if (targetStack.isEmpty()) {
            setItem(i, itemStack.split(transferCount));
          } else {
            itemStack.shrink(transferCount);
            targetStack.grow(transferCount);
          }  
        if (itemStack.isEmpty())
          break; 
      } 
    } 
    return itemStack;
  }
  
  protected Component getDefaultName() {
    return DEFAULT_NAME;
  }
  
  protected void loadAdditional(ValueInput input) {
    super.loadAdditional(input);
    this.items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
    if (!tryLoadLootTable(input))
      ContainerHelper.loadAllItems(input, this.items); 
  }
  
  protected void saveAdditional(ValueOutput output) {
    super.saveAdditional(output);
    if (!trySaveLootTable(output))
      ContainerHelper.saveAllItems(output, this.items); 
  }
  
  protected NonNullList<ItemStack> getItems() {
    return this.items;
  }
  
  protected void setItems(NonNullList<ItemStack> items) {
    this.items = items;
  }
  
  protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
    return new DispenserMenu(containerId, inventory, this);
  }
}
