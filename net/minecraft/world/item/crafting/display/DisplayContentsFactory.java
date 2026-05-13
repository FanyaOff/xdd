package net.minecraft.world.item.crafting.display;

import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public interface DisplayContentsFactory<T> {
  public static interface ForRemainders<T> extends DisplayContentsFactory<T> {
    T addRemainder(T param1T, List<T> param1List);
  }
  
  public static interface ForStacks<T> extends DisplayContentsFactory<T> {
    default T forStack(Holder<Item> item) {
      return forStack(new ItemStack(item));
    }
    
    default T forStack(Item item) {
      return forStack(new ItemStack(item));
    }
    
    T forStack(ItemStack param1ItemStack);
  }
}
