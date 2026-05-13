package net.minecraft.client.gui.screens.inventory;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.navigation.ScreenPosition;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.client.gui.screens.recipebook.RecipeUpdateListener;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.RecipeBookMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.crafting.display.RecipeDisplay;

public abstract class AbstractRecipeBookScreen<T extends RecipeBookMenu> extends AbstractContainerScreen<T> implements RecipeUpdateListener {
  private final RecipeBookComponent<?> recipeBookComponent;
  
  private boolean widthTooNarrow;
  
  public AbstractRecipeBookScreen(T menu, RecipeBookComponent<?> recipeBookComponent, Inventory inventory, Component title) {
    super(menu, inventory, title);
    this.recipeBookComponent = recipeBookComponent;
  }
  
  protected void init() {
    super.init();
    this.widthTooNarrow = (this.width < 379);
    this.recipeBookComponent.init(this.width, this.height, this.minecraft, this.widthTooNarrow);
    this.leftPos = this.recipeBookComponent.updateScreenPosition(this.width, this.imageWidth);
    initButton();
  }
  
  private void initButton() {
    ScreenPosition buttonPos = getRecipeBookButtonPosition();
    addRenderableWidget((T)new ImageButton(buttonPos.x(), buttonPos.y(), 20, 18, RecipeBookComponent.RECIPE_BUTTON_SPRITES, button -> {
            this.recipeBookComponent.toggleVisibility();
            this.leftPos = this.recipeBookComponent.updateScreenPosition(this.width, this.imageWidth);
            ScreenPosition updatedButtonPos = getRecipeBookButtonPosition();
            button.setPosition(updatedButtonPos.x(), updatedButtonPos.y());
            onRecipeBookButtonClick();
          }));
    addWidget((T)this.recipeBookComponent);
  }
  
  protected void onRecipeBookButtonClick() {}
  
  public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
    if (this.recipeBookComponent.isVisible() && this.widthTooNarrow) {
      extractBackground(graphics, mouseX, mouseY, a);
    } else {
      extractContents(graphics, mouseX, mouseY, a);
    } 
    graphics.nextStratum();
    this.recipeBookComponent.extractRenderState(graphics, mouseX, mouseY, a);
    graphics.nextStratum();
    extractCarriedItem(graphics, mouseX, mouseY);
    extractTooltip(graphics, mouseX, mouseY);
    this.recipeBookComponent.extractTooltip(graphics, mouseX, mouseY, this.hoveredSlot);
  }
  
  protected void extractSlots(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
    super.extractSlots(graphics, mouseX, mouseY);
    this.recipeBookComponent.extractGhostRecipe(graphics, isBiggerResultSlot());
  }
  
  protected boolean isBiggerResultSlot() {
    return true;
  }
  
  public boolean charTyped(CharacterEvent event) {
    if (this.recipeBookComponent.charTyped(event))
      return true; 
    return super.charTyped(event);
  }
  
  public boolean keyPressed(KeyEvent event) {
    if (this.recipeBookComponent.keyPressed(event))
      return true; 
    return super.keyPressed(event);
  }
  
  public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
    if (this.recipeBookComponent.mouseClicked(event, doubleClick)) {
      setFocused(this.recipeBookComponent);
      return true;
    } 
    if (this.widthTooNarrow && this.recipeBookComponent.isVisible())
      return true; 
    return super.mouseClicked(event, doubleClick);
  }
  
  public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
    if (this.recipeBookComponent.mouseDragged(event, dx, dy))
      return true; 
    return super.mouseDragged(event, dx, dy);
  }
  
  protected boolean isHovering(int left, int top, int w, int h, double xm, double ym) {
    return ((!this.widthTooNarrow || !this.recipeBookComponent.isVisible()) && super.isHovering(left, top, w, h, xm, ym));
  }
  
  protected boolean hasClickedOutside(double mx, double my, int xo, int yo) {
    boolean clickedOutside = (mx < (double)xo || my < (double)yo || mx >= (double)(xo + this.imageWidth) || my >= (double)(yo + this.imageHeight));
    return (this.recipeBookComponent.hasClickedOutside(mx, my, this.leftPos, this.topPos, this.imageWidth, this.imageHeight) && clickedOutside);
  }
  
  protected void slotClicked(Slot slot, int slotId, int buttonNum, ContainerInput containerInput) {
    super.slotClicked(slot, slotId, buttonNum, containerInput);
    this.recipeBookComponent.slotClicked(slot);
  }
  
  public void containerTick() {
    super.containerTick();
    this.recipeBookComponent.tick();
  }
  
  public void recipesUpdated() {
    this.recipeBookComponent.recipesUpdated();
  }
  
  public void fillGhostRecipe(RecipeDisplay display) {
    this.recipeBookComponent.fillGhostRecipe(display);
  }
  
  protected abstract ScreenPosition getRecipeBookButtonPosition();
}
