package net.minecraft.world.item.crafting;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;

public interface RecipeType<T extends Recipe<?>> {
  public static final RecipeType<CraftingRecipe> CRAFTING = register("crafting");
  
  public static final RecipeType<SmeltingRecipe> SMELTING = register("smelting");
  
  public static final RecipeType<BlastingRecipe> BLASTING = register("blasting");
  
  public static final RecipeType<SmokingRecipe> SMOKING = register("smoking");
  
  public static final RecipeType<CampfireCookingRecipe> CAMPFIRE_COOKING = register("campfire_cooking");
  
  public static final RecipeType<StonecutterRecipe> STONECUTTING = register("stonecutting");
  
  public static final RecipeType<SmithingRecipe> SMITHING = register("smithing");
  
  static <T extends Recipe<?>> RecipeType<T> register(final String name) {
    return Registry.<RecipeType<?>, RecipeType<T>>register(BuiltInRegistries.RECIPE_TYPE, Identifier.withDefaultNamespace(name), new RecipeType<>() {
          public String toString() {
            return name;
          }
        });
  }
}
