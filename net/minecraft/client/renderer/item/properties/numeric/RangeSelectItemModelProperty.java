package net.minecraft.client.renderer.item.properties.numeric;

import com.mojang.serialization.MapCodec;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemStack;

public interface RangeSelectItemModelProperty {
  float get(ItemStack paramItemStack, ClientLevel paramClientLevel, ItemOwner paramItemOwner, int paramInt);
  
  MapCodec<? extends RangeSelectItemModelProperty> type();
}
