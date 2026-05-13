package net.minecraft.client.gui;

import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public interface ItemSlotMouseAction {
  boolean matches(Slot paramSlot);
  
  boolean onMouseScrolled(double paramDouble1, double paramDouble2, int paramInt, ItemStack paramItemStack);
  
  void onStopHovering(Slot paramSlot);
  
  void onSlotClicked(Slot paramSlot, ContainerInput paramContainerInput);
}
