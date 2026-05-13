package net.minecraft.advancements.triggers;

import com.mojang.serialization.Codec;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;

public class CriteriaTriggers {
  public static final Codec<CriterionTrigger<?>> CODEC = BuiltInRegistries.TRIGGER_TYPES.byNameCodec();
  
  public static final ImpossibleTrigger IMPOSSIBLE = CriteriaTriggers.<ImpossibleTrigger>register("impossible", new ImpossibleTrigger());
  
  public static final KilledTrigger PLAYER_KILLED_ENTITY = CriteriaTriggers.<KilledTrigger>register("player_killed_entity", new KilledTrigger());
  
  public static final KilledTrigger ENTITY_KILLED_PLAYER = CriteriaTriggers.<KilledTrigger>register("entity_killed_player", new KilledTrigger());
  
  public static final EnterBlockTrigger ENTER_BLOCK = CriteriaTriggers.<EnterBlockTrigger>register("enter_block", new EnterBlockTrigger());
  
  public static final InventoryChangeTrigger INVENTORY_CHANGED = CriteriaTriggers.<InventoryChangeTrigger>register("inventory_changed", new InventoryChangeTrigger());
  
  public static final RecipeUnlockedTrigger RECIPE_UNLOCKED = CriteriaTriggers.<RecipeUnlockedTrigger>register("recipe_unlocked", new RecipeUnlockedTrigger());
  
  public static final PlayerHurtEntityTrigger PLAYER_HURT_ENTITY = CriteriaTriggers.<PlayerHurtEntityTrigger>register("player_hurt_entity", new PlayerHurtEntityTrigger());
  
  public static final EntityHurtPlayerTrigger ENTITY_HURT_PLAYER = CriteriaTriggers.<EntityHurtPlayerTrigger>register("entity_hurt_player", new EntityHurtPlayerTrigger());
  
  public static final EnchantedItemTrigger ENCHANTED_ITEM = CriteriaTriggers.<EnchantedItemTrigger>register("enchanted_item", new EnchantedItemTrigger());
  
  public static final FilledBucketTrigger FILLED_BUCKET = CriteriaTriggers.<FilledBucketTrigger>register("filled_bucket", new FilledBucketTrigger());
  
  public static final BrewedPotionTrigger BREWED_POTION = CriteriaTriggers.<BrewedPotionTrigger>register("brewed_potion", new BrewedPotionTrigger());
  
  public static final ConstructBeaconTrigger CONSTRUCT_BEACON = CriteriaTriggers.<ConstructBeaconTrigger>register("construct_beacon", new ConstructBeaconTrigger());
  
  public static final UsedEnderEyeTrigger USED_ENDER_EYE = CriteriaTriggers.<UsedEnderEyeTrigger>register("used_ender_eye", new UsedEnderEyeTrigger());
  
  public static final SummonedEntityTrigger SUMMONED_ENTITY = CriteriaTriggers.<SummonedEntityTrigger>register("summoned_entity", new SummonedEntityTrigger());
  
  public static final BredAnimalsTrigger BRED_ANIMALS = CriteriaTriggers.<BredAnimalsTrigger>register("bred_animals", new BredAnimalsTrigger());
  
  public static final PlayerTrigger LOCATION = CriteriaTriggers.<PlayerTrigger>register("location", new PlayerTrigger());
  
  public static final PlayerTrigger SLEPT_IN_BED = CriteriaTriggers.<PlayerTrigger>register("slept_in_bed", new PlayerTrigger());
  
  public static final CuredZombieVillagerTrigger CURED_ZOMBIE_VILLAGER = CriteriaTriggers.<CuredZombieVillagerTrigger>register("cured_zombie_villager", new CuredZombieVillagerTrigger());
  
  public static final TradeTrigger TRADE = CriteriaTriggers.<TradeTrigger>register("villager_trade", new TradeTrigger());
  
  public static final ItemDurabilityTrigger ITEM_DURABILITY_CHANGED = CriteriaTriggers.<ItemDurabilityTrigger>register("item_durability_changed", new ItemDurabilityTrigger());
  
  public static final LevitationTrigger LEVITATION = CriteriaTriggers.<LevitationTrigger>register("levitation", new LevitationTrigger());
  
  public static final ChangeDimensionTrigger CHANGED_DIMENSION = CriteriaTriggers.<ChangeDimensionTrigger>register("changed_dimension", new ChangeDimensionTrigger());
  
  public static final PlayerTrigger TICK = CriteriaTriggers.<PlayerTrigger>register("tick", new PlayerTrigger());
  
  public static final TameAnimalTrigger TAME_ANIMAL = CriteriaTriggers.<TameAnimalTrigger>register("tame_animal", new TameAnimalTrigger());
  
  public static final ItemUsedOnLocationTrigger PLACED_BLOCK = CriteriaTriggers.<ItemUsedOnLocationTrigger>register("placed_block", new ItemUsedOnLocationTrigger());
  
  public static final ConsumeItemTrigger CONSUME_ITEM = CriteriaTriggers.<ConsumeItemTrigger>register("consume_item", new ConsumeItemTrigger());
  
  public static final EffectsChangedTrigger EFFECTS_CHANGED = CriteriaTriggers.<EffectsChangedTrigger>register("effects_changed", new EffectsChangedTrigger());
  
  public static final UsedTotemTrigger USED_TOTEM = CriteriaTriggers.<UsedTotemTrigger>register("used_totem", new UsedTotemTrigger());
  
  public static final DistanceTrigger NETHER_TRAVEL = CriteriaTriggers.<DistanceTrigger>register("nether_travel", new DistanceTrigger());
  
  public static final FishingRodHookedTrigger FISHING_ROD_HOOKED = CriteriaTriggers.<FishingRodHookedTrigger>register("fishing_rod_hooked", new FishingRodHookedTrigger());
  
  public static final ChanneledLightningTrigger CHANNELED_LIGHTNING = CriteriaTriggers.<ChanneledLightningTrigger>register("channeled_lightning", new ChanneledLightningTrigger());
  
  public static final ShotCrossbowTrigger SHOT_CROSSBOW = CriteriaTriggers.<ShotCrossbowTrigger>register("shot_crossbow", new ShotCrossbowTrigger());
  
  public static final SpearMobsTrigger SPEAR_MOBS_TRIGGER = CriteriaTriggers.<SpearMobsTrigger>register("spear_mobs", new SpearMobsTrigger());
  
  public static final KilledByArrowTrigger KILLED_BY_ARROW = CriteriaTriggers.<KilledByArrowTrigger>register("killed_by_arrow", new KilledByArrowTrigger());
  
  public static final PlayerTrigger RAID_WIN = CriteriaTriggers.<PlayerTrigger>register("hero_of_the_village", new PlayerTrigger());
  
  public static final PlayerTrigger RAID_OMEN = CriteriaTriggers.<PlayerTrigger>register("voluntary_exile", new PlayerTrigger());
  
  public static final SlideDownBlockTrigger HONEY_BLOCK_SLIDE = CriteriaTriggers.<SlideDownBlockTrigger>register("slide_down_block", new SlideDownBlockTrigger());
  
  public static final BeeNestDestroyedTrigger BEE_NEST_DESTROYED = CriteriaTriggers.<BeeNestDestroyedTrigger>register("bee_nest_destroyed", new BeeNestDestroyedTrigger());
  
  public static final TargetBlockTrigger TARGET_BLOCK_HIT = CriteriaTriggers.<TargetBlockTrigger>register("target_hit", new TargetBlockTrigger());
  
  public static final ItemUsedOnLocationTrigger ITEM_USED_ON_BLOCK = CriteriaTriggers.<ItemUsedOnLocationTrigger>register("item_used_on_block", new ItemUsedOnLocationTrigger());
  
  public static final DefaultBlockInteractionTrigger DEFAULT_BLOCK_USE = CriteriaTriggers.<DefaultBlockInteractionTrigger>register("default_block_use", new DefaultBlockInteractionTrigger());
  
  public static final AnyBlockInteractionTrigger ANY_BLOCK_USE = CriteriaTriggers.<AnyBlockInteractionTrigger>register("any_block_use", new AnyBlockInteractionTrigger());
  
  public static final LootTableTrigger GENERATE_LOOT = CriteriaTriggers.<LootTableTrigger>register("player_generates_container_loot", new LootTableTrigger());
  
  public static final PickedUpItemTrigger THROWN_ITEM_PICKED_UP_BY_ENTITY = CriteriaTriggers.<PickedUpItemTrigger>register("thrown_item_picked_up_by_entity", new PickedUpItemTrigger());
  
  public static final PickedUpItemTrigger THROWN_ITEM_PICKED_UP_BY_PLAYER = CriteriaTriggers.<PickedUpItemTrigger>register("thrown_item_picked_up_by_player", new PickedUpItemTrigger());
  
  public static final PlayerInteractTrigger PLAYER_INTERACTED_WITH_ENTITY = CriteriaTriggers.<PlayerInteractTrigger>register("player_interacted_with_entity", new PlayerInteractTrigger());
  
  public static final PlayerInteractTrigger PLAYER_SHEARED_EQUIPMENT = CriteriaTriggers.<PlayerInteractTrigger>register("player_sheared_equipment", new PlayerInteractTrigger());
  
  public static final StartRidingTrigger START_RIDING_TRIGGER = CriteriaTriggers.<StartRidingTrigger>register("started_riding", new StartRidingTrigger());
  
  public static final LightningStrikeTrigger LIGHTNING_STRIKE = CriteriaTriggers.<LightningStrikeTrigger>register("lightning_strike", new LightningStrikeTrigger());
  
  public static final UsingItemTrigger USING_ITEM = CriteriaTriggers.<UsingItemTrigger>register("using_item", new UsingItemTrigger());
  
  public static final DistanceTrigger FALL_FROM_HEIGHT = CriteriaTriggers.<DistanceTrigger>register("fall_from_height", new DistanceTrigger());
  
  public static final DistanceTrigger RIDE_ENTITY_IN_LAVA_TRIGGER = CriteriaTriggers.<DistanceTrigger>register("ride_entity_in_lava", new DistanceTrigger());
  
  public static final KilledTrigger KILL_MOB_NEAR_SCULK_CATALYST = CriteriaTriggers.<KilledTrigger>register("kill_mob_near_sculk_catalyst", new KilledTrigger());
  
  public static final ItemUsedOnLocationTrigger ALLAY_DROP_ITEM_ON_BLOCK = CriteriaTriggers.<ItemUsedOnLocationTrigger>register("allay_drop_item_on_block", new ItemUsedOnLocationTrigger());
  
  public static final PlayerTrigger AVOID_VIBRATION = CriteriaTriggers.<PlayerTrigger>register("avoid_vibration", new PlayerTrigger());
  
  public static final RecipeCraftedTrigger RECIPE_CRAFTED = CriteriaTriggers.<RecipeCraftedTrigger>register("recipe_crafted", new RecipeCraftedTrigger());
  
  public static final RecipeCraftedTrigger CRAFTER_RECIPE_CRAFTED = CriteriaTriggers.<RecipeCraftedTrigger>register("crafter_recipe_crafted", new RecipeCraftedTrigger());
  
  public static final FallAfterExplosionTrigger FALL_AFTER_EXPLOSION = CriteriaTriggers.<FallAfterExplosionTrigger>register("fall_after_explosion", new FallAfterExplosionTrigger());
  
  private static <T extends CriterionTrigger<?>> T register(String name, T criterion) {
    return Registry.<T>register(BuiltInRegistries.TRIGGER_TYPES, name, criterion);
  }
  
  public static CriterionTrigger<?> bootstrap(Registry<CriterionTrigger<?>> registry) {
    return IMPOSSIBLE;
  }
}
