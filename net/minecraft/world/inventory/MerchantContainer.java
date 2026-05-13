package net.minecraft.world.inventory;

import net.minecraft.core.NonNullList;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;

public class MerchantContainer implements Container {
  private final Merchant merchant;
  
  private final NonNullList<ItemStack> itemStacks = NonNullList.withSize(3, ItemStack.EMPTY);
  
  private MerchantOffer activeOffer;
  
  private int selectionHint;
  
  private int futureXp;
  
  public MerchantContainer(Merchant villager) {
    this.merchant = villager;
  }
  
  public int getContainerSize() {
    return this.itemStacks.size();
  }
  
  public boolean isEmpty() {
    for (ItemStack itemStack : this.itemStacks) {
      if (!itemStack.isEmpty())
        return false; 
    } 
    return true;
  }
  
  public ItemStack getItem(int slot) {
    return this.itemStacks.get(slot);
  }
  
  public ItemStack removeItem(int slot, int count) {
    ItemStack itemStack = this.itemStacks.get(slot);
    if (slot == 2 && !itemStack.isEmpty())
      return ContainerHelper.removeItem(this.itemStacks, slot, itemStack.getCount()); 
    ItemStack result = ContainerHelper.removeItem(this.itemStacks, slot, count);
    if (!result.isEmpty() && isPaymentSlot(slot))
      updateSellItem(); 
    return result;
  }
  
  private boolean isPaymentSlot(int slot) {
    return (slot == 0 || slot == 1);
  }
  
  public ItemStack removeItemNoUpdate(int slot) {
    return ContainerHelper.takeItem(this.itemStacks, slot);
  }
  
  public void setItem(int slot, ItemStack itemStack) {
    this.itemStacks.set(slot, itemStack);
    itemStack.limitSize(getMaxStackSize(itemStack));
    if (isPaymentSlot(slot))
      updateSellItem(); 
  }
  
  public boolean stillValid(Player player) {
    return (this.merchant.getTradingPlayer() == player);
  }
  
  public void setChanged() {
    updateSellItem();
  }
  
  public void updateSellItem() {
    ItemStack buyA, buyB;
    this.activeOffer = null;
    if (this.itemStacks.get(0).isEmpty()) {
      buyA = this.itemStacks.get(1);
      buyB = ItemStack.EMPTY;
    } else {
      buyA = this.itemStacks.get(0);
      buyB = this.itemStacks.get(1);
    } 
    if (buyA.isEmpty()) {
      setItem(2, ItemStack.EMPTY);
      this.futureXp = 0;
      return;
    } 
    MerchantOffers offers = this.merchant.getOffers();
    if (!offers.isEmpty()) {
      MerchantOffer offer = offers.getRecipeFor(buyA, buyB, this.selectionHint);
      if (offer == null || offer.isOutOfStock()) {
        this.activeOffer = offer;
        offer = offers.getRecipeFor(buyB, buyA, this.selectionHint);
      } 
      if (offer != null && !offer.isOutOfStock()) {
        this.activeOffer = offer;
        setItem(2, offer.assemble());
        this.futureXp = offer.getXp();
      } else {
        setItem(2, ItemStack.EMPTY);
        this.futureXp = 0;
      } 
    } 
    this.merchant.notifyTradeUpdated(getItem(2));
  }
  
  public MerchantOffer getActiveOffer() {
    return this.activeOffer;
  }
  
  public void setSelectionHint(int selectionHint) {
    this.selectionHint = selectionHint;
    updateSellItem();
  }
  
  public void clearContent() {
    this.itemStacks.clear();
  }
  
  public int getFutureXp() {
    return this.futureXp;
  }
}
