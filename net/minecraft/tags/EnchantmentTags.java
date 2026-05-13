package net.minecraft.tags;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.enchantment.Enchantment;

public interface EnchantmentTags {
  public static final TagKey<Enchantment> TOOLTIP_ORDER = create("tooltip_order");
  
  public static final TagKey<Enchantment> ARMOR_EXCLUSIVE = create("exclusive_set/armor");
  
  public static final TagKey<Enchantment> BOOTS_EXCLUSIVE = create("exclusive_set/boots");
  
  public static final TagKey<Enchantment> BOW_EXCLUSIVE = create("exclusive_set/bow");
  
  public static final TagKey<Enchantment> CROSSBOW_EXCLUSIVE = create("exclusive_set/crossbow");
  
  public static final TagKey<Enchantment> DAMAGE_EXCLUSIVE = create("exclusive_set/damage");
  
  public static final TagKey<Enchantment> MINING_EXCLUSIVE = create("exclusive_set/mining");
  
  public static final TagKey<Enchantment> RIPTIDE_EXCLUSIVE = create("exclusive_set/riptide");
  
  public static final TagKey<Enchantment> TRADEABLE = create("tradeable");
  
  public static final TagKey<Enchantment> DOUBLE_TRADE_PRICE = create("double_trade_price");
  
  public static final TagKey<Enchantment> IN_ENCHANTING_TABLE = create("in_enchanting_table");
  
  public static final TagKey<Enchantment> ON_MOB_SPAWN_EQUIPMENT = create("on_mob_spawn_equipment");
  
  public static final TagKey<Enchantment> ON_TRADED_EQUIPMENT = create("on_traded_equipment");
  
  public static final TagKey<Enchantment> ON_RANDOM_LOOT = create("on_random_loot");
  
  public static final TagKey<Enchantment> CURSE = create("curse");
  
  public static final TagKey<Enchantment> SMELTS_LOOT = create("smelts_loot");
  
  public static final TagKey<Enchantment> PREVENTS_BEE_SPAWNS_WHEN_MINING = create("prevents_bee_spawns_when_mining");
  
  public static final TagKey<Enchantment> PREVENTS_DECORATED_POT_SHATTERING = create("prevents_decorated_pot_shattering");
  
  public static final TagKey<Enchantment> PREVENTS_ICE_MELTING = create("prevents_ice_melting");
  
  public static final TagKey<Enchantment> PREVENTS_INFESTED_SPAWNS = create("prevents_infested_spawns");
  
  public static final TagKey<Enchantment> TREASURE = create("treasure");
  
  public static final TagKey<Enchantment> NON_TREASURE = create("non_treasure");
  
  public static final TagKey<Enchantment> TRADES_DESERT_COMMON = create("trades/desert_common");
  
  public static final TagKey<Enchantment> TRADES_JUNGLE_COMMON = create("trades/jungle_common");
  
  public static final TagKey<Enchantment> TRADES_PLAINS_COMMON = create("trades/plains_common");
  
  public static final TagKey<Enchantment> TRADES_SAVANNA_COMMON = create("trades/savanna_common");
  
  public static final TagKey<Enchantment> TRADES_SNOW_COMMON = create("trades/snow_common");
  
  public static final TagKey<Enchantment> TRADES_SWAMP_COMMON = create("trades/swamp_common");
  
  public static final TagKey<Enchantment> TRADES_TAIGA_COMMON = create("trades/taiga_common");
  
  private static TagKey<Enchantment> create(String name) {
    return TagKey.create(Registries.ENCHANTMENT, Identifier.withDefaultNamespace(name));
  }
}
