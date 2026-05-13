package net.minecraft.world.inventory;

import java.util.List;
import net.minecraft.core.NonNullList;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.StackedItemContents;
import net.minecraft.world.item.ItemStack;

public class TransientCraftingContainer implements CraftingContainer {
  private final NonNullList<ItemStack> items;
  
  private final int width;
  
  private final int height;
  
  private final AbstractContainerMenu menu;
  
  public TransientCraftingContainer(AbstractContainerMenu menu, int width, int height) {
    this(menu, width, height, NonNullList.withSize(width * height, ItemStack.EMPTY));
  }
  
  private TransientCraftingContainer(AbstractContainerMenu menu, int width, int height, NonNullList<ItemStack> items) {
    this.items = items;
    this.menu = menu;
    this.width = width;
    this.height = height;
  }
  
  public int getContainerSize() {
    return this.items.size();
  }
  
  public boolean isEmpty() {
    for (ItemStack itemStack : this.items) {
      if (!itemStack.isEmpty())
        return false; 
    } 
    return true;
  }
  
  public ItemStack getItem(int slot) {
    if (slot >= getContainerSize())
      return ItemStack.EMPTY; 
    return this.items.get(slot);
  }
  
  public ItemStack removeItemNoUpdate(int slot) {
    return ContainerHelper.takeItem(this.items, slot);
  }
  
  public ItemStack removeItem(int slot, int count) {
    ItemStack result = ContainerHelper.removeItem(this.items, slot, count);
    if (!result.isEmpty())
      this.menu.slotsChanged(this); 
    return result;
  }
  
  public void setItem(int slot, ItemStack itemStack) {
    this.items.set(slot, itemStack);
    this.menu.slotsChanged(this);
  }
  
  public void setChanged() {}
  
  public boolean stillValid(Player player) {
    return true;
  }
  
  public void clearContent() {
    this.items.clear();
  }
  
  public int getHeight() {
    return this.height;
  }
  
  public int getWidth() {
    return this.width;
  }
  
  public List<ItemStack> getItems() {
    return List.copyOf(this.items);
  }
  
  public void fillStackedContents(StackedItemContents contents) {
    for (ItemStack itemStack : this.items)
      contents.accountSimpleStack(itemStack); 
  }
}
