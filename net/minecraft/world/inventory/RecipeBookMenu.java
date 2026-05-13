package net.minecraft.world.inventory;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.StackedItemContents;
import net.minecraft.world.item.crafting.RecipeHolder;

public abstract class RecipeBookMenu extends AbstractContainerMenu {
  public RecipeBookMenu(MenuType<?> menuType, int containerId) {
    super(menuType, containerId);
  }
  
  public abstract PostPlaceAction handlePlacement(boolean paramBoolean1, boolean paramBoolean2, RecipeHolder<?> paramRecipeHolder, ServerLevel paramServerLevel, Inventory paramInventory);
  
  public abstract void fillCraftSlotsStackedContents(StackedItemContents paramStackedItemContents);
  
  public abstract RecipeBookType getRecipeBookType();
  
  public enum PostPlaceAction {
    NOTHING, PLACE_GHOST_RECIPE;
  }
}
