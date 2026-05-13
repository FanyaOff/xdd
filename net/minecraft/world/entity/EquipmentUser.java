package net.minecraft.world.entity;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;

public interface EquipmentUser {
  void setItemSlot(EquipmentSlot paramEquipmentSlot, ItemStack paramItemStack);
  
  ItemStack getItemBySlot(EquipmentSlot paramEquipmentSlot);
  
  void setDropChance(EquipmentSlot paramEquipmentSlot, float paramFloat);
  
  default void equip(EquipmentTable equipment, LootParams lootParams) {
    equip(equipment.lootTable(), lootParams, equipment.slotDropChances());
  }
  
  default void equip(ResourceKey<LootTable> lootTable, LootParams lootParams, Map<EquipmentSlot, Float> dropChances) {
    equip(lootTable, lootParams, 0L, dropChances);
  }
  
  default void equip(ResourceKey<LootTable> lootTable, LootParams lootParams, long optionalLootTableSeed, Map<EquipmentSlot, Float> dropChances) {
    LootTable table = lootParams.getLevel().getServer().reloadableRegistries().getLootTable(lootTable);
    if (table == LootTable.EMPTY)
      return; 
    ObjectArrayList<ItemStack> objectArrayList = table.getRandomItems(lootParams, optionalLootTableSeed);
    List<EquipmentSlot> insertedIntoSlots = new ArrayList<>();
    for (ItemStack toEquip : objectArrayList) {
      EquipmentSlot slot = resolveSlot(toEquip, insertedIntoSlots);
      if (slot != null) {
        ItemStack equipped = slot.limit(toEquip);
        setItemSlot(slot, equipped);
        Float dropChance = dropChances.get(slot);
        if (dropChance != null)
          setDropChance(slot, dropChance.floatValue()); 
        insertedIntoSlots.add(slot);
      } 
    } 
  }
  
  default EquipmentSlot resolveSlot(ItemStack toEquip, List<EquipmentSlot> alreadyInsertedIntoSlots) {
    if (toEquip.isEmpty())
      return null; 
    Equippable equippable = toEquip.<Equippable>get(DataComponents.EQUIPPABLE);
    if (equippable != null) {
      EquipmentSlot slot = equippable.slot();
      if (!alreadyInsertedIntoSlots.contains(slot))
        return slot; 
    } else if (!alreadyInsertedIntoSlots.contains(EquipmentSlot.MAINHAND)) {
      return EquipmentSlot.MAINHAND;
    } 
    return null;
  }
}
