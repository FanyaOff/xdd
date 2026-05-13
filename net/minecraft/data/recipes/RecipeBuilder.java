package net.minecraft.data.recipes;

import java.util.Objects;
import net.minecraft.advancements.triggers.Criterion;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Recipe;

public interface RecipeBuilder {
  public static final Identifier ROOT_RECIPE_ADVANCEMENT = Identifier.withDefaultNamespace("recipes/root");
  
  RecipeBuilder unlockedBy(String paramString, Criterion<?> paramCriterion);
  
  RecipeBuilder group(String paramString);
  
  ResourceKey<Recipe<?>> defaultId();
  
  void save(RecipeOutput paramRecipeOutput, ResourceKey<Recipe<?>> paramResourceKey);
  
  default void save(RecipeOutput output) {
    save(output, defaultId());
  }
  
  default void save(RecipeOutput output, String id) {
    ResourceKey<Recipe<?>> defaultKey = defaultId();
    ResourceKey<Recipe<?>> overriddenKey = ResourceKey.create(Registries.RECIPE, Identifier.parse(id));
    if (overriddenKey == defaultKey)
      throw new IllegalStateException("Recipe " + id + " should remove its 'save' argument as it is equal to default one"); 
    save(output, overriddenKey);
  }
  
  static CraftingBookCategory determineCraftingBookCategory(RecipeCategory category) {
    switch (category) {
      case BUILDING_BLOCKS:
      
      case TOOLS:
      case COMBAT:
      
      case REDSTONE:
      
      default:
        break;
    } 
    return 


      
      CraftingBookCategory.MISC;
  }
  
  static Recipe.CommonInfo createCraftingCommonInfo(boolean showNotification) {
    return new Recipe.CommonInfo(showNotification);
  }
  
  static CraftingRecipe.CraftingBookInfo createCraftingBookInfo(RecipeCategory category, String group) {
    return new CraftingRecipe.CraftingBookInfo(
        determineCraftingBookCategory(category), 
        Objects.<String>requireNonNullElse(group, ""));
  }
  
  static ResourceKey<Recipe<?>> getDefaultRecipeId(ItemInstance result) {
    return ResourceKey.create(Registries.RECIPE, result.typeHolder().unwrapKey().orElseThrow().identifier());
  }
}
