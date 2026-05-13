package net.minecraft.client.renderer.item.properties.numeric;

import com.mojang.serialization.MapCodec;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;

public class CrossbowPull implements RangeSelectItemModelProperty {
  public static final MapCodec<CrossbowPull> MAP_CODEC = MapCodec.unit(new CrossbowPull());
  
  public float get(ItemStack itemStack, ClientLevel level, ItemOwner owner, int seed) {
    LivingEntity entity = (owner == null) ? null : owner.asLivingEntity();
    if (entity == null)
      return 0.0F; 
    if (CrossbowItem.isCharged(itemStack))
      return 0.0F; 
    int chargeDuration = CrossbowItem.getChargeDuration(itemStack, entity);
    return (float)UseDuration.useDuration(itemStack, entity) / (float)chargeDuration;
  }
  
  public MapCodec<CrossbowPull> type() {
    return MAP_CODEC;
  }
}
