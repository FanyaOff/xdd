package net.minecraft.world.inventory;

import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.ClientSideMerchant;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;

public class MerchantMenu extends AbstractContainerMenu {
  protected static final int PAYMENT1_SLOT = 0;
  
  protected static final int PAYMENT2_SLOT = 1;
  
  protected static final int RESULT_SLOT = 2;
  
  private static final int INV_SLOT_START = 3;
  
  private static final int INV_SLOT_END = 30;
  
  private static final int USE_ROW_SLOT_START = 30;
  
  private static final int USE_ROW_SLOT_END = 39;
  
  private static final int SELLSLOT1_X = 136;
  
  private static final int SELLSLOT2_X = 162;
  
  private static final int BUYSLOT_X = 220;
  
  private static final int ROW_Y = 37;
  
  private final Merchant trader;
  
  private final MerchantContainer tradeContainer;
  
  private int merchantLevel;
  
  private boolean showProgressBar;
  
  private boolean canRestock;
  
  public MerchantMenu(int containerId, Inventory inventory) {
    this(containerId, inventory, new ClientSideMerchant(inventory.player));
  }
  
  public MerchantMenu(int containerId, Inventory inventory, Merchant merchant) {
    super(MenuType.MERCHANT, containerId);
    this.trader = merchant;
    this.tradeContainer = new MerchantContainer(merchant);
    addSlot(new Slot(this.tradeContainer, 0, 136, 37));
    addSlot(new Slot(this.tradeContainer, 1, 162, 37));
    addSlot(new MerchantResultSlot(inventory.player, merchant, this.tradeContainer, 2, 220, 37));
    addStandardInventorySlots(inventory, 108, 84);
  }
  
  public void setShowProgressBar(boolean show) {
    this.showProgressBar = show;
  }
  
  public void slotsChanged(Container container) {
    this.tradeContainer.updateSellItem();
    super.slotsChanged(container);
  }
  
  public void setSelectionHint(int hint) {
    this.tradeContainer.setSelectionHint(hint);
  }
  
  public boolean stillValid(Player player) {
    return this.trader.stillValid(player);
  }
  
  public int getTraderXp() {
    return this.trader.getVillagerXp();
  }
  
  public int getFutureTraderXp() {
    return this.tradeContainer.getFutureXp();
  }
  
  public void setXp(int xp) {
    this.trader.overrideXp(xp);
  }
  
  public int getTraderLevel() {
    return this.merchantLevel;
  }
  
  public void setMerchantLevel(int level) {
    this.merchantLevel = level;
  }
  
  public void setCanRestock(boolean canRestock) {
    this.canRestock = canRestock;
  }
  
  public boolean canRestock() {
    return this.canRestock;
  }
  
  public boolean canTakeItemForPickAll(ItemStack carried, Slot target) {
    return false;
  }
  
  public ItemStack quickMoveStack(Player player, int slotIndex) {
    ItemStack clicked = ItemStack.EMPTY;
    Slot slot = this.slots.get(slotIndex);
    if (slot != null && slot.hasItem()) {
      ItemStack stack = slot.getItem();
      clicked = stack.copy();
      if (slotIndex == 2) {
        if (!moveItemStackTo(stack, 3, 39, true))
          return ItemStack.EMPTY; 
        slot.onQuickCraft(stack, clicked);
        playTradeSound();
      } else if (slotIndex == 0 || slotIndex == 1) {
        if (!moveItemStackTo(stack, 3, 39, false))
          return ItemStack.EMPTY; 
      } else if (slotIndex >= 3 && slotIndex < 30) {
        if (!moveItemStackTo(stack, 30, 39, false))
          return ItemStack.EMPTY; 
      } else if (slotIndex >= 30 && slotIndex < 39 && 
        !moveItemStackTo(stack, 3, 30, false)) {
        return ItemStack.EMPTY;
      } 
      if (stack.isEmpty()) {
        slot.setByPlayer(ItemStack.EMPTY);
      } else {
        slot.setChanged();
      } 
      if (stack.getCount() == clicked.getCount())
        return ItemStack.EMPTY; 
      slot.onTake(player, stack);
    } 
    return clicked;
  }
  
  private void playTradeSound() {
    if (!this.trader.isClientSide()) {
      Entity entity = (Entity)this.trader;
      entity.level().playLocalSound(entity.getX(), entity.getY(), entity.getZ(), this.trader.getNotifyTradeSound(), SoundSource.NEUTRAL, 1.0F, 1.0F, false);
    } 
  }
  
  public void removed(Player player) {
    assert false : "Decompilation failed at line #157 -> offsets [0]";
    assert false : "Decompilation failed at line #158 -> offsets [5]";
    assert false : "Decompilation failed at line #160 -> offsets [15]";
    assert false : "Decompilation failed at line #161 -> offsets [27]";
    assert false : "Decompilation failed at line #165 -> offsets [28]";
    assert false : "Decompilation failed at line #166 -> offsets [54]";
    assert false : "Decompilation failed at line #167 -> offsets [63]";
    assert false : "Decompilation failed at line #168 -> offsets [70]";
    assert false : "Decompilation failed at line #170 -> offsets [77]";
    assert false : "Decompilation failed at line #171 -> offsets [86]";
    assert false : "Decompilation failed at line #172 -> offsets [93]";
    assert false : "Decompilation failed at line #174 -> offsets [100]";
    assert false : "Decompilation failed at line #175 -> offsets [103]";
    assert false : "Decompilation failed at line #176 -> offsets [110]";
    assert false : "Decompilation failed at line #177 -> offsets [125]";
    assert false : "Decompilation failed at line #180 -> offsets [140]";
  }
  
  public void tryMoveItems(int newTradeIndex) {
    if (newTradeIndex < 0 || getOffers().size() <= newTradeIndex)
      return; 
    ItemStack oldCostA = this.tradeContainer.getItem(0);
    if (!oldCostA.isEmpty()) {
      if (!moveItemStackTo(oldCostA, 3, 39, true))
        return; 
      this.tradeContainer.setItem(0, oldCostA);
    } 
    ItemStack oldCostB = this.tradeContainer.getItem(1);
    if (!oldCostB.isEmpty()) {
      if (!moveItemStackTo(oldCostB, 3, 39, true))
        return; 
      this.tradeContainer.setItem(1, oldCostB);
    } 
    if (this.tradeContainer.getItem(0).isEmpty() && this.tradeContainer.getItem(1).isEmpty()) {
      MerchantOffer merchantOffer = getOffers().get(newTradeIndex);
      moveFromInventoryToPaymentSlot(0, merchantOffer.getItemCostA());
      merchantOffer.getItemCostB().ifPresent(costB -> moveFromInventoryToPaymentSlot(1, costB));
    } 
  }
  
  private void moveFromInventoryToPaymentSlot(int paymentSlot, ItemCost cost) {
    for (int i = 3; i < 39; i++) {
      ItemStack inventoryItem = this.slots.get(i).getItem();
      if (!inventoryItem.isEmpty() && cost.test(inventoryItem)) {
        ItemStack currentPaymentItem = this.tradeContainer.getItem(paymentSlot);
        if (currentPaymentItem.isEmpty() || ItemStack.isSameItemSameComponents(inventoryItem, currentPaymentItem)) {
          int maxStackSize = inventoryItem.getMaxStackSize();
          int moveCount = Math.min(maxStackSize - currentPaymentItem.getCount(), inventoryItem.getCount());
          ItemStack newPaymentItem = inventoryItem.copyWithCount(currentPaymentItem.getCount() + moveCount);
          inventoryItem.shrink(moveCount);
          this.tradeContainer.setItem(paymentSlot, newPaymentItem);
          if (newPaymentItem.getCount() >= maxStackSize)
            break; 
        } 
      } 
    } 
  }
  
  public void setOffers(MerchantOffers offers) {
    this.trader.overrideOffers(offers);
  }
  
  public MerchantOffers getOffers() {
    return this.trader.getOffers();
  }
  
  public boolean showProgressBar() {
    return this.showProgressBar;
  }
}
