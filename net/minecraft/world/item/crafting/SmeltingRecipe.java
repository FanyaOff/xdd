package net.minecraft.world.item.crafting;

import com.mojang.serialization.MapCodec;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;

public class SmeltingRecipe extends AbstractCookingRecipe {
  public static final MapCodec<SmeltingRecipe> MAP_CODEC = cookingMapCodec(SmeltingRecipe::new, 200);
  
  public static final StreamCodec<RegistryFriendlyByteBuf, SmeltingRecipe> STREAM_CODEC = cookingStreamCodec(SmeltingRecipe::new);
  
  public static final RecipeSerializer<SmeltingRecipe> SERIALIZER = new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);
  
  public SmeltingRecipe(Recipe.CommonInfo commonInfo, AbstractCookingRecipe.CookingBookInfo bookInfo, Ingredient ingredient, ItemStackTemplate result, float experience, int cookingTime) {
    super(commonInfo, bookInfo, ingredient, result, experience, cookingTime);
  }
  
  protected Item furnaceIcon() {
    return Items.FURNACE;
  }
  
  public RecipeSerializer<SmeltingRecipe> getSerializer() {
    return SERIALIZER;
  }
  
  public RecipeType<SmeltingRecipe> getType() {
    return RecipeType.SMELTING;
  }
  
  public RecipeBookCategory recipeBookCategory() {
    switch (category()) {
      default:
        throw new MatchException(null, null);
      case BLOCKS:
      
      case FOOD:
      
      case MISC:
        break;
    } 
    return 

      
      RecipeBookCategories.FURNACE_MISC;
  }
}
