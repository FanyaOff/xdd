package net.minecraft.world.level.levelgen.structure;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;

public interface BuiltinStructures {
  public static final ResourceKey<Structure> PILLAGER_OUTPOST = createKey("pillager_outpost");
  
  public static final ResourceKey<Structure> MINESHAFT = createKey("mineshaft");
  
  public static final ResourceKey<Structure> MINESHAFT_MESA = createKey("mineshaft_mesa");
  
  public static final ResourceKey<Structure> WOODLAND_MANSION = createKey("mansion");
  
  public static final ResourceKey<Structure> JUNGLE_TEMPLE = createKey("jungle_pyramid");
  
  public static final ResourceKey<Structure> DESERT_PYRAMID = createKey("desert_pyramid");
  
  public static final ResourceKey<Structure> IGLOO = createKey("igloo");
  
  public static final ResourceKey<Structure> SHIPWRECK = createKey("shipwreck");
  
  public static final ResourceKey<Structure> SHIPWRECK_BEACHED = createKey("shipwreck_beached");
  
  public static final ResourceKey<Structure> SWAMP_HUT = createKey("swamp_hut");
  
  public static final ResourceKey<Structure> STRONGHOLD = createKey("stronghold");
  
  public static final ResourceKey<Structure> OCEAN_MONUMENT = createKey("monument");
  
  public static final ResourceKey<Structure> OCEAN_RUIN_COLD = createKey("ocean_ruin_cold");
  
  public static final ResourceKey<Structure> OCEAN_RUIN_WARM = createKey("ocean_ruin_warm");
  
  public static final ResourceKey<Structure> FORTRESS = createKey("fortress");
  
  public static final ResourceKey<Structure> NETHER_FOSSIL = createKey("nether_fossil");
  
  public static final ResourceKey<Structure> END_CITY = createKey("end_city");
  
  public static final ResourceKey<Structure> BURIED_TREASURE = createKey("buried_treasure");
  
  public static final ResourceKey<Structure> BASTION_REMNANT = createKey("bastion_remnant");
  
  public static final ResourceKey<Structure> VILLAGE_PLAINS = createKey("village_plains");
  
  public static final ResourceKey<Structure> VILLAGE_DESERT = createKey("village_desert");
  
  public static final ResourceKey<Structure> VILLAGE_SAVANNA = createKey("village_savanna");
  
  public static final ResourceKey<Structure> VILLAGE_SNOWY = createKey("village_snowy");
  
  public static final ResourceKey<Structure> VILLAGE_TAIGA = createKey("village_taiga");
  
  public static final ResourceKey<Structure> RUINED_PORTAL_STANDARD = createKey("ruined_portal");
  
  public static final ResourceKey<Structure> RUINED_PORTAL_DESERT = createKey("ruined_portal_desert");
  
  public static final ResourceKey<Structure> RUINED_PORTAL_JUNGLE = createKey("ruined_portal_jungle");
  
  public static final ResourceKey<Structure> RUINED_PORTAL_SWAMP = createKey("ruined_portal_swamp");
  
  public static final ResourceKey<Structure> RUINED_PORTAL_MOUNTAIN = createKey("ruined_portal_mountain");
  
  public static final ResourceKey<Structure> RUINED_PORTAL_OCEAN = createKey("ruined_portal_ocean");
  
  public static final ResourceKey<Structure> RUINED_PORTAL_NETHER = createKey("ruined_portal_nether");
  
  public static final ResourceKey<Structure> ANCIENT_CITY = createKey("ancient_city");
  
  public static final ResourceKey<Structure> TRAIL_RUINS = createKey("trail_ruins");
  
  public static final ResourceKey<Structure> TRIAL_CHAMBERS = createKey("trial_chambers");
  
  private static ResourceKey<Structure> createKey(String name) {
    return ResourceKey.create(Registries.STRUCTURE, Identifier.withDefaultNamespace(name));
  }
}
