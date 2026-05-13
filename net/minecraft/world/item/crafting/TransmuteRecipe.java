package net.minecraft.world.item.crafting;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.datafixers.util.Function7;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.advancements.predicates.MinMaxBounds;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapelessCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.level.Level;

public class TransmuteRecipe extends NormalCraftingRecipe {
  private static final int MIN_MATERIAL_COUNT = 1;
  
  private static final int MAX_MATERIAL_COUNT = 8;
  
  public static final MinMaxBounds.Ints DEFAULT_MATERIAL_COUNT = MinMaxBounds.Ints.exactly(1);
  
  public static final MinMaxBounds.Ints FULL_RANGE_MATERIAL_COUNT = MinMaxBounds.Ints.between(1, 8);
  
  public static final Codec<MinMaxBounds.Ints> MATERIAL_COUNT_BOUNDS = MinMaxBounds.Ints.CODEC.validate(MinMaxBounds.validateContainedInRange((MinMaxBounds<Number>)FULL_RANGE_MATERIAL_COUNT));
  
  public static final MapCodec<TransmuteRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group((App)
        Recipe.CommonInfo.MAP_CODEC.forGetter(o -> o.commonInfo), (App)
        CraftingRecipe.CraftingBookInfo.MAP_CODEC.forGetter(o -> o.bookInfo), (App)
        Ingredient.CODEC.fieldOf("input").forGetter(o -> o.input), (App)
        Ingredient.CODEC.fieldOf("material").forGetter(o -> o.material), (App)
        MATERIAL_COUNT_BOUNDS.optionalFieldOf("material_count", DEFAULT_MATERIAL_COUNT).forGetter(o -> o.materialCount), (App)
        ItemStackTemplate.CODEC.fieldOf("result").forGetter(o -> o.result), (App)
        Codec.BOOL.optionalFieldOf("add_material_count_to_result", Boolean.valueOf(false)).forGetter(o -> o.addMaterialCountToResult))
      .apply((Applicative)i, TransmuteRecipe::new));
  
  public static final StreamCodec<RegistryFriendlyByteBuf, TransmuteRecipe> STREAM_CODEC = (StreamCodec)StreamCodec.composite((StreamCodec)Recipe.CommonInfo.STREAM_CODEC, o -> 
      o.commonInfo, (StreamCodec)CraftingRecipe.CraftingBookInfo.STREAM_CODEC, o -> 
      o.bookInfo, (StreamCodec)Ingredient.CONTENTS_STREAM_CODEC, o -> 
      o.input, (StreamCodec)Ingredient.CONTENTS_STREAM_CODEC, o -> 
      o.material, MinMaxBounds.Ints.STREAM_CODEC, o -> 
      o.materialCount, (StreamCodec)ItemStackTemplate.STREAM_CODEC, o -> 
      o.result, ByteBufCodecs.BOOL, o -> 
      o.addMaterialCountToResult, TransmuteRecipe::new);
  
  public static final RecipeSerializer<TransmuteRecipe> SERIALIZER = new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);
  
  private final Ingredient input;
  
  private final Ingredient material;
  
  private final MinMaxBounds.Ints materialCount;
  
  private final ItemStackTemplate result;
  
  private final boolean addMaterialCountToResult;
  
  public TransmuteRecipe(Recipe.CommonInfo commonInfo, CraftingRecipe.CraftingBookInfo bookInfo, Ingredient input, Ingredient material, MinMaxBounds.Ints materialCount, ItemStackTemplate result, boolean addMaterialCountToResult) {
    super(commonInfo, bookInfo);
    this.input = input;
    this.material = material;
    this.materialCount = materialCount;
    this.result = result;
    this.addMaterialCountToResult = addMaterialCountToResult;
  }
  
  public static ItemStack createWithOriginalComponents(ItemStackTemplate target, ItemStack input) {
    return createWithOriginalComponents(target, input, 0);
  }
  
  public static ItemStack createWithOriginalComponents(ItemStackTemplate target, ItemStack input, int extraCount) {
    return target.apply(target.count() + extraCount, input.getComponentsPatch());
  }
  
  private int computeResultSize(int materialCount) {
    return this.addMaterialCountToResult ? (materialCount + this.result.count()) : this.result.count();
  }
  
  private ItemStack computeResult(ItemStack inputIngredient, int materialCount) {
    return createWithOriginalComponents(this.result, inputIngredient, materialCount);
  }
  
  public boolean matches(CraftingInput input, Level level) {
    int minMaterialCount = minMaterialCount();
    int maxMaterialCount = maxMaterialCount();
    if (input.ingredientCount() < minMaterialCount + 1 || input.ingredientCount() > maxMaterialCount + 1)
      return false; 
    ItemStack foundInput = null;
    int materialCount = 0;
    for (int slot = 0; slot < input.size(); slot++) {
      ItemStack stack = input.getItem(slot);
      if (!stack.isEmpty())
        if (this.input.test(stack)) {
          if (foundInput != null)
            return false; 
          foundInput = stack;
        } else if (this.material.test(stack)) {
          materialCount++;
          if (materialCount > maxMaterialCount)
            return false; 
        } else {
          return false;
        }  
    } 
    if (foundInput == null || foundInput.isEmpty() || !this.materialCount.matches(materialCount))
      return false; 
    int resultCount = computeResultSize(materialCount);
    if (resultCount != 1)
      return true; 
    ItemStack result = computeResult(foundInput, 0);
    if (result.isEmpty())
      return false; 
    return !ItemStack.isSameItemSameComponents(foundInput, result);
  }
  
  public ItemStack assemble(CraftingInput input) {
    if (this.addMaterialCountToResult) {
      int materialCount = 0;
      ItemStack inputIngredient = ItemStack.EMPTY;
      for (int i = 0; i < input.size(); i++) {
        ItemStack itemStack = input.getItem(i);
        if (!itemStack.isEmpty())
          if (this.input.test(itemStack)) {
            inputIngredient = itemStack;
          } else if (this.material.test(itemStack)) {
            materialCount++;
          }  
      } 
      return computeResult(inputIngredient, materialCount);
    } 
    for (int slot = 0; slot < input.size(); slot++) {
      ItemStack itemStack = input.getItem(slot);
      if (!itemStack.isEmpty() && this.input.test(itemStack))
        return computeResult(itemStack, 0); 
    } 
    return ItemStack.EMPTY;
  }
  
  public List<RecipeDisplay> display() {
    List<RecipeDisplay> displays = new ArrayList<>();
    List<SlotDisplay> ingredientSlots = new ArrayList<>();
    ingredientSlots.add(this.input.display());
    SlotDisplay materialDisplay = this.material.display();
    int maxMaterialCount = maxMaterialCount();
    int minMaterialCount = minMaterialCount();
    for (int materialCount = minMaterialCount; materialCount <= maxMaterialCount; materialCount++) {
      ingredientSlots.add(materialDisplay);
      int resultCount = computeResultSize(materialCount);
      displays.add(new ShapelessCraftingRecipeDisplay(
            List.copyOf(ingredientSlots), new SlotDisplay.ItemStackSlotDisplay(
              this.result.withCount(resultCount)), new SlotDisplay.ItemSlotDisplay(Items.CRAFTING_TABLE)));
    } 
    return displays;
  }
  
  private int minMaterialCount() {
    return this.materialCount.min().orElse(Integer.valueOf(1));
  }
  
  private int maxMaterialCount() {
    return this.materialCount.max().orElse(Integer.valueOf(8));
  }
  
  public RecipeSerializer<TransmuteRecipe> getSerializer() {
    return SERIALIZER;
  }
  
  protected PlacementInfo createPlacementInfo() {
    int maxMaterialCount = maxMaterialCount();
    List<Ingredient> ingredients = new ArrayList<>(1 + maxMaterialCount);
    ingredients.add(this.input);
    ingredients.addAll(Collections.nCopies(maxMaterialCount, this.material));
    return PlacementInfo.create(ingredients);
  }
}
