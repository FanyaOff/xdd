package net.minecraft.client.gui.screens.inventory;

import java.util.List;
import java.util.Optional;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.entity.state.ArmorStandRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SmithingTemplateItem;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public class SmithingScreen extends ItemCombinerScreen<SmithingMenu> {
  private static final Identifier ERROR_SPRITE = Identifier.withDefaultNamespace("container/smithing/error");
  
  private static final Identifier EMPTY_SLOT_SMITHING_TEMPLATE_ARMOR_TRIM = Identifier.withDefaultNamespace("container/slot/smithing_template_armor_trim");
  
  private static final Identifier EMPTY_SLOT_SMITHING_TEMPLATE_NETHERITE_UPGRADE = Identifier.withDefaultNamespace("container/slot/smithing_template_netherite_upgrade");
  
  private static final Component MISSING_TEMPLATE_TOOLTIP = Component.translatable("container.upgrade.missing_template_tooltip");
  
  private static final Component ERROR_TOOLTIP = Component.translatable("container.upgrade.error_tooltip");
  
  private static final List<Identifier> EMPTY_SLOT_SMITHING_TEMPLATES = List.of(EMPTY_SLOT_SMITHING_TEMPLATE_ARMOR_TRIM, EMPTY_SLOT_SMITHING_TEMPLATE_NETHERITE_UPGRADE);
  
  private static final int TITLE_LABEL_X = 44;
  
  private static final int TITLE_LABEL_Y = 15;
  
  private static final int ERROR_ICON_WIDTH = 28;
  
  private static final int ERROR_ICON_HEIGHT = 21;
  
  private static final int ERROR_ICON_X = 65;
  
  private static final int ERROR_ICON_Y = 46;
  
  private static final int TOOLTIP_WIDTH = 115;
  
  private static final int ARMOR_STAND_Y_ROT = 210;
  
  private static final int ARMOR_STAND_X_ROT = 25;
  
  private static final Vector3fc ARMOR_STAND_TRANSLATION = new Vector3f(0.0F, 1.0F, 0.0F);
  
  private static final Quaternionfc ARMOR_STAND_ANGLE = (Quaternionfc)new Quaternionf().rotationXYZ(0.43633232F, 0.0F, 3.1415927F);
  
  private static final int ARMOR_STAND_SCALE = 25;
  
  private static final int ARMOR_STAND_LEFT = 121;
  
  private static final int ARMOR_STAND_TOP = 20;
  
  private static final int ARMOR_STAND_RIGHT = 161;
  
  private static final int ARMOR_STAND_BOTTOM = 80;
  
  private final CyclingSlotBackground templateIcon = new CyclingSlotBackground(0);
  
  private final CyclingSlotBackground baseIcon = new CyclingSlotBackground(1);
  
  private final CyclingSlotBackground additionalIcon = new CyclingSlotBackground(2);
  
  private final ArmorStandRenderState armorStandPreview = new ArmorStandRenderState();
  
  public SmithingScreen(SmithingMenu menu, Inventory inventory, Component title) {
    super(menu, inventory, title, Identifier.withDefaultNamespace("textures/gui/container/smithing.png"));
    this.titleLabelX = 44;
    this.titleLabelY = 15;
    this.armorStandPreview.entityType = EntityTypes.ARMOR_STAND;
    this.armorStandPreview.showBasePlate = false;
    this.armorStandPreview.showArms = true;
    this.armorStandPreview.xRot = 25.0F;
    this.armorStandPreview.bodyRot = 210.0F;
  }
  
  protected void subInit() {
    updateArmorStandPreview(this.menu.getSlot(3).getItem());
  }
  
  public void containerTick() {
    super.containerTick();
    Optional<SmithingTemplateItem> template = getTemplateItem();
    this.templateIcon.tick(EMPTY_SLOT_SMITHING_TEMPLATES);
    this.baseIcon.tick(template.<List<Identifier>>map(SmithingTemplateItem::getBaseSlotEmptyIcons).orElse(List.of()));
    this.additionalIcon.tick(template.<List<Identifier>>map(SmithingTemplateItem::getAdditionalSlotEmptyIcons).orElse(List.of()));
  }
  
  private Optional<SmithingTemplateItem> getTemplateItem() {
    ItemStack templateSlotItem = this.menu.getSlot(0).getItem();
    if (!templateSlotItem.isEmpty()) {
      Item item = templateSlotItem.getItem();
      if (item instanceof SmithingTemplateItem) {
        SmithingTemplateItem templateItem = (SmithingTemplateItem)item;
        return Optional.of(templateItem);
      } 
    } 
    return Optional.empty();
  }
  
  public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
    super.extractRenderState(graphics, mouseX, mouseY, a);
    extractOnboardingTooltips(graphics, mouseX, mouseY);
  }
  
  public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
    super.extractBackground(graphics, mouseX, mouseY, a);
    this.templateIcon.extractRenderState(this.menu, graphics, a, this.leftPos, this.topPos);
    this.baseIcon.extractRenderState(this.menu, graphics, a, this.leftPos, this.topPos);
    this.additionalIcon.extractRenderState(this.menu, graphics, a, this.leftPos, this.topPos);
    int x0 = this.leftPos + 121;
    int y0 = this.topPos + 20;
    int x1 = this.leftPos + 161;
    int y1 = this.topPos + 80;
    graphics.entity(this.armorStandPreview, 25.0F, ARMOR_STAND_TRANSLATION, ARMOR_STAND_ANGLE, null, x0, y0, x1, y1);
  }
  
  public void slotChanged(AbstractContainerMenu container, int slotIndex, ItemStack itemStack) {
    if (slotIndex == 3)
      updateArmorStandPreview(itemStack); 
  }
  
  private void updateArmorStandPreview(ItemStack itemStack) {
    assert false : "Decompilation failed at line #125 -> offsets [0]";
    assert false : "Decompilation failed at line #126 -> offsets [10]";
    assert false : "Decompilation failed at line #127 -> offsets [20]";
    assert false : "Decompilation failed at line #128 -> offsets [30]";
    assert false : "Decompilation failed at line #129 -> offsets [40]";
    assert false : "Decompilation failed at line #130 -> offsets [50]";
    assert false : "Decompilation failed at line #131 -> offsets [60]";
    assert false : "Decompilation failed at line #133 -> offsets [70]";
    assert false : "Decompilation failed at line #134 -> offsets [77]";
    assert false : "Decompilation failed at line #135 -> offsets [88]";
    assert false : "Decompilation failed at line #136 -> offsets [101]";
    assert false : "Decompilation failed at line #137 -> offsets [110]";
    assert false : "Decompilation failed at line #139 -> offsets [160]";
    assert false : "Decompilation failed at line #140 -> offsets [170]";
    assert false : "Decompilation failed at line #142 -> offsets [184]";
    assert false : "Decompilation failed at line #144 -> offsets [203]";
    assert false : "Decompilation failed at line #145 -> offsets [206]";
    assert false : "Decompilation failed at line #146 -> offsets [220]";
    assert false : "Decompilation failed at line #147 -> offsets [234]";
    assert false : "Decompilation failed at line #150 -> offsets [248]";
    assert false : "Decompilation failed at line #151 -> offsets [259]";
    assert false : "Decompilation failed at line #155 -> offsets [278]";
  }
  
  protected void extractErrorIcon(GuiGraphicsExtractor graphics, int xo, int yo) {
    if (hasRecipeError())
      graphics.blitSprite(RenderPipelines.GUI_TEXTURED, ERROR_SPRITE, xo + 65, yo + 46, 28, 21); 
  }
  
  private void extractOnboardingTooltips(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
    Optional<Component> tooltip = Optional.empty();
    if (hasRecipeError() && isHovering(65, 46, 28, 21, (double)mouseX, (double)mouseY))
      tooltip = Optional.of(ERROR_TOOLTIP); 
    if (this.hoveredSlot != null) {
      ItemStack template = this.menu.getSlot(0).getItem();
      ItemStack hoveredStack = this.hoveredSlot.getItem();
      if (template.isEmpty()) {
        if (this.hoveredSlot.index == 0)
          tooltip = Optional.of(MISSING_TEMPLATE_TOOLTIP); 
      } else {
        Item item = template.getItem();
        if (item instanceof SmithingTemplateItem) {
          SmithingTemplateItem templateItem = (SmithingTemplateItem)item;
          if (hoveredStack.isEmpty())
            if (this.hoveredSlot.index == 1) {
              tooltip = Optional.of(templateItem.getBaseSlotDescription());
            } else if (this.hoveredSlot.index == 2) {
              tooltip = Optional.of(templateItem.getAdditionSlotDescription());
            }  
        } 
      } 
    } 
    tooltip.ifPresent(component -> graphics.setTooltipForNextFrame(this.font, this.font.split(component, 115), mouseX, mouseY));
  }
  
  private boolean hasRecipeError() {
    return this.menu.hasRecipeError();
  }
}
