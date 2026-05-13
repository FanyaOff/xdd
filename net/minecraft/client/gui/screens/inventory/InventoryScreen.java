package net.minecraft.client.gui.screens.inventory;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenPosition;
import net.minecraft.client.gui.screens.recipebook.CraftingRecipeBookComponent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public class InventoryScreen extends AbstractRecipeBookScreen<InventoryMenu> {
  private float xMouse;
  
  private float yMouse;
  
  private boolean buttonClicked;
  
  private final EffectsInInventory effects;
  
  public InventoryScreen(Player player) {
    super(player.inventoryMenu, new CraftingRecipeBookComponent(player.inventoryMenu), player.getInventory(), Component.translatable("container.crafting"));
    this.titleLabelX = 97;
    this.effects = new EffectsInInventory(this);
  }
  
  public void containerTick() {
    super.containerTick();
    if (this.minecraft.player.hasInfiniteMaterials())
      this.minecraft.gui.setScreen(new CreativeModeInventoryScreen(this.minecraft.player, this.minecraft.player.connection.enabledFeatures(), this.minecraft.options.operatorItemsTab().get())); 
  }
  
  protected void init() {
    if (this.minecraft.player.hasInfiniteMaterials()) {
      this.minecraft.gui.setScreen(new CreativeModeInventoryScreen(this.minecraft.player, this.minecraft.player.connection.enabledFeatures(), this.minecraft.options.operatorItemsTab().get()));
      return;
    } 
    super.init();
  }
  
  protected ScreenPosition getRecipeBookButtonPosition() {
    return new ScreenPosition(this.leftPos + 104, this.height / 2 - 22);
  }
  
  protected void onRecipeBookButtonClick() {
    this.buttonClicked = true;
  }
  
  protected void extractLabels(GuiGraphicsExtractor graphics, int xm, int ym) {
    graphics.text(this.font, this.title, this.titleLabelX, this.titleLabelY, -12566464, false);
  }
  
  public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
    this.effects.extractRenderState(graphics, mouseX, mouseY);
    super.extractRenderState(graphics, mouseX, mouseY, a);
    this.xMouse = (float)mouseX;
    this.yMouse = (float)mouseY;
  }
  
  public boolean showsActiveEffects() {
    return this.effects.canSeeEffects();
  }
  
  protected boolean isBiggerResultSlot() {
    return false;
  }
  
  public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
    super.extractBackground(graphics, mouseX, mouseY, a);
    int xo = this.leftPos;
    int yo = this.topPos;
    graphics.blit(RenderPipelines.GUI_TEXTURED, INVENTORY_LOCATION, xo, yo, 0.0F, 0.0F, this.imageWidth, this.imageHeight, 256, 256);
    extractEntityInInventoryFollowsMouse(graphics, xo + 26, yo + 8, xo + 75, yo + 78, 30, 0.0625F, this.xMouse, this.yMouse, this.minecraft.player);
  }
  
  public static void extractEntityInInventoryFollowsMouse(GuiGraphicsExtractor graphics, int x0, int y0, int x1, int y1, int size, float offsetY, float mouseX, float mouseY, LivingEntity entity) {
    float centerX = (float)(x0 + x1) / 2.0F;
    float centerY = (float)(y0 + y1) / 2.0F;
    float xAngle = (float)Math.atan((double)((centerX - mouseX) / 40.0F));
    float yAngle = (float)Math.atan((double)((centerY - mouseY) / 40.0F));
    Quaternionf rotation = new Quaternionf().rotateZ(3.1415927F);
    Quaternionf xRotation = new Quaternionf().rotateX(yAngle * 20.0F * 0.017453292F);
    rotation.mul((Quaternionfc)xRotation);
    EntityRenderState renderState = extractRenderState(entity);
    if (renderState instanceof LivingEntityRenderState) {
      LivingEntityRenderState livingRenderState = (LivingEntityRenderState)renderState;
      livingRenderState.bodyRot = 180.0F + xAngle * 20.0F;
      livingRenderState.yRot = xAngle * 20.0F;
      if (livingRenderState.pose != Pose.FALL_FLYING) {
        livingRenderState.xRot = -yAngle * 20.0F;
      } else {
        livingRenderState.xRot = 0.0F;
      } 
      livingRenderState.boundingBoxWidth /= livingRenderState.scale;
      livingRenderState.boundingBoxHeight /= livingRenderState.scale;
      livingRenderState.scale = 1.0F;
    } 
    Vector3f translation = new Vector3f(0.0F, renderState.boundingBoxHeight / 2.0F + offsetY, 0.0F);
    graphics.entity(renderState, (float)size, (Vector3fc)translation, (Quaternionfc)rotation, (Quaternionfc)xRotation, x0, y0, x1, y1);
  }
  
  private static EntityRenderState extractRenderState(LivingEntity entity) {
    EntityRenderDispatcher entityRenderDispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
    EntityRenderer<? super LivingEntity, ?> renderer = entityRenderDispatcher.getRenderer(entity);
    EntityRenderState renderState = (EntityRenderState)renderer.createRenderState(entity, 1.0F);
    renderState.shadowPieces.clear();
    renderState.outlineColor = 0;
    return renderState;
  }
  
  public boolean mouseReleased(MouseButtonEvent event) {
    if (this.buttonClicked) {
      this.buttonClicked = false;
      return true;
    } 
    return super.mouseReleased(event);
  }
}
