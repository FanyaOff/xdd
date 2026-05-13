package net.minecraft.world.level.storage.loot;

import java.util.function.UnaryOperator;
import java.util.stream.Stream;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.slot.SlotCollection;

public interface ContainerComponentManipulator<T> {
  default void setContents(ItemStack itemStack, T defaultValue, Stream<ItemStack> newContents) {
    T currentValue = itemStack.getOrDefault(type(), defaultValue);
    T newValue = setContents(currentValue, newContents);
    itemStack.set(type(), newValue);
  }
  
  default void setContents(ItemStack itemStack, Stream<ItemStack> newContents) {
    setContents(itemStack, empty(), newContents);
  }
  
  default void modifyItems(ItemStack itemStack, UnaryOperator<ItemStack> modifier) {
    T contents = itemStack.get(type());
    if (contents != null) {
      UnaryOperator<ItemStack> nonEmptyModifier = currentItemStack -> {
          if (currentItemStack.isEmpty())
            return currentItemStack; 
          ItemStack newItemStack = modifier.apply(currentItemStack);
          newItemStack.limitSize(newItemStack.getMaxStackSize());
          return newItemStack;
        };
      setContents(itemStack, getContents(contents).map(nonEmptyModifier));
    } 
  }
  
  default SlotCollection getSlots(ItemStack itemStack) {
    return () -> {
        T contents = itemStack.get(type());
        if (contents != null)
          return getContents(contents).filter(stack -> !stack.isEmpty()); 
        return Stream.empty();
      };
  }
  
  DataComponentType<T> type();
  
  T empty();
  
  T setContents(T paramT, Stream<ItemStack> paramStream);
  
  Stream<ItemStack> getContents(T paramT);
}
