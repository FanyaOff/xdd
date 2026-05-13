package net.minecraft.world.inventory;

import java.util.Collections;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.gamerules.GameRules;

public interface RecipeCraftingHolder {
  void setRecipeUsed(RecipeHolder<?> paramRecipeHolder);
  
  RecipeHolder<?> getRecipeUsed();
  
  default void awardUsedRecipes(Player player, List<ItemStack> itemStacks) {
    RecipeHolder<?> recipeUsed = getRecipeUsed();
    if (recipeUsed != null) {
      player.triggerRecipeCrafted(recipeUsed, itemStacks);
      if (!recipeUsed.value().isSpecial()) {
        player.awardRecipes(Collections.singleton(recipeUsed));
        setRecipeUsed(null);
      } 
    } 
  }
  
  default boolean setRecipeUsed(ServerPlayer player, RecipeHolder<?> recipe) {
    if (recipe.value().isSpecial() || !player.level().getGameRules().get(GameRules.LIMITED_CRAFTING) || player.getRecipeBook().contains(recipe.id())) {
      setRecipeUsed(recipe);
      return true;
    } 
    return false;
  }
}
