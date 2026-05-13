package net.minecraft.util.datafix.schemas;

import com.mojang.datafixers.DSL;
import com.mojang.datafixers.schemas.Schema;
import com.mojang.datafixers.types.templates.TypeTemplate;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.util.datafix.fixes.References;

public class V4067 extends NamespacedSchema {
  public V4067(int versionKey, Schema parent) {
    super(versionKey, parent);
  }
  
  public Map<String, Supplier<TypeTemplate>> registerEntities(Schema schema) {
    Map<String, Supplier<TypeTemplate>> map = super.registerEntities(schema);
    map.remove("minecraft:boat");
    map.remove("minecraft:chest_boat");
    registerSimple(map, "minecraft:oak_boat");
    registerSimple(map, "minecraft:spruce_boat");
    registerSimple(map, "minecraft:birch_boat");
    registerSimple(map, "minecraft:jungle_boat");
    registerSimple(map, "minecraft:acacia_boat");
    registerSimple(map, "minecraft:cherry_boat");
    registerSimple(map, "minecraft:dark_oak_boat");
    registerSimple(map, "minecraft:mangrove_boat");
    registerSimple(map, "minecraft:bamboo_raft");
    registerChestBoat(map, "minecraft:oak_chest_boat");
    registerChestBoat(map, "minecraft:spruce_chest_boat");
    registerChestBoat(map, "minecraft:birch_chest_boat");
    registerChestBoat(map, "minecraft:jungle_chest_boat");
    registerChestBoat(map, "minecraft:acacia_chest_boat");
    registerChestBoat(map, "minecraft:cherry_chest_boat");
    registerChestBoat(map, "minecraft:dark_oak_chest_boat");
    registerChestBoat(map, "minecraft:mangrove_chest_boat");
    registerChestBoat(map, "minecraft:bamboo_chest_raft");
    return map;
  }
  
  private void registerChestBoat(Map<String, Supplier<TypeTemplate>> map, String id) {
    register(map, id, name -> DSL.optionalFields("Items", 
          DSL.list(References.ITEM_STACK.in(this))));
  }
}
