package net.minecraft.world.inventory;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;

public class FurnaceResultSlot extends Slot {
  private final Player player;
  
  private int removeCount;
  
  public FurnaceResultSlot(Player player, Container container, int slot, int x, int y) {
    super(container, slot, x, y);
    this.player = player;
  }
  
  public boolean mayPlace(ItemStack itemStack) {
    return false;
  }
  
  public ItemStack remove(int amount) {
    if (hasItem())
      this.removeCount += Math.min(amount, getItem().getCount()); 
    return super.remove(amount);
  }
  
  public void onTake(Player player, ItemStack carried) {
    checkTakeAchievements(carried);
    super.onTake(player, carried);
  }
  
  protected void onQuickCraft(ItemStack picked, int count) {
    this.removeCount += count;
    checkTakeAchievements(picked);
  }
  
  protected void checkTakeAchievements(ItemStack carried) {
    carried.onCraftedBy(this.player, this.removeCount);
    Player player = this.player;
    if (player instanceof ServerPlayer) {
      ServerPlayer serverPlayer = (ServerPlayer)player;
      Container container = this.container;
      if (container instanceof AbstractFurnaceBlockEntity) {
        AbstractFurnaceBlockEntity abstractFurnaceBlockEntity = (AbstractFurnaceBlockEntity)container;
        abstractFurnaceBlockEntity.awardUsedRecipesAndPopExperience(serverPlayer);
      } 
    } 
    this.removeCount = 0;
  }
}
