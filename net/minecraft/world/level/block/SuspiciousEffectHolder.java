package net.minecraft.world.level.block;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.SuspiciousStewEffects;
import net.minecraft.world.level.ItemLike;

public interface SuspiciousEffectHolder {
  SuspiciousStewEffects getSuspiciousEffects();
  
  static List<SuspiciousEffectHolder> getAllEffectHolders() {
    return (List<SuspiciousEffectHolder>)BuiltInRegistries.ITEM.stream().map(SuspiciousEffectHolder::tryGet).filter(Objects::nonNull).collect(Collectors.toList());
  }
  
  static SuspiciousEffectHolder tryGet(ItemLike item) {
    Item item2 = item.asItem();
    if (item2 instanceof BlockItem) {
      BlockItem blockItem = (BlockItem)item2;
      Block block = blockItem.getBlock();
      if (block instanceof SuspiciousEffectHolder) {
        SuspiciousEffectHolder effectHolder = (SuspiciousEffectHolder)block;
        return effectHolder;
      } 
    } 
    Item item1 = item.asItem();
    if (item1 instanceof SuspiciousEffectHolder) {
      SuspiciousEffectHolder effectHolder = (SuspiciousEffectHolder)item1;
      return effectHolder;
    } 
    return null;
  }
}
