package net.minecraft.client.gui.screens.inventory;

public interface MenuAccess<T extends net.minecraft.world.inventory.AbstractContainerMenu> {
  T getMenu();
}
