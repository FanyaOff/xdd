package net.minecraft.world.item.crafting;

import net.minecraft.world.item.ItemStack;

public interface RecipeInput {
  ItemStack getItem(int paramInt);
  
  int size();
  
  default boolean isEmpty() {
    for (int i = 0; i < size(); i++) {
      if (!getItem(i).isEmpty())
        return false; 
    } 
    return true;
  }
}
