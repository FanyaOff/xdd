package net.minecraft.world.inventory;

import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

public class ResultSlot extends Slot {
  private final CraftingContainer craftSlots;
  
  private final Player player;
  
  private int removeCount;
  
  public ResultSlot(Player player, CraftingContainer craftSlots, Container container, int id, int x, int y) {
    super(container, id, x, y);
    this.player = player;
    this.craftSlots = craftSlots;
  }
  
  public boolean mayPlace(ItemStack itemStack) {
    return false;
  }
  
  public ItemStack remove(int amount) {
    if (hasItem())
      this.removeCount += Math.min(amount, getItem().getCount()); 
    return super.remove(amount);
  }
  
  protected void onQuickCraft(ItemStack picked, int count) {
    this.removeCount += count;
    checkTakeAchievements(picked);
  }
  
  protected void onSwapCraft(int count) {
    this.removeCount += count;
  }
  
  protected void checkTakeAchievements(ItemStack carried) {
    if (this.removeCount > 0)
      carried.onCraftedBy(this.player, this.removeCount); 
    Container container = this.container;
    if (container instanceof RecipeCraftingHolder) {
      RecipeCraftingHolder recipeCraftingHolder = (RecipeCraftingHolder)container;
      recipeCraftingHolder.awardUsedRecipes(this.player, this.craftSlots.getItems());
    } 
    this.removeCount = 0;
  }
  
  private static NonNullList<ItemStack> copyAllInputItems(CraftingInput input) {
    NonNullList<ItemStack> result = NonNullList.withSize(input.size(), ItemStack.EMPTY);
    for (int slot = 0; slot < result.size(); slot++)
      result.set(slot, input.getItem(slot)); 
    return result;
  }
  
  private NonNullList<ItemStack> getRemainingItems(CraftingInput input, Level level) {
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      return serverLevel.recipeAccess().<CraftingInput, CraftingRecipe>getRecipeFor(RecipeType.CRAFTING, input, serverLevel)
        .map(recipe -> recipe.value().getRemainingItems(input))
        .orElseGet(() -> copyAllInputItems(input));
    } 
    return CraftingRecipe.defaultCraftingReminder(input);
  }
  
  public void onTake(Player player, ItemStack carried) {
    checkTakeAchievements(carried);
    CraftingInput.Positioned positionedRecipe = this.craftSlots.asPositionedCraftInput();
    CraftingInput input = positionedRecipe.input();
    int recipeLeft = positionedRecipe.left();
    int recipeTop = positionedRecipe.top();
    NonNullList<ItemStack> remaining = getRemainingItems(input, player.level());
    for (int y = 0; y < input.height(); y++) {
      for (int x = 0; x < input.width(); x++) {
        int slot = x + recipeLeft + (y + recipeTop) * this.craftSlots.getWidth();
        ItemStack itemStack = this.craftSlots.getItem(slot);
        ItemStack replacement = remaining.get(x + y * input.width());
        if (!itemStack.isEmpty()) {
          this.craftSlots.removeItem(slot, 1);
          itemStack = this.craftSlots.getItem(slot);
        } 
        if (!replacement.isEmpty())
          if (itemStack.isEmpty()) {
            this.craftSlots.setItem(slot, replacement);
          } else if (ItemStack.isSameItemSameComponents(itemStack, replacement)) {
            replacement.grow(itemStack.getCount());
            this.craftSlots.setItem(slot, replacement);
          } else if (!this.player.getInventory().add(replacement)) {
            this.player.drop(replacement, false);
          }  
      } 
    } 
  }
  
  public boolean isFake() {
    return true;
  }
}
