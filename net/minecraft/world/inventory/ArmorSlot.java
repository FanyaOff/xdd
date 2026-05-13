package net.minecraft.world.inventory;

import net.minecraft.resources.Identifier;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

public class ArmorSlot extends Slot {
  private final LivingEntity owner;
  
  private final EquipmentSlot slot;
  
  private final Identifier emptyIcon;
  
  public ArmorSlot(Container inventory, LivingEntity owner, EquipmentSlot slot, int slotIndex, int x, int y, Identifier emptyIcon) {
    super(inventory, slotIndex, x, y);
    this.owner = owner;
    this.slot = slot;
    this.emptyIcon = emptyIcon;
  }
  
  public void setByPlayer(ItemStack itemStack, ItemStack previous) {
    this.owner.onEquipItem(this.slot, previous, itemStack);
    super.setByPlayer(itemStack, previous);
  }
  
  public int getMaxStackSize() {
    return 1;
  }
  
  public boolean mayPlace(ItemStack itemStack) {
    return this.owner.isEquippableInSlot(itemStack, this.slot);
  }
  
  public boolean isActive() {
    return this.owner.canUseSlot(this.slot);
  }
  
  public boolean mayPickup(Player player) {
    ItemStack itemStack = getItem();
    if (!itemStack.isEmpty() && !player.isCreative() && EnchantmentHelper.has(itemStack, EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE))
      return false; 
    return super.mayPickup(player);
  }
  
  public Identifier getNoItemIcon() {
    return this.emptyIcon;
  }
}
