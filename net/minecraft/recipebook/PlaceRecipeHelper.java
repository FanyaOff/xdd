package net.minecraft.recipebook;

import java.util.Iterator;
import net.minecraft.util.Mth;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.ShapedRecipe;

public interface PlaceRecipeHelper {
  static <T> void placeRecipe(int gridWidth, int gridHeight, Recipe<?> recipe, Iterable<T> entries, Output<T> output) {
    if (recipe instanceof ShapedRecipe) {
      ShapedRecipe shapedRecipe = (ShapedRecipe)recipe;
      placeRecipe(gridWidth, gridHeight, shapedRecipe.getWidth(), shapedRecipe.getHeight(), entries, output);
    } else {
      placeRecipe(gridWidth, gridHeight, gridWidth, gridHeight, entries, output);
    } 
  }
  
  static <T> void placeRecipe(int gridWidth, int gridHeight, int recipeWidth, int recipeHeight, Iterable<T> entries, Output<T> output) {
    Iterator<T> iterator = entries.iterator();
    int gridIndex = 0;
    for (int gridYPos = 0; gridYPos < gridHeight; gridYPos++) {
      boolean shouldCenterRecipe = ((float)recipeHeight < (float)gridHeight / 2.0F);
      int startPosCenterRecipe = Mth.floor((float)gridHeight / 2.0F - (float)recipeHeight / 2.0F);
      if (shouldCenterRecipe && startPosCenterRecipe > gridYPos) {
        gridIndex += gridWidth;
        gridYPos++;
      } 
      for (int gridXPos = 0; gridXPos < gridWidth; gridXPos++) {
        if (!iterator.hasNext())
          return; 
        shouldCenterRecipe = ((float)recipeWidth < (float)gridWidth / 2.0F);
        startPosCenterRecipe = Mth.floor((float)gridWidth / 2.0F - (float)recipeWidth / 2.0F);
        int totalRecipeWidthInGrid = recipeWidth;
        boolean addIngredientToSlot = (gridXPos < recipeWidth);
        if (shouldCenterRecipe) {
          totalRecipeWidthInGrid = startPosCenterRecipe + recipeWidth;
          addIngredientToSlot = (startPosCenterRecipe <= gridXPos && gridXPos < startPosCenterRecipe + recipeWidth);
        } 
        if (addIngredientToSlot) {
          output.addItemToSlot(iterator.next(), gridIndex, gridXPos, gridYPos);
        } else if (totalRecipeWidthInGrid == gridXPos) {
          gridIndex += gridWidth - gridXPos;
          break;
        } 
        gridIndex++;
      } 
    } 
  }
  
  @FunctionalInterface
  public static interface Output<T> {
    void addItemToSlot(T param1T, int param1Int1, int param1Int2, int param1Int3);
  }
}
