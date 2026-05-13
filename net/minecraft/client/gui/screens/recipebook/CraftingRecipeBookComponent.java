package net.minecraft.client.gui.screens.recipebook;

import java.util.List;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.entity.player.StackedItemContents;
import net.minecraft.world.inventory.AbstractCraftingMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;

public class CraftingRecipeBookComponent extends RecipeBookComponent<AbstractCraftingMenu> {
  private static final WidgetSprites FILTER_BUTTON_SPRITES = new WidgetSprites(
      Identifier.withDefaultNamespace("recipe_book/filter_enabled"), 
      Identifier.withDefaultNamespace("recipe_book/filter_disabled"), 
      Identifier.withDefaultNamespace("recipe_book/filter_enabled_highlighted"), 
      Identifier.withDefaultNamespace("recipe_book/filter_disabled_highlighted"));
  
  private static final Component ONLY_CRAFTABLES_TOOLTIP = Component.translatable("gui.recipebook.toggleRecipes.craftable");
  
  private static final List<RecipeBookComponent.TabInfo> TABS = List.of(new RecipeBookComponent.TabInfo(SearchRecipeBookCategory.CRAFTING), new RecipeBookComponent.TabInfo(Items.IRON_AXE, Items.GOLDEN_SWORD, RecipeBookCategories.CRAFTING_EQUIPMENT), new RecipeBookComponent.TabInfo(Items.BRICKS, RecipeBookCategories.CRAFTING_BUILDING_BLOCKS), new RecipeBookComponent.TabInfo(Items.LAVA_BUCKET, Items.APPLE, RecipeBookCategories.CRAFTING_MISC), new RecipeBookComponent.TabInfo(Items.REDSTONE, RecipeBookCategories.CRAFTING_REDSTONE));
  
  public CraftingRecipeBookComponent(AbstractCraftingMenu menu) {
    super(menu, TABS);
  }
  
  protected boolean isCraftingSlot(Slot slot) {
    return (this.menu.getResultSlot() == slot || this.menu.getInputGridSlots().contains(slot));
  }
  
  private boolean canDisplay(RecipeDisplay display) {
    assert false : "Decompilation failed at line #47 -> offsets [0]";
    assert false : "Decompilation failed at line #48 -> offsets [11]";
    assert false : "Decompilation failed at line #50 -> offsets [22, 133]";
    assert false : "Decompilation failed at line #51 -> offsets [68]";
    assert false : "Decompilation failed at line #52 -> offsets [75]";
    assert false : "Decompilation failed at line #53 -> offsets [101]";
    assert false : "Decompilation failed at line #54 -> offsets [108]";
    assert false : "Decompilation failed at line #55 -> offsets [132]";
  }
  
  protected void fillGhostRecipe(GhostSlots ghostSlots, RecipeDisplay recipe, ContextMap context) {
    assert false : "Decompilation failed at line #61 -> offsets [0]";
    assert false : "Decompilation failed at line #62 -> offsets [21]";
    assert false : "Decompilation failed at line #63 -> offsets [68]";
    assert false : "Decompilation failed at line #64 -> offsets [75]";
    assert false : "Decompilation failed at line #65 -> offsets [87]";
    assert false : "Decompilation failed at line #70 -> offsets [134]";
    assert false : "Decompilation failed at line #71 -> offsets [137]";
    assert false : "Decompilation failed at line #72 -> offsets [144]";
    assert false : "Decompilation failed at line #73 -> offsets [156]";
    assert false : "Decompilation failed at line #74 -> offsets [178, 220]";
    assert false : "Decompilation failed at line #75 -> offsets [188]";
    assert false : "Decompilation failed at line #77 -> offsets [226]";
    assert false : "Decompilation failed at line #82 -> offsets [229]";
  }
  
  protected WidgetSprites getFilterButtonTextures() {
    return FILTER_BUTTON_SPRITES;
  }
  
  protected Component getRecipeFilterName() {
    return ONLY_CRAFTABLES_TOOLTIP;
  }
  
  protected void selectMatchingRecipes(RecipeCollection collection, StackedItemContents stackedContents) {
    collection.selectRecipes(stackedContents, this::canDisplay);
  }
}
