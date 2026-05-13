package net.minecraft.world.entity.monster;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public interface CrossbowAttackMob extends RangedAttackMob {
  void setChargingCrossbow(boolean paramBoolean);
  
  LivingEntity getTarget();
  
  void onCrossbowAttackPerformed();
  
  default void performCrossbowAttack(LivingEntity body, float crossbowPower) {
    InteractionHand hand = ProjectileUtil.getWeaponHoldingHand(body, Items.CROSSBOW);
    ItemStack usedItem = body.getItemInHand(hand);
    Item item = usedItem.getItem();
    if (item instanceof CrossbowItem) {
      CrossbowItem crossbow = (CrossbowItem)item;
      crossbow.performShooting(body.level(), body, hand, usedItem, crossbowPower, (float)(14 - body.level().getDifficulty().getId() * 4), getTarget());
    } 
    onCrossbowAttackPerformed();
  }
}
