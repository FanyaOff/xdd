package net.minecraft.world.inventory;

import net.minecraft.world.item.ItemStack;

public interface ContainerListener {
  void slotChanged(AbstractContainerMenu paramAbstractContainerMenu, int paramInt, ItemStack paramItemStack);
  
  void dataChanged(AbstractContainerMenu paramAbstractContainerMenu, int paramInt1, int paramInt2);
}
