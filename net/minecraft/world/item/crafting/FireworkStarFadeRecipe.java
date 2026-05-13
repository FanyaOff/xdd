package net.minecraft.world.item.crafting;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.datafixers.util.Function3;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.level.Level;

public class FireworkStarFadeRecipe extends CustomRecipe {
  public static final MapCodec<FireworkStarFadeRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group((App)
        Ingredient.CODEC.fieldOf("target").forGetter(o -> o.target), (App)
        Ingredient.CODEC.fieldOf("dye").forGetter(o -> o.dye), (App)
        ItemStackTemplate.CODEC.fieldOf("result").forGetter(o -> o.result))
      .apply((Applicative)i, FireworkStarFadeRecipe::new));
  
  public static final StreamCodec<RegistryFriendlyByteBuf, FireworkStarFadeRecipe> STREAM_CODEC = StreamCodec.composite(Ingredient.CONTENTS_STREAM_CODEC, o -> 
      o.target, Ingredient.CONTENTS_STREAM_CODEC, o -> 
      o.dye, ItemStackTemplate.STREAM_CODEC, o -> 
      o.result, FireworkStarFadeRecipe::new);
  
  public static final RecipeSerializer<FireworkStarFadeRecipe> SERIALIZER = new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);
  
  private final Ingredient target;
  
  private final Ingredient dye;
  
  private final ItemStackTemplate result;
  
  public FireworkStarFadeRecipe(Ingredient target, Ingredient dye, ItemStackTemplate result) {
    this.target = target;
    this.dye = dye;
    this.result = result;
  }
  
  public boolean matches(CraftingInput input, Level level) {
    if (input.ingredientCount() < 2)
      return false; 
    boolean hasDye = false;
    boolean hasTarget = false;
    for (int slot = 0; slot < input.size(); slot++) {
      ItemStack itemStack = input.getItem(slot);
      if (!itemStack.isEmpty())
        if (this.dye.test(itemStack) && itemStack.has(DataComponents.DYE)) {
          hasDye = true;
        } else if (this.target.test(itemStack)) {
          if (hasTarget)
            return false; 
          hasTarget = true;
        } else {
          return false;
        }  
    } 
    return (hasTarget && hasDye);
  }
  
  public ItemStack assemble(CraftingInput input) {
    IntArrayList intArrayList = new IntArrayList();
    ItemStack targetStack = null;
    for (int slot = 0; slot < input.size(); slot++) {
      ItemStack itemStack = input.getItem(slot);
      if (this.dye.test(itemStack)) {
        DyeColor dye = itemStack.<DyeColor>getOrDefault(DataComponents.DYE, DyeColor.WHITE);
        intArrayList.add(dye.getFireworkColor());
      } else if (this.target.test(itemStack)) {
        targetStack = itemStack;
      } 
    } 
    if (targetStack == null || intArrayList.isEmpty())
      return ItemStack.EMPTY; 
    ItemStack result = TransmuteRecipe.createWithOriginalComponents(this.result, targetStack);
    result.update(DataComponents.FIREWORK_EXPLOSION, FireworkExplosion.DEFAULT, intArrayList, FireworkExplosion::withFadeColors);
    return result;
  }
  
  public RecipeSerializer<FireworkStarFadeRecipe> getSerializer() {
    return SERIALIZER;
  }
}
