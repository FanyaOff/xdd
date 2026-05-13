package net.minecraft.world.inventory;

import java.util.Optional;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public class NonInteractiveResultSlot extends Slot {
  public NonInteractiveResultSlot(Container container, int id, int x, int y) {
    super(container, id, x, y);
  }
  
  public void onQuickCraft(ItemStack picked, ItemStack original) {}
  
  public boolean mayPickup(Player player) {
    return false;
  }
  
  public Optional<ItemStack> tryRemove(int amount, int maxAmount, Player player) {
    return Optional.empty();
  }
  
  public ItemStack safeTake(int amount, int maxAmount, Player player) {
    return ItemStack.EMPTY;
  }
  
  public ItemStack safeInsert(ItemStack stack) {
    return stack;
  }
  
  public ItemStack safeInsert(ItemStack inputStack, int inputAmount) {
    return safeInsert(inputStack);
  }
  
  public boolean allowModification(Player player) {
    return false;
  }
  
  public boolean mayPlace(ItemStack itemStack) {
    return false;
  }
  
  public ItemStack remove(int amount) {
    return ItemStack.EMPTY;
  }
  
  public void onTake(Player player, ItemStack carried) {}
  
  public boolean isHighlightable() {
    return false;
  }
  
  public boolean isFake() {
    return true;
  }
}
