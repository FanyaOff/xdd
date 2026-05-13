package net.minecraft.world.item;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;

public interface SignApplicator {
  boolean tryApplyToSign(Level paramLevel, SignBlockEntity paramSignBlockEntity, boolean paramBoolean, ItemStack paramItemStack, Player paramPlayer);
  
  default boolean canApplyToSign(SignText text, ItemStack item, Player player) {
    return text.hasMessage(player);
  }
}
