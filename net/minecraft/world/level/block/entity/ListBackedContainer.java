package net.minecraft.world.level.block.entity;

import java.util.function.Predicate;
import net.minecraft.core.NonNullList;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;

public interface ListBackedContainer extends Container {
  NonNullList<ItemStack> getItems();
  
  default int count() {
    return (int)getItems().stream().filter(Predicate.not(ItemStack::isEmpty)).count();
  }
  
  default int getContainerSize() {
    return getItems().size();
  }
  
  default void clearContent() {
    getItems().clear();
  }
  
  default boolean isEmpty() {
    return getItems().stream().allMatch(ItemStack::isEmpty);
  }
  
  default ItemStack getItem(int slot) {
    return getItems().get(slot);
  }
  
  default ItemStack removeItem(int slot, int count) {
    ItemStack result = ContainerHelper.removeItem(getItems(), slot, count);
    if (!result.isEmpty())
      setChanged(); 
    return result;
  }
  
  default ItemStack removeItemNoUpdate(int slot) {
    return ContainerHelper.removeItem(getItems(), slot, getMaxStackSize());
  }
  
  default boolean canPlaceItem(int slot, ItemStack itemStack) {
    return (acceptsItemType(itemStack) && (
      getItem(slot).isEmpty() || getItem(slot).getCount() < getMaxStackSize(itemStack)));
  }
  
  default boolean acceptsItemType(ItemStack itemStack) {
    return true;
  }
  
  default void setItem(int slot, ItemStack itemStack) {
    setItemNoUpdate(slot, itemStack);
    setChanged();
  }
  
  default void setItemNoUpdate(int slot, ItemStack itemStack) {
    getItems().set(slot, itemStack);
    itemStack.limitSize(getMaxStackSize(itemStack));
  }
}
