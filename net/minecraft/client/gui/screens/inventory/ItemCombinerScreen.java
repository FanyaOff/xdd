package net.minecraft.client.gui.screens.inventory;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerListener;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.item.ItemStack;

public abstract class ItemCombinerScreen<T extends ItemCombinerMenu> extends AbstractContainerScreen<T> implements ContainerListener {
  private final Identifier menuResource;
  
  public ItemCombinerScreen(T menu, Inventory inventory, Component title, Identifier menuResource) {
    super(menu, inventory, title);
    this.menuResource = menuResource;
  }
  
  protected void subInit() {}
  
  protected void init() {
    super.init();
    subInit();
    ((ItemCombinerMenu)this.menu).addSlotListener(this);
  }
  
  public void removed() {
    super.removed();
    ((ItemCombinerMenu)this.menu).removeSlotListener(this);
  }
  
  public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
    super.extractBackground(graphics, mouseX, mouseY, a);
    graphics.blit(RenderPipelines.GUI_TEXTURED, this.menuResource, this.leftPos, this.topPos, 0.0F, 0.0F, this.imageWidth, this.imageHeight, 256, 256);
    extractErrorIcon(graphics, this.leftPos, this.topPos);
  }
  
  protected abstract void extractErrorIcon(GuiGraphicsExtractor paramGuiGraphicsExtractor, int paramInt1, int paramInt2);
  
  public void dataChanged(AbstractContainerMenu container, int id, int value) {}
  
  public void slotChanged(AbstractContainerMenu container, int slotIndex, ItemStack itemStack) {}
}
