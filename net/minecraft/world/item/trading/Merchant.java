package net.minecraft.world.item.trading;

import java.util.OptionalInt;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;

public interface Merchant {
  void setTradingPlayer(Player paramPlayer);
  
  Player getTradingPlayer();
  
  MerchantOffers getOffers();
  
  void overrideOffers(MerchantOffers paramMerchantOffers);
  
  void notifyTrade(MerchantOffer paramMerchantOffer);
  
  void notifyTradeUpdated(ItemStack paramItemStack);
  
  int getVillagerXp();
  
  void overrideXp(int paramInt);
  
  boolean showProgressBar();
  
  SoundEvent getNotifyTradeSound();
  
  default boolean canRestock() {
    return false;
  }
  
  default void openTradingScreen(Player player, Component title, int level) {
    OptionalInt containerId = player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new MerchantMenu(id, inventory, this), title));
    if (containerId.isPresent()) {
      MerchantOffers offers = getOffers();
      if (!offers.isEmpty())
        player.sendMerchantOffers(containerId.getAsInt(), offers, level, getVillagerXp(), showProgressBar(), canRestock()); 
    } 
  }
  
  boolean isClientSide();
  
  boolean stillValid(Player paramPlayer);
}
