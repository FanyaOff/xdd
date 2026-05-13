package net.minecraft.world.inventory;

import net.minecraft.core.NonNullList;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

public class ResultContainer implements Container, RecipeCraftingHolder {
  private final NonNullList<ItemStack> itemStacks = NonNullList.withSize(1, ItemStack.EMPTY);
  
  private RecipeHolder<?> recipeUsed;
  
  public int getContainerSize() {
    return 1;
  }
  
  public boolean isEmpty() {
    for (ItemStack itemStack : this.itemStacks) {
      if (!itemStack.isEmpty())
        return false; 
    } 
    return true;
  }
  
  public ItemStack getItem(int slot) {
    return this.itemStacks.get(0);
  }
  
  public ItemStack removeItem(int slot, int count) {
    return ContainerHelper.takeItem(this.itemStacks, 0);
  }
  
  public ItemStack removeItemNoUpdate(int slot) {
    return ContainerHelper.takeItem(this.itemStacks, 0);
  }
  
  public void setItem(int slot, ItemStack itemStack) {
    this.itemStacks.set(0, itemStack);
  }
  
  public void setChanged() {}
  
  public boolean stillValid(Player player) {
    return true;
  }
  
  public void clearContent() {
    this.itemStacks.clear();
  }
  
  public void setRecipeUsed(RecipeHolder<?> recipeUsed) {
    this.recipeUsed = recipeUsed;
  }
  
  public RecipeHolder<?> getRecipeUsed() {
    return this.recipeUsed;
  }
}
