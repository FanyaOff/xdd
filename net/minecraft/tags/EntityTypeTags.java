package net.minecraft.tags;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;

public interface EntityTypeTags {
  public static final TagKey<EntityType<?>> SKELETONS = create("skeletons");
  
  public static final TagKey<EntityType<?>> ZOMBIES = create("zombies");
  
  public static final TagKey<EntityType<?>> RAIDERS = create("raiders");
  
  public static final TagKey<EntityType<?>> UNDEAD = create("undead");
  
  public static final TagKey<EntityType<?>> BURN_IN_DAYLIGHT = create("burn_in_daylight");
  
  public static final TagKey<EntityType<?>> BEEHIVE_INHABITORS = create("beehive_inhabitors");
  
  public static final TagKey<EntityType<?>> ARROWS = create("arrows");
  
  public static final TagKey<EntityType<?>> IMPACT_PROJECTILES = create("impact_projectiles");
  
  public static final TagKey<EntityType<?>> POWDER_SNOW_WALKABLE_MOBS = create("powder_snow_walkable_mobs");
  
  public static final TagKey<EntityType<?>> AXOLOTL_ALWAYS_HOSTILES = create("axolotl_always_hostiles");
  
  public static final TagKey<EntityType<?>> AXOLOTL_HUNT_TARGETS = create("axolotl_hunt_targets");
  
  public static final TagKey<EntityType<?>> FREEZE_IMMUNE_ENTITY_TYPES = create("freeze_immune_entity_types");
  
  public static final TagKey<EntityType<?>> FREEZE_HURTS_EXTRA_TYPES = create("freeze_hurts_extra_types");
  
  public static final TagKey<EntityType<?>> CAN_BREATHE_UNDER_WATER = create("can_breathe_under_water");
  
  public static final TagKey<EntityType<?>> FROG_FOOD = create("frog_food");
  
  public static final TagKey<EntityType<?>> FALL_DAMAGE_IMMUNE = create("fall_damage_immune");
  
  public static final TagKey<EntityType<?>> DISMOUNTS_UNDERWATER = create("dismounts_underwater");
  
  public static final TagKey<EntityType<?>> NON_CONTROLLING_RIDER = create("non_controlling_rider");
  
  public static final TagKey<EntityType<?>> DEFLECTS_PROJECTILES = create("deflects_projectiles");
  
  public static final TagKey<EntityType<?>> CAN_TURN_IN_BOATS = create("can_turn_in_boats");
  
  public static final TagKey<EntityType<?>> ILLAGER = create("illager");
  
  public static final TagKey<EntityType<?>> AQUATIC = create("aquatic");
  
  public static final TagKey<EntityType<?>> ARTHROPOD = create("arthropod");
  
  public static final TagKey<EntityType<?>> IGNORES_POISON_AND_REGEN = create("ignores_poison_and_regen");
  
  public static final TagKey<EntityType<?>> INVERTED_HEALING_AND_HARM = create("inverted_healing_and_harm");
  
  public static final TagKey<EntityType<?>> WITHER_FRIENDS = create("wither_friends");
  
  public static final TagKey<EntityType<?>> ILLAGER_FRIENDS = create("illager_friends");
  
  public static final TagKey<EntityType<?>> NOT_SCARY_FOR_PUFFERFISH = create("not_scary_for_pufferfish");
  
  public static final TagKey<EntityType<?>> SENSITIVE_TO_IMPALING = create("sensitive_to_impaling");
  
  public static final TagKey<EntityType<?>> SENSITIVE_TO_BANE_OF_ARTHROPODS = create("sensitive_to_bane_of_arthropods");
  
  public static final TagKey<EntityType<?>> SENSITIVE_TO_SMITE = create("sensitive_to_smite");
  
  public static final TagKey<EntityType<?>> NO_ANGER_FROM_WIND_CHARGE = create("no_anger_from_wind_charge");
  
  public static final TagKey<EntityType<?>> IMMUNE_TO_OOZING = create("immune_to_oozing");
  
  public static final TagKey<EntityType<?>> IMMUNE_TO_INFESTED = create("immune_to_infested");
  
  public static final TagKey<EntityType<?>> REDIRECTABLE_PROJECTILE = create("redirectable_projectile");
  
  public static final TagKey<EntityType<?>> BOAT = create("boat");
  
  public static final TagKey<EntityType<?>> CAN_EQUIP_SADDLE = create("can_equip_saddle");
  
  public static final TagKey<EntityType<?>> CAN_EQUIP_HARNESS = create("can_equip_harness");
  
  public static final TagKey<EntityType<?>> CAN_WEAR_HORSE_ARMOR = create("can_wear_horse_armor");
  
  public static final TagKey<EntityType<?>> CAN_WEAR_NAUTILUS_ARMOR = create("can_wear_nautilus_armor");
  
  public static final TagKey<EntityType<?>> FOLLOWABLE_FRIENDLY_MOBS = create("followable_friendly_mobs");
  
  public static final TagKey<EntityType<?>> CANNOT_BE_PUSHED_ONTO_BOATS = create("cannot_be_pushed_onto_boats");
  
  public static final TagKey<EntityType<?>> ACCEPTS_IRON_GOLEM_GIFT = create("accepts_iron_golem_gift");
  
  public static final TagKey<EntityType<?>> CANDIDATE_FOR_IRON_GOLEM_GIFT = create("candidate_for_iron_golem_gift");
  
  public static final TagKey<EntityType<?>> NAUTILUS_HOSTILES = create("nautilus_hostiles");
  
  public static final TagKey<EntityType<?>> CAN_FLOAT_WHILE_RIDDEN = create("can_float_while_ridden");
  
  public static final TagKey<EntityType<?>> CANNOT_BE_AGE_LOCKED = create("cannot_be_age_locked");
  
  private static TagKey<EntityType<?>> create(String name) {
    return TagKey.create(Registries.ENTITY_TYPE, Identifier.withDefaultNamespace(name));
  }
}
