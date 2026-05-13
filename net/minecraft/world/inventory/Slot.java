package net.minecraft.world.inventory;

import java.util.Optional;
import net.minecraft.resources.Identifier;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public class Slot {
  private final int slot;
  
  public final Container container;
  
  public int index;
  
  public final int x;
  
  public final int y;
  
  public Slot(Container container, int slot, int x, int y) {
    this.container = container;
    this.slot = slot;
    this.x = x;
    this.y = y;
  }
  
  public void onQuickCraft(ItemStack picked, ItemStack original) {
    int count = original.getCount() - picked.getCount();
    if (count > 0)
      onQuickCraft(original, count); 
  }
  
  protected void onQuickCraft(ItemStack picked, int count) {}
  
  protected void onSwapCraft(int count) {}
  
  protected void checkTakeAchievements(ItemStack carried) {}
  
  public void onTake(Player player, ItemStack carried) {
    setChanged();
  }
  
  public boolean mayPlace(ItemStack itemStack) {
    return true;
  }
  
  public ItemStack getItem() {
    return this.container.getItem(this.slot);
  }
  
  public boolean hasItem() {
    return !getItem().isEmpty();
  }
  
  public void setByPlayer(ItemStack itemStack) {
    setByPlayer(itemStack, getItem());
  }
  
  public void setByPlayer(ItemStack itemStack, ItemStack previous) {
    set(itemStack);
  }
  
  public void set(ItemStack itemStack) {
    this.container.setItem(this.slot, itemStack);
    setChanged();
  }
  
  public void setChanged() {
    this.container.setChanged();
  }
  
  public int getMaxStackSize() {
    return this.container.getMaxStackSize();
  }
  
  public int getMaxStackSize(ItemStack itemStack) {
    return Math.min(getMaxStackSize(), itemStack.getMaxStackSize());
  }
  
  public Identifier getNoItemIcon() {
    return null;
  }
  
  public ItemStack remove(int amount) {
    return this.container.removeItem(this.slot, amount);
  }
  
  public boolean mayPickup(Player player) {
    return true;
  }
  
  public boolean isActive() {
    return true;
  }
  
  public Optional<ItemStack> tryRemove(int amount, int maxAmount, Player player) {
    if (!mayPickup(player))
      return Optional.empty(); 
    if (!allowModification(player) && maxAmount < getItem().getCount())
      return Optional.empty(); 
    amount = Math.min(amount, maxAmount);
    ItemStack result = remove(amount);
    if (result.isEmpty())
      return Optional.empty(); 
    if (getItem().isEmpty())
      setByPlayer(ItemStack.EMPTY, result); 
    return Optional.of(result);
  }
  
  public ItemStack safeTake(int amount, int maxAmount, Player player) {
    Optional<ItemStack> result = tryRemove(amount, maxAmount, player);
    result.ifPresent(item -> onTake(player, item));
    return result.orElse(ItemStack.EMPTY);
  }
  
  public ItemStack safeInsert(ItemStack stack) {
    return safeInsert(stack, stack.getCount());
  }
  
  public ItemStack safeInsert(ItemStack inputStack, int inputAmount) {
    if (inputStack.isEmpty() || !mayPlace(inputStack))
      return inputStack; 
    ItemStack slotStack = getItem();
    int transferableItemCount = Math.min(Math.min(inputAmount, inputStack.getCount()), getMaxStackSize(inputStack) - slotStack.getCount());
    if (transferableItemCount <= 0)
      return inputStack; 
    if (slotStack.isEmpty()) {
      setByPlayer(inputStack.split(transferableItemCount));
    } else if (ItemStack.isSameItemSameComponents(slotStack, inputStack)) {
      inputStack.shrink(transferableItemCount);
      slotStack.grow(transferableItemCount);
      setByPlayer(slotStack);
    } 
    return inputStack;
  }
  
  public boolean allowModification(Player player) {
    return (mayPickup(player) && mayPlace(getItem()));
  }
  
  public int getContainerSlot() {
    return this.slot;
  }
  
  public boolean isHighlightable() {
    return true;
  }
  
  public boolean isFake() {
    return false;
  }
}
