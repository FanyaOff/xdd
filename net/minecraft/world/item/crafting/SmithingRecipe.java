package net.minecraft.world.item.crafting;

import java.util.Optional;
import net.minecraft.world.level.Level;

public interface SmithingRecipe extends Recipe<SmithingRecipeInput> {
  default RecipeType<SmithingRecipe> getType() {
    return RecipeType.SMITHING;
  }
  
  default boolean matches(SmithingRecipeInput input, Level level) {
    return (Ingredient.testOptionalIngredient(templateIngredient(), input.template()) && 
      baseIngredient().test(input.base()) && 
      Ingredient.testOptionalIngredient(additionIngredient(), input.addition()));
  }
  
  default RecipeBookCategory recipeBookCategory() {
    return RecipeBookCategories.SMITHING;
  }
  
  RecipeSerializer<? extends SmithingRecipe> getSerializer();
  
  Optional<Ingredient> templateIngredient();
  
  Ingredient baseIngredient();
  
  Optional<Ingredient> additionIngredient();
}
