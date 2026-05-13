package net.minecraft.world.item.crafting;

public abstract class SimpleSmithingRecipe implements SmithingRecipe {
  protected final Recipe.CommonInfo commonInfo;
  
  private PlacementInfo placementInfo;
  
  protected SimpleSmithingRecipe(Recipe.CommonInfo commonInfo) {
    this.commonInfo = commonInfo;
  }
  
  public abstract RecipeSerializer<? extends SimpleSmithingRecipe> getSerializer();
  
  public PlacementInfo placementInfo() {
    if (this.placementInfo == null)
      this.placementInfo = createPlacementInfo(); 
    return this.placementInfo;
  }
  
  protected abstract PlacementInfo createPlacementInfo();
  
  public String group() {
    return "";
  }
  
  public final boolean showNotification() {
    return this.commonInfo.showNotification();
  }
}
