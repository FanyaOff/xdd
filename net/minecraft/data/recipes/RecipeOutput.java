package net.minecraft.data.recipes;

import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.crafting.Recipe;

public interface RecipeOutput {
  void accept(ResourceKey<Recipe<?>> paramResourceKey, Recipe<?> paramRecipe, AdvancementHolder paramAdvancementHolder);
  
  Advancement.Builder advancement();
  
  void includeRootAdvancement();
}
