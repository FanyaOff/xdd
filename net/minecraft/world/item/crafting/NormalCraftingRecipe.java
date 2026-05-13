package net.minecraft.world.item.crafting;

public abstract class NormalCraftingRecipe implements CraftingRecipe {
  protected final Recipe.CommonInfo commonInfo;
  
  protected final CraftingRecipe.CraftingBookInfo bookInfo;
  
  private PlacementInfo placementInfo;
  
  protected NormalCraftingRecipe(Recipe.CommonInfo commonInfo, CraftingRecipe.CraftingBookInfo bookInfo) {
    this.commonInfo = commonInfo;
    this.bookInfo = bookInfo;
  }
  
  public abstract RecipeSerializer<? extends NormalCraftingRecipe> getSerializer();
  
  public final String group() {
    return this.bookInfo.group();
  }
  
  public final CraftingBookCategory category() {
    return this.bookInfo.category();
  }
  
  public final boolean showNotification() {
    return this.commonInfo.showNotification();
  }
  
  protected abstract PlacementInfo createPlacementInfo();
  
  public final PlacementInfo placementInfo() {
    if (this.placementInfo == null)
      this.placementInfo = createPlacementInfo(); 
    return this.placementInfo;
  }
}
