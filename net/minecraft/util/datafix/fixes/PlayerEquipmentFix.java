package net.minecraft.util.datafix.fixes;

import com.mojang.datafixers.DataFix;
import com.mojang.datafixers.TypeRewriteRule;
import com.mojang.datafixers.schemas.Schema;
import com.mojang.datafixers.types.Type;
import com.mojang.serialization.Dynamic;
import java.util.HashMap;
import java.util.Map;

public class PlayerEquipmentFix extends DataFix {
  public PlayerEquipmentFix(Schema outputSchema) {
    super(outputSchema, true);
  }
  
  private static final Map<Integer, String> SLOT_TRANSLATIONS = Map.of(
      Integer.valueOf(100), "feet", 
      Integer.valueOf(101), "legs", 
      Integer.valueOf(102), "chest", 
      Integer.valueOf(103), "head", 
      Integer.valueOf(-106), "offhand");
  
  protected TypeRewriteRule makeRule() {
    Type<?> oldPlayerType = getInputSchema().getTypeRaw(References.PLAYER);
    Type<?> newPlayerType = getOutputSchema().getTypeRaw(References.PLAYER);
    return writeFixAndRead("Player Equipment Fix", oldPlayerType, newPlayerType, tag -> {
          Map<Dynamic<?>, Dynamic<?>> equipment = new HashMap<>();
          tag = tag.update("Inventory", inventory -> 
              inventory.createList(inventory.asStream()
                .filter(item -> {
                    int inventorySlot = item.get("Slot").asInt(-1);
                    String equipmentSlot = SLOT_TRANSLATIONS.get(Integer.valueOf(inventorySlot));
                    if (equipmentSlot != null)
                      equipment.put(inventory.createString(equipmentSlot), item.remove("Slot")); 
                    return (equipmentSlot == null);
                  })));
          tag = tag.set("equipment", tag.createMap(equipment));
          return tag;
        });
  }
}
