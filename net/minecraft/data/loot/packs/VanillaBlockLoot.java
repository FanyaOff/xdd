package net.minecraft.data.loot.packs;

import com.google.common.collect.ImmutableList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.advancements.predicates.ItemPredicate;
import net.minecraft.advancements.predicates.StatePropertiesPredicate;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.BeetrootBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CarrotBlock;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.ColorCollection;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.DecoratedPotBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.MangrovePropaguleBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.PitcherCropBlock;
import net.minecraft.world.level.block.PotatoBlock;
import net.minecraft.world.level.block.SeaPickleBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.storage.loot.IntRange;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.AlternativesEntry;
import net.minecraft.world.level.storage.loot.entries.DynamicLoot;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import net.minecraft.world.level.storage.loot.functions.ApplyBonusCount;
import net.minecraft.world.level.storage.loot.functions.CopyComponentsFunction;
import net.minecraft.world.level.storage.loot.functions.FunctionUserBuilder;
import net.minecraft.world.level.storage.loot.functions.LimitCount;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.BonusLevelTableCondition;
import net.minecraft.world.level.storage.loot.predicates.ConditionUserBuilder;
import net.minecraft.world.level.storage.loot.predicates.LootItemBlockStatePropertyCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemEntityPropertyCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.predicates.MatchTool;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;

public class VanillaBlockLoot extends BlockLootSubProvider {
  private static final float[] JUNGLE_LEAVES_SAPLING_CHANGES = new float[] { 0.025F, 0.027777778F, 0.03125F, 0.041666668F, 0.1F };
  
  private static final Set<Item> EXPLOSION_RESISTANT = (Set<Item>)ImmutableList.builder().add(new Block[] { 
        Blocks.DRAGON_EGG, Blocks.BEACON, Blocks.CONDUIT, Blocks.SKELETON_SKULL, Blocks.WITHER_SKELETON_SKULL, Blocks.PLAYER_HEAD, Blocks.ZOMBIE_HEAD, Blocks.CREEPER_HEAD, Blocks.DRAGON_HEAD, Blocks.PIGLIN_HEAD, 
        Blocks.SHULKER_BOX }).addAll(Blocks.DYED_SHULKER_BOX.asList()).build().stream().map(ItemLike::asItem).collect(Collectors.toSet());
  
  public VanillaBlockLoot(HolderLookup.Provider registries) {
    super(EXPLOSION_RESISTANT, FeatureFlags.REGISTRY.allFlags(), registries);
  }
  
  protected void generate() {
    HolderLookup.RegistryLookup<Enchantment> enchantments = this.registries.lookupOrThrow(Registries.ENCHANTMENT);
    HolderLookup.RegistryLookup<Item> items = this.registries.lookupOrThrow(Registries.ITEM);
    dropSelf(Blocks.GRANITE);
    dropSelf(Blocks.POLISHED_GRANITE);
    dropSelf(Blocks.DIORITE);
    dropSelf(Blocks.POLISHED_DIORITE);
    dropSelf(Blocks.ANDESITE);
    dropSelf(Blocks.POLISHED_ANDESITE);
    dropSelf(Blocks.DIRT);
    dropSelf(Blocks.COARSE_DIRT);
    dropSelf(Blocks.COBBLESTONE);
    dropSelf(Blocks.OAK_PLANKS);
    dropSelf(Blocks.SPRUCE_PLANKS);
    dropSelf(Blocks.BIRCH_PLANKS);
    dropSelf(Blocks.JUNGLE_PLANKS);
    dropSelf(Blocks.ACACIA_PLANKS);
    dropSelf(Blocks.DARK_OAK_PLANKS);
    dropSelf(Blocks.PALE_OAK_PLANKS);
    dropSelf(Blocks.MANGROVE_PLANKS);
    dropSelf(Blocks.CHERRY_PLANKS);
    dropSelf(Blocks.BAMBOO_PLANKS);
    dropSelf(Blocks.BAMBOO_MOSAIC);
    add(Blocks.DECORATED_POT, this::createDecoratedPotTable);
    dropSelf(Blocks.OAK_SAPLING);
    dropSelf(Blocks.SPRUCE_SAPLING);
    dropSelf(Blocks.BIRCH_SAPLING);
    dropSelf(Blocks.JUNGLE_SAPLING);
    dropSelf(Blocks.ACACIA_SAPLING);
    dropSelf(Blocks.DARK_OAK_SAPLING);
    dropSelf(Blocks.PALE_OAK_SAPLING);
    dropSelf(Blocks.CHERRY_SAPLING);
    dropSelf(Blocks.SAND);
    add(Blocks.SUSPICIOUS_SAND, noDrop());
    add(Blocks.SUSPICIOUS_GRAVEL, noDrop());
    dropSelf(Blocks.RED_SAND);
    dropSelf(Blocks.OAK_LOG);
    dropSelf(Blocks.SPRUCE_LOG);
    dropSelf(Blocks.BIRCH_LOG);
    dropSelf(Blocks.JUNGLE_LOG);
    dropSelf(Blocks.ACACIA_LOG);
    dropSelf(Blocks.DARK_OAK_LOG);
    dropSelf(Blocks.PALE_OAK_LOG);
    dropSelf(Blocks.CHERRY_LOG);
    dropSelf(Blocks.BAMBOO_BLOCK);
    dropSelf(Blocks.STRIPPED_OAK_LOG);
    dropSelf(Blocks.STRIPPED_SPRUCE_LOG);
    dropSelf(Blocks.STRIPPED_BIRCH_LOG);
    dropSelf(Blocks.STRIPPED_JUNGLE_LOG);
    dropSelf(Blocks.STRIPPED_ACACIA_LOG);
    dropSelf(Blocks.STRIPPED_DARK_OAK_LOG);
    dropSelf(Blocks.STRIPPED_PALE_OAK_LOG);
    dropSelf(Blocks.STRIPPED_MANGROVE_LOG);
    dropSelf(Blocks.STRIPPED_CHERRY_LOG);
    dropSelf(Blocks.STRIPPED_BAMBOO_BLOCK);
    dropSelf(Blocks.STRIPPED_WARPED_STEM);
    dropSelf(Blocks.STRIPPED_CRIMSON_STEM);
    dropSelf(Blocks.OAK_WOOD);
    dropSelf(Blocks.SPRUCE_WOOD);
    dropSelf(Blocks.BIRCH_WOOD);
    dropSelf(Blocks.JUNGLE_WOOD);
    dropSelf(Blocks.ACACIA_WOOD);
    dropSelf(Blocks.DARK_OAK_WOOD);
    dropSelf(Blocks.PALE_OAK_WOOD);
    dropSelf(Blocks.MANGROVE_WOOD);
    dropSelf(Blocks.CHERRY_WOOD);
    dropSelf(Blocks.STRIPPED_OAK_WOOD);
    dropSelf(Blocks.STRIPPED_SPRUCE_WOOD);
    dropSelf(Blocks.STRIPPED_BIRCH_WOOD);
    dropSelf(Blocks.STRIPPED_JUNGLE_WOOD);
    dropSelf(Blocks.STRIPPED_ACACIA_WOOD);
    dropSelf(Blocks.STRIPPED_DARK_OAK_WOOD);
    dropSelf(Blocks.STRIPPED_PALE_OAK_WOOD);
    dropSelf(Blocks.STRIPPED_MANGROVE_WOOD);
    dropSelf(Blocks.STRIPPED_CHERRY_WOOD);
    dropSelf(Blocks.STRIPPED_CRIMSON_HYPHAE);
    dropSelf(Blocks.STRIPPED_WARPED_HYPHAE);
    dropSelf(Blocks.SPONGE);
    dropSelf(Blocks.WET_SPONGE);
    dropSelf(Blocks.LAPIS_BLOCK);
    dropSelf(Blocks.RESIN_BLOCK);
    dropSelf(Blocks.SANDSTONE);
    dropSelf(Blocks.CHISELED_SANDSTONE);
    dropSelf(Blocks.CUT_SANDSTONE);
    dropSelf(Blocks.NOTE_BLOCK);
    dropSelf(Blocks.POWERED_RAIL);
    dropSelf(Blocks.DETECTOR_RAIL);
    dropSelf(Blocks.STICKY_PISTON);
    dropSelf(Blocks.PISTON);
    VanillaBlockLoot vanillaBlockLoot1 = this;
    Blocks.WOOL.forEach(x$0 -> rec$.dropSelf(x$0));
    dropSelf(Blocks.DANDELION);
    dropSelf(Blocks.GOLDEN_DANDELION);
    dropSelf(Blocks.OPEN_EYEBLOSSOM);
    dropSelf(Blocks.CLOSED_EYEBLOSSOM);
    dropSelf(Blocks.POPPY);
    dropSelf(Blocks.TORCHFLOWER);
    dropSelf(Blocks.BLUE_ORCHID);
    dropSelf(Blocks.ALLIUM);
    dropSelf(Blocks.AZURE_BLUET);
    dropSelf(Blocks.RED_TULIP);
    dropSelf(Blocks.ORANGE_TULIP);
    dropSelf(Blocks.WHITE_TULIP);
    dropSelf(Blocks.PINK_TULIP);
    dropSelf(Blocks.OXEYE_DAISY);
    dropSelf(Blocks.CORNFLOWER);
    dropSelf(Blocks.WITHER_ROSE);
    dropSelf(Blocks.LILY_OF_THE_VALLEY);
    dropSelf(Blocks.BROWN_MUSHROOM);
    dropSelf(Blocks.RED_MUSHROOM);
    dropSelf(Blocks.GOLD_BLOCK);
    dropSelf(Blocks.IRON_BLOCK);
    dropSelf(Blocks.BRICKS);
    dropSelf(Blocks.MOSSY_COBBLESTONE);
    dropSelf(Blocks.OBSIDIAN);
    dropSelf(Blocks.CRYING_OBSIDIAN);
    dropSelf(Blocks.TORCH);
    dropSelf(Blocks.OAK_STAIRS);
    dropSelf(Blocks.MANGROVE_STAIRS);
    dropSelf(Blocks.BAMBOO_STAIRS);
    dropSelf(Blocks.BAMBOO_MOSAIC_STAIRS);
    dropSelf(Blocks.REDSTONE_WIRE);
    dropSelf(Blocks.DIAMOND_BLOCK);
    dropSelf(Blocks.CRAFTING_TABLE);
    dropSelf(Blocks.OAK_SIGN);
    dropSelf(Blocks.SPRUCE_SIGN);
    dropSelf(Blocks.BIRCH_SIGN);
    dropSelf(Blocks.ACACIA_SIGN);
    dropSelf(Blocks.JUNGLE_SIGN);
    dropSelf(Blocks.DARK_OAK_SIGN);
    dropSelf(Blocks.PALE_OAK_SIGN);
    dropSelf(Blocks.MANGROVE_SIGN);
    dropSelf(Blocks.CHERRY_SIGN);
    dropSelf(Blocks.BAMBOO_SIGN);
    dropSelf(Blocks.OAK_HANGING_SIGN);
    dropSelf(Blocks.SPRUCE_HANGING_SIGN);
    dropSelf(Blocks.BIRCH_HANGING_SIGN);
    dropSelf(Blocks.ACACIA_HANGING_SIGN);
    dropSelf(Blocks.CHERRY_HANGING_SIGN);
    dropSelf(Blocks.JUNGLE_HANGING_SIGN);
    dropSelf(Blocks.DARK_OAK_HANGING_SIGN);
    dropSelf(Blocks.PALE_OAK_HANGING_SIGN);
    dropSelf(Blocks.MANGROVE_HANGING_SIGN);
    dropSelf(Blocks.CRIMSON_HANGING_SIGN);
    dropSelf(Blocks.WARPED_HANGING_SIGN);
    dropSelf(Blocks.BAMBOO_HANGING_SIGN);
    dropSelf(Blocks.LADDER);
    dropSelf(Blocks.RAIL);
    dropSelf(Blocks.COBBLESTONE_STAIRS);
    dropSelf(Blocks.LEVER);
    dropSelf(Blocks.STONE_PRESSURE_PLATE);
    dropSelf(Blocks.OAK_PRESSURE_PLATE);
    dropSelf(Blocks.SPRUCE_PRESSURE_PLATE);
    dropSelf(Blocks.BIRCH_PRESSURE_PLATE);
    dropSelf(Blocks.JUNGLE_PRESSURE_PLATE);
    dropSelf(Blocks.ACACIA_PRESSURE_PLATE);
    dropSelf(Blocks.DARK_OAK_PRESSURE_PLATE);
    dropSelf(Blocks.PALE_OAK_PRESSURE_PLATE);
    dropSelf(Blocks.MANGROVE_PRESSURE_PLATE);
    dropSelf(Blocks.CHERRY_PRESSURE_PLATE);
    dropSelf(Blocks.BAMBOO_PRESSURE_PLATE);
    dropSelf(Blocks.REDSTONE_TORCH);
    dropSelf(Blocks.STONE_BUTTON);
    dropSelf(Blocks.CACTUS);
    dropSelf(Blocks.SUGAR_CANE);
    dropSelf(Blocks.JUKEBOX);
    dropSelf(Blocks.OAK_FENCE);
    dropSelf(Blocks.MANGROVE_FENCE);
    dropSelf(Blocks.BAMBOO_FENCE);
    dropSelf(Blocks.PUMPKIN);
    dropSelf(Blocks.NETHERRACK);
    dropSelf(Blocks.SOUL_SAND);
    dropSelf(Blocks.SOUL_SOIL);
    dropSelf(Blocks.BASALT);
    dropSelf(Blocks.POLISHED_BASALT);
    dropSelf(Blocks.SMOOTH_BASALT);
    dropSelf(Blocks.SOUL_TORCH);
    dropSelf(Blocks.COPPER_TORCH);
    dropSelf(Blocks.CARVED_PUMPKIN);
    dropSelf(Blocks.JACK_O_LANTERN);
    dropSelf(Blocks.REPEATER);
    dropSelf(Blocks.OAK_TRAPDOOR);
    dropSelf(Blocks.SPRUCE_TRAPDOOR);
    dropSelf(Blocks.BIRCH_TRAPDOOR);
    dropSelf(Blocks.JUNGLE_TRAPDOOR);
    dropSelf(Blocks.ACACIA_TRAPDOOR);
    dropSelf(Blocks.DARK_OAK_TRAPDOOR);
    dropSelf(Blocks.PALE_OAK_TRAPDOOR);
    dropSelf(Blocks.MANGROVE_TRAPDOOR);
    dropSelf(Blocks.CHERRY_TRAPDOOR);
    dropSelf(Blocks.BAMBOO_TRAPDOOR);
    vanillaBlockLoot1 = this;
    Blocks.COPPER_TRAPDOOR.forEach(x$0 -> rec$.dropSelf(x$0));
    dropSelf(Blocks.STONE_BRICKS);
    dropSelf(Blocks.MOSSY_STONE_BRICKS);
    dropSelf(Blocks.CRACKED_STONE_BRICKS);
    dropSelf(Blocks.CHISELED_STONE_BRICKS);
    dropSelf(Blocks.IRON_BARS);
    vanillaBlockLoot1 = this;
    Blocks.COPPER_BARS.forEach(x$0 -> rec$.dropSelf(x$0));
    dropSelf(Blocks.OAK_FENCE_GATE);
    dropSelf(Blocks.MANGROVE_FENCE_GATE);
    dropSelf(Blocks.BAMBOO_FENCE_GATE);
    dropSelf(Blocks.BRICK_STAIRS);
    dropSelf(Blocks.STONE_BRICK_STAIRS);
    dropSelf(Blocks.LILY_PAD);
    dropSelf(Blocks.RESIN_BRICKS);
    dropSelf(Blocks.RESIN_BRICK_WALL);
    dropSelf(Blocks.RESIN_BRICK_STAIRS);
    dropSelf(Blocks.CHISELED_RESIN_BRICKS);
    dropSelf(Blocks.NETHER_BRICKS);
    dropSelf(Blocks.NETHER_BRICK_FENCE);
    dropSelf(Blocks.NETHER_BRICK_STAIRS);
    dropSelf(Blocks.CAULDRON);
    dropSelf(Blocks.END_STONE);
    dropSelf(Blocks.REDSTONE_LAMP);
    dropSelf(Blocks.SANDSTONE_STAIRS);
    dropSelf(Blocks.TRIPWIRE_HOOK);
    dropSelf(Blocks.EMERALD_BLOCK);
    dropSelf(Blocks.SPRUCE_STAIRS);
    dropSelf(Blocks.BIRCH_STAIRS);
    dropSelf(Blocks.JUNGLE_STAIRS);
    dropSelf(Blocks.COBBLESTONE_WALL);
    dropSelf(Blocks.MOSSY_COBBLESTONE_WALL);
    dropSelf(Blocks.FLOWER_POT);
    dropSelf(Blocks.OAK_BUTTON);
    dropSelf(Blocks.SPRUCE_BUTTON);
    dropSelf(Blocks.BIRCH_BUTTON);
    dropSelf(Blocks.JUNGLE_BUTTON);
    dropSelf(Blocks.ACACIA_BUTTON);
    dropSelf(Blocks.DARK_OAK_BUTTON);
    dropSelf(Blocks.PALE_OAK_BUTTON);
    dropSelf(Blocks.MANGROVE_BUTTON);
    dropSelf(Blocks.CHERRY_BUTTON);
    dropSelf(Blocks.BAMBOO_BUTTON);
    dropSelf(Blocks.ANVIL);
    dropSelf(Blocks.CHIPPED_ANVIL);
    dropSelf(Blocks.DAMAGED_ANVIL);
    dropSelf(Blocks.LIGHT_WEIGHTED_PRESSURE_PLATE);
    dropSelf(Blocks.HEAVY_WEIGHTED_PRESSURE_PLATE);
    dropSelf(Blocks.COMPARATOR);
    dropSelf(Blocks.DAYLIGHT_DETECTOR);
    dropSelf(Blocks.REDSTONE_BLOCK);
    dropSelf(Blocks.QUARTZ_BLOCK);
    dropSelf(Blocks.CHISELED_QUARTZ_BLOCK);
    dropSelf(Blocks.QUARTZ_PILLAR);
    dropSelf(Blocks.QUARTZ_STAIRS);
    dropSelf(Blocks.ACTIVATOR_RAIL);
    vanillaBlockLoot1 = this;
    Blocks.DYED_TERRACOTTA.forEach(x$0 -> rec$.dropSelf(x$0));
    dropSelf(Blocks.ACACIA_STAIRS);
    dropSelf(Blocks.DARK_OAK_STAIRS);
    dropSelf(Blocks.PALE_OAK_STAIRS);
    dropSelf(Blocks.CHERRY_STAIRS);
    dropSelf(Blocks.SLIME_BLOCK);
    dropSelf(Blocks.IRON_TRAPDOOR);
    dropSelf(Blocks.PRISMARINE);
    dropSelf(Blocks.PRISMARINE_BRICKS);
    dropSelf(Blocks.DARK_PRISMARINE);
    dropSelf(Blocks.PRISMARINE_STAIRS);
    dropSelf(Blocks.PRISMARINE_BRICK_STAIRS);
    dropSelf(Blocks.DARK_PRISMARINE_STAIRS);
    dropSelf(Blocks.HAY_BLOCK);
    vanillaBlockLoot1 = this;
    Blocks.CARPET.forEach(x$0 -> rec$.dropSelf(x$0));
    dropSelf(Blocks.TERRACOTTA);
    dropSelf(Blocks.COAL_BLOCK);
    dropSelf(Blocks.RED_SANDSTONE);
    dropSelf(Blocks.CHISELED_RED_SANDSTONE);
    dropSelf(Blocks.CUT_RED_SANDSTONE);
    dropSelf(Blocks.RED_SANDSTONE_STAIRS);
    dropSelf(Blocks.SMOOTH_STONE);
    dropSelf(Blocks.SMOOTH_SANDSTONE);
    dropSelf(Blocks.SMOOTH_QUARTZ);
    dropSelf(Blocks.SMOOTH_RED_SANDSTONE);
    dropSelf(Blocks.SPRUCE_FENCE_GATE);
    dropSelf(Blocks.BIRCH_FENCE_GATE);
    dropSelf(Blocks.JUNGLE_FENCE_GATE);
    dropSelf(Blocks.ACACIA_FENCE_GATE);
    dropSelf(Blocks.DARK_OAK_FENCE_GATE);
    dropSelf(Blocks.PALE_OAK_FENCE_GATE);
    dropSelf(Blocks.CHERRY_FENCE_GATE);
    dropSelf(Blocks.SPRUCE_FENCE);
    dropSelf(Blocks.BIRCH_FENCE);
    dropSelf(Blocks.JUNGLE_FENCE);
    dropSelf(Blocks.ACACIA_FENCE);
    dropSelf(Blocks.DARK_OAK_FENCE);
    dropSelf(Blocks.PALE_OAK_FENCE);
    dropSelf(Blocks.CHERRY_FENCE);
    dropSelf(Blocks.END_ROD);
    dropSelf(Blocks.PURPUR_BLOCK);
    dropSelf(Blocks.PURPUR_PILLAR);
    dropSelf(Blocks.PURPUR_STAIRS);
    dropSelf(Blocks.END_STONE_BRICKS);
    dropSelf(Blocks.MAGMA_BLOCK);
    dropSelf(Blocks.NETHER_WART_BLOCK);
    dropSelf(Blocks.RED_NETHER_BRICKS);
    dropSelf(Blocks.BONE_BLOCK);
    dropSelf(Blocks.OBSERVER);
    dropSelf(Blocks.TARGET);
    vanillaBlockLoot1 = this;
    Blocks.GLAZED_TERRACOTTA.forEach(x$0 -> rec$.dropSelf(x$0));
    vanillaBlockLoot1 = this;
    Blocks.CONCRETE.forEach(x$0 -> rec$.dropSelf(x$0));
    vanillaBlockLoot1 = this;
    Blocks.CONCRETE_POWDER.forEach(x$0 -> rec$.dropSelf(x$0));
    dropSelf(Blocks.KELP);
    dropSelf(Blocks.DRIED_KELP_BLOCK);
    dropSelf(Blocks.DEAD_TUBE_CORAL_BLOCK);
    dropSelf(Blocks.DEAD_BRAIN_CORAL_BLOCK);
    dropSelf(Blocks.DEAD_BUBBLE_CORAL_BLOCK);
    dropSelf(Blocks.DEAD_FIRE_CORAL_BLOCK);
    dropSelf(Blocks.DEAD_HORN_CORAL_BLOCK);
    dropSelf(Blocks.CONDUIT);
    dropSelf(Blocks.DRAGON_EGG);
    dropSelf(Blocks.BAMBOO);
    dropSelf(Blocks.POLISHED_GRANITE_STAIRS);
    dropSelf(Blocks.SMOOTH_RED_SANDSTONE_STAIRS);
    dropSelf(Blocks.MOSSY_STONE_BRICK_STAIRS);
    dropSelf(Blocks.POLISHED_DIORITE_STAIRS);
    dropSelf(Blocks.MOSSY_COBBLESTONE_STAIRS);
    dropSelf(Blocks.END_STONE_BRICK_STAIRS);
    dropSelf(Blocks.STONE_STAIRS);
    dropSelf(Blocks.SMOOTH_SANDSTONE_STAIRS);
    dropSelf(Blocks.SMOOTH_QUARTZ_STAIRS);
    dropSelf(Blocks.GRANITE_STAIRS);
    dropSelf(Blocks.ANDESITE_STAIRS);
    dropSelf(Blocks.RED_NETHER_BRICK_STAIRS);
    dropSelf(Blocks.POLISHED_ANDESITE_STAIRS);
    dropSelf(Blocks.DIORITE_STAIRS);
    dropSelf(Blocks.BRICK_WALL);
    dropSelf(Blocks.PRISMARINE_WALL);
    dropSelf(Blocks.RED_SANDSTONE_WALL);
    dropSelf(Blocks.MOSSY_STONE_BRICK_WALL);
    dropSelf(Blocks.GRANITE_WALL);
    dropSelf(Blocks.STONE_BRICK_WALL);
    dropSelf(Blocks.NETHER_BRICK_WALL);
    dropSelf(Blocks.ANDESITE_WALL);
    dropSelf(Blocks.RED_NETHER_BRICK_WALL);
    dropSelf(Blocks.SANDSTONE_WALL);
    dropSelf(Blocks.END_STONE_BRICK_WALL);
    dropSelf(Blocks.DIORITE_WALL);
    dropSelf(Blocks.MUD_BRICK_WALL);
    dropSelf(Blocks.LOOM);
    dropSelf(Blocks.SCAFFOLDING);
    dropSelf(Blocks.HONEY_BLOCK);
    dropSelf(Blocks.HONEYCOMB_BLOCK);
    dropSelf(Blocks.RESPAWN_ANCHOR);
    dropSelf(Blocks.LODESTONE);
    dropSelf(Blocks.WARPED_STEM);
    dropSelf(Blocks.WARPED_HYPHAE);
    dropSelf(Blocks.WARPED_FUNGUS);
    dropSelf(Blocks.WARPED_WART_BLOCK);
    dropSelf(Blocks.CRIMSON_STEM);
    dropSelf(Blocks.CRIMSON_HYPHAE);
    dropSelf(Blocks.CRIMSON_FUNGUS);
    dropSelf(Blocks.SHROOMLIGHT);
    dropSelf(Blocks.CRIMSON_PLANKS);
    dropSelf(Blocks.WARPED_PLANKS);
    dropSelf(Blocks.WARPED_PRESSURE_PLATE);
    dropSelf(Blocks.WARPED_FENCE);
    dropSelf(Blocks.WARPED_TRAPDOOR);
    dropSelf(Blocks.WARPED_FENCE_GATE);
    dropSelf(Blocks.WARPED_STAIRS);
    dropSelf(Blocks.WARPED_BUTTON);
    dropSelf(Blocks.WARPED_SIGN);
    dropSelf(Blocks.CRIMSON_PRESSURE_PLATE);
    dropSelf(Blocks.CRIMSON_FENCE);
    dropSelf(Blocks.CRIMSON_TRAPDOOR);
    dropSelf(Blocks.CRIMSON_FENCE_GATE);
    dropSelf(Blocks.CRIMSON_STAIRS);
    dropSelf(Blocks.CRIMSON_BUTTON);
    dropSelf(Blocks.CRIMSON_SIGN);
    dropSelf(Blocks.NETHERITE_BLOCK);
    dropSelf(Blocks.ANCIENT_DEBRIS);
    dropSelf(Blocks.BLACKSTONE);
    dropSelf(Blocks.POLISHED_BLACKSTONE_BRICKS);
    dropSelf(Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS);
    dropSelf(Blocks.BLACKSTONE_STAIRS);
    dropSelf(Blocks.BLACKSTONE_WALL);
    dropSelf(Blocks.POLISHED_BLACKSTONE_BRICK_WALL);
    dropSelf(Blocks.CHISELED_POLISHED_BLACKSTONE);
    dropSelf(Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS);
    dropSelf(Blocks.POLISHED_BLACKSTONE);
    dropSelf(Blocks.POLISHED_BLACKSTONE_STAIRS);
    dropSelf(Blocks.POLISHED_BLACKSTONE_PRESSURE_PLATE);
    dropSelf(Blocks.POLISHED_BLACKSTONE_BUTTON);
    dropSelf(Blocks.POLISHED_BLACKSTONE_WALL);
    dropSelf(Blocks.CHISELED_NETHER_BRICKS);
    dropSelf(Blocks.CRACKED_NETHER_BRICKS);
    dropSelf(Blocks.QUARTZ_BRICKS);
    dropSelf(Blocks.IRON_CHAIN);
    vanillaBlockLoot1 = this;
    Blocks.COPPER_CHAIN.forEach(x$0 -> rec$.dropSelf(x$0));
    dropSelf(Blocks.WARPED_ROOTS);
    dropSelf(Blocks.CRIMSON_ROOTS);
    dropSelf(Blocks.MUD_BRICKS);
    dropSelf(Blocks.MUDDY_MANGROVE_ROOTS);
    dropSelf(Blocks.MUD_BRICK_STAIRS);
    dropSelf(Blocks.AMETHYST_BLOCK);
    dropSelf(Blocks.CALCITE);
    dropSelf(Blocks.TUFF);
    dropSelf(Blocks.TINTED_GLASS);
    dropWhenSilkTouch(Blocks.SCULK_SENSOR);
    dropWhenSilkTouch(Blocks.CALIBRATED_SCULK_SENSOR);
    dropWhenSilkTouch(Blocks.SCULK);
    dropWhenSilkTouch(Blocks.SCULK_CATALYST);
    add(Blocks.SCULK_VEIN, block -> createMultifaceBlockDrops(block, hasSilkTouch()));
    dropWhenSilkTouch(Blocks.SCULK_SHRIEKER);
    dropWhenSilkTouch(Blocks.CHISELED_BOOKSHELF);
    vanillaBlockLoot1 = this;
    Blocks.COPPER_BLOCK.forEach(x$0 -> rec$.dropSelf(x$0));
    vanillaBlockLoot1 = this;
    Blocks.CUT_COPPER.forEach(x$0 -> rec$.dropSelf(x$0));
    vanillaBlockLoot1 = this;
    Blocks.CUT_COPPER_STAIRS.forEach(x$0 -> rec$.dropSelf(x$0));
    vanillaBlockLoot1 = this;
    Blocks.LIGHTNING_ROD.forEach(x$0 -> rec$.dropSelf(x$0));
    dropSelf(Blocks.POINTED_DRIPSTONE);
    dropSelf(Blocks.SULFUR_SPIKE);
    dropSelf(Blocks.DRIPSTONE_BLOCK);
    dropSelf(Blocks.SPORE_BLOSSOM);
    dropSelf(Blocks.FLOWERING_AZALEA);
    dropSelf(Blocks.AZALEA);
    dropSelf(Blocks.MOSS_CARPET);
    add(Blocks.PINK_PETALS, createSegmentedBlockDrops(Blocks.PINK_PETALS));
    add(Blocks.WILDFLOWERS, createSegmentedBlockDrops(Blocks.WILDFLOWERS));
    add(Blocks.LEAF_LITTER, createSegmentedBlockDrops(Blocks.LEAF_LITTER));
    dropSelf(Blocks.BIG_DRIPLEAF);
    dropSelf(Blocks.MOSS_BLOCK);
    vanillaBlockLoot1 = this;
    add(Blocks.PALE_MOSS_CARPET, x$0 -> rec$.createMossyCarpetBlockDrops(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.PALE_HANGING_MOSS, x$0 -> rec$.createShearsOrSilkTouchOnlyDrop(x$0));
    dropSelf(Blocks.PALE_MOSS_BLOCK);
    dropSelf(Blocks.ROOTED_DIRT);
    dropSelf(Blocks.COBBLED_DEEPSLATE);
    dropSelf(Blocks.COBBLED_DEEPSLATE_STAIRS);
    dropSelf(Blocks.COBBLED_DEEPSLATE_WALL);
    dropSelf(Blocks.POLISHED_DEEPSLATE);
    dropSelf(Blocks.POLISHED_DEEPSLATE_STAIRS);
    dropSelf(Blocks.POLISHED_DEEPSLATE_WALL);
    dropSelf(Blocks.DEEPSLATE_TILES);
    dropSelf(Blocks.DEEPSLATE_TILE_STAIRS);
    dropSelf(Blocks.DEEPSLATE_TILE_WALL);
    dropSelf(Blocks.DEEPSLATE_BRICKS);
    dropSelf(Blocks.DEEPSLATE_BRICK_STAIRS);
    dropSelf(Blocks.DEEPSLATE_BRICK_WALL);
    dropSelf(Blocks.CHISELED_DEEPSLATE);
    dropSelf(Blocks.CRACKED_DEEPSLATE_BRICKS);
    dropSelf(Blocks.CRACKED_DEEPSLATE_TILES);
    dropSelf(Blocks.RAW_IRON_BLOCK);
    dropSelf(Blocks.RAW_COPPER_BLOCK);
    dropSelf(Blocks.RAW_GOLD_BLOCK);
    dropSelf(Blocks.OCHRE_FROGLIGHT);
    dropSelf(Blocks.VERDANT_FROGLIGHT);
    dropSelf(Blocks.PEARLESCENT_FROGLIGHT);
    dropSelf(Blocks.MANGROVE_ROOTS);
    dropSelf(Blocks.MANGROVE_LOG);
    dropSelf(Blocks.MUD);
    dropSelf(Blocks.PACKED_MUD);
    dropSelf(Blocks.CRAFTER);
    dropSelf(Blocks.CHISELED_TUFF);
    dropSelf(Blocks.TUFF_STAIRS);
    dropSelf(Blocks.TUFF_WALL);
    dropSelf(Blocks.POLISHED_TUFF);
    dropSelf(Blocks.POLISHED_TUFF_STAIRS);
    dropSelf(Blocks.POLISHED_TUFF_WALL);
    dropSelf(Blocks.TUFF_BRICKS);
    dropSelf(Blocks.TUFF_BRICK_STAIRS);
    dropSelf(Blocks.TUFF_BRICK_WALL);
    dropSelf(Blocks.CHISELED_TUFF_BRICKS);
    vanillaBlockLoot1 = this;
    add(Blocks.TUFF_SLAB, x$0 -> rec$.createSlabItemTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.TUFF_BRICK_SLAB, x$0 -> rec$.createSlabItemTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.POLISHED_TUFF_SLAB, x$0 -> rec$.createSlabItemTable(x$0));
    dropSelf(Blocks.SULFUR);
    dropSelf(Blocks.POTENT_SULFUR);
    dropSelf(Blocks.SULFUR_STAIRS);
    vanillaBlockLoot1 = this;
    add(Blocks.SULFUR_SLAB, x$0 -> rec$.createSlabItemTable(x$0));
    dropSelf(Blocks.SULFUR_WALL);
    dropSelf(Blocks.CHISELED_SULFUR);
    dropSelf(Blocks.POLISHED_SULFUR);
    dropSelf(Blocks.POLISHED_SULFUR_STAIRS);
    vanillaBlockLoot1 = this;
    add(Blocks.POLISHED_SULFUR_SLAB, x$0 -> rec$.createSlabItemTable(x$0));
    dropSelf(Blocks.POLISHED_SULFUR_WALL);
    dropSelf(Blocks.SULFUR_BRICKS);
    dropSelf(Blocks.SULFUR_BRICK_STAIRS);
    vanillaBlockLoot1 = this;
    add(Blocks.SULFUR_BRICK_SLAB, x$0 -> rec$.createSlabItemTable(x$0));
    dropSelf(Blocks.SULFUR_BRICK_WALL);
    dropSelf(Blocks.CINNABAR);
    dropSelf(Blocks.CINNABAR_STAIRS);
    vanillaBlockLoot1 = this;
    add(Blocks.CINNABAR_SLAB, x$0 -> rec$.createSlabItemTable(x$0));
    dropSelf(Blocks.CINNABAR_WALL);
    dropSelf(Blocks.CHISELED_CINNABAR);
    dropSelf(Blocks.POLISHED_CINNABAR);
    dropSelf(Blocks.POLISHED_CINNABAR_STAIRS);
    vanillaBlockLoot1 = this;
    add(Blocks.POLISHED_CINNABAR_SLAB, x$0 -> rec$.createSlabItemTable(x$0));
    dropSelf(Blocks.POLISHED_CINNABAR_WALL);
    dropSelf(Blocks.CINNABAR_BRICKS);
    dropSelf(Blocks.CINNABAR_BRICK_STAIRS);
    vanillaBlockLoot1 = this;
    add(Blocks.CINNABAR_BRICK_SLAB, x$0 -> rec$.createSlabItemTable(x$0));
    dropSelf(Blocks.CINNABAR_BRICK_WALL);
    vanillaBlockLoot1 = this;
    Blocks.CHISELED_COPPER.forEach(x$0 -> rec$.dropSelf(x$0));
    vanillaBlockLoot1 = this;
    Blocks.COPPER_GRATE.forEach(x$0 -> rec$.dropSelf(x$0));
    vanillaBlockLoot1 = this;
    Blocks.COPPER_BULB.forEach(x$0 -> rec$.dropSelf(x$0));
    Blocks.COPPER_GOLEM_STATUE.forEach(block -> add(block, createCopperGolemStatueBlock(block)));
    dropSelf(Blocks.HEAVY_CORE);
    dropSelf(Blocks.FIREFLY_BUSH);
    dropSelf(Blocks.CACTUS_FLOWER);
    dropOther(Blocks.FARMLAND, Blocks.DIRT);
    dropOther(Blocks.TRIPWIRE, Items.STRING);
    dropOther(Blocks.DIRT_PATH, Blocks.DIRT);
    dropOther(Blocks.KELP_PLANT, Blocks.KELP);
    dropOther(Blocks.BAMBOO_SAPLING, Blocks.BAMBOO);
    dropOther(Blocks.WATER_CAULDRON, Blocks.CAULDRON);
    dropOther(Blocks.LAVA_CAULDRON, Blocks.CAULDRON);
    dropOther(Blocks.POWDER_SNOW_CAULDRON, Blocks.CAULDRON);
    dropOther(Blocks.BIG_DRIPLEAF_STEM, Blocks.BIG_DRIPLEAF);
    add(Blocks.STONE, block -> createSingleItemTableWithSilkTouch(block, Blocks.COBBLESTONE));
    add(Blocks.DEEPSLATE, block -> createSingleItemTableWithSilkTouch(block, Blocks.COBBLED_DEEPSLATE));
    add(Blocks.GRASS_BLOCK, block -> createSingleItemTableWithSilkTouch(block, Blocks.DIRT));
    add(Blocks.PODZOL, block -> createSingleItemTableWithSilkTouch(block, Blocks.DIRT));
    add(Blocks.MYCELIUM, block -> createSingleItemTableWithSilkTouch(block, Blocks.DIRT));
    add(Blocks.TUBE_CORAL_BLOCK, block -> createSingleItemTableWithSilkTouch(block, Blocks.DEAD_TUBE_CORAL_BLOCK));
    add(Blocks.BRAIN_CORAL_BLOCK, block -> createSingleItemTableWithSilkTouch(block, Blocks.DEAD_BRAIN_CORAL_BLOCK));
    add(Blocks.BUBBLE_CORAL_BLOCK, block -> createSingleItemTableWithSilkTouch(block, Blocks.DEAD_BUBBLE_CORAL_BLOCK));
    add(Blocks.FIRE_CORAL_BLOCK, block -> createSingleItemTableWithSilkTouch(block, Blocks.DEAD_FIRE_CORAL_BLOCK));
    add(Blocks.HORN_CORAL_BLOCK, block -> createSingleItemTableWithSilkTouch(block, Blocks.DEAD_HORN_CORAL_BLOCK));
    add(Blocks.CRIMSON_NYLIUM, block -> createSingleItemTableWithSilkTouch(block, Blocks.NETHERRACK));
    add(Blocks.WARPED_NYLIUM, block -> createSingleItemTableWithSilkTouch(block, Blocks.NETHERRACK));
    add(Blocks.BOOKSHELF, block -> createSingleItemTableWithSilkTouch(block, Items.BOOK, ConstantValue.exactly(3.0F)));
    add(Blocks.CLAY, block -> createSingleItemTableWithSilkTouch(block, Items.CLAY_BALL, ConstantValue.exactly(4.0F)));
    add(Blocks.ENDER_CHEST, block -> createSingleItemTableWithSilkTouch(block, Blocks.OBSIDIAN, ConstantValue.exactly(8.0F)));
    add(Blocks.SNOW_BLOCK, block -> createSingleItemTableWithSilkTouch(block, Items.SNOWBALL, ConstantValue.exactly(4.0F)));
    add(Blocks.CHORUS_PLANT, createSingleItemTable(Items.CHORUS_FRUIT, UniformGenerator.between(0.0F, 1.0F)));
    dropPottedContents(Blocks.POTTED_OAK_SAPLING);
    dropPottedContents(Blocks.POTTED_SPRUCE_SAPLING);
    dropPottedContents(Blocks.POTTED_BIRCH_SAPLING);
    dropPottedContents(Blocks.POTTED_JUNGLE_SAPLING);
    dropPottedContents(Blocks.POTTED_ACACIA_SAPLING);
    dropPottedContents(Blocks.POTTED_DARK_OAK_SAPLING);
    dropPottedContents(Blocks.POTTED_PALE_OAK_SAPLING);
    dropPottedContents(Blocks.POTTED_MANGROVE_PROPAGULE);
    dropPottedContents(Blocks.POTTED_CHERRY_SAPLING);
    dropPottedContents(Blocks.POTTED_FERN);
    dropPottedContents(Blocks.POTTED_DANDELION);
    dropPottedContents(Blocks.POTTED_GOLDEN_DANDELION);
    dropPottedContents(Blocks.POTTED_POPPY);
    dropPottedContents(Blocks.POTTED_OPEN_EYEBLOSSOM);
    dropPottedContents(Blocks.POTTED_CLOSED_EYEBLOSSOM);
    dropPottedContents(Blocks.POTTED_BLUE_ORCHID);
    dropPottedContents(Blocks.POTTED_ALLIUM);
    dropPottedContents(Blocks.POTTED_AZURE_BLUET);
    dropPottedContents(Blocks.POTTED_RED_TULIP);
    dropPottedContents(Blocks.POTTED_ORANGE_TULIP);
    dropPottedContents(Blocks.POTTED_WHITE_TULIP);
    dropPottedContents(Blocks.POTTED_PINK_TULIP);
    dropPottedContents(Blocks.POTTED_OXEYE_DAISY);
    dropPottedContents(Blocks.POTTED_CORNFLOWER);
    dropPottedContents(Blocks.POTTED_LILY_OF_THE_VALLEY);
    dropPottedContents(Blocks.POTTED_WITHER_ROSE);
    dropPottedContents(Blocks.POTTED_RED_MUSHROOM);
    dropPottedContents(Blocks.POTTED_BROWN_MUSHROOM);
    dropPottedContents(Blocks.POTTED_DEAD_BUSH);
    dropPottedContents(Blocks.POTTED_CACTUS);
    dropPottedContents(Blocks.POTTED_BAMBOO);
    dropPottedContents(Blocks.POTTED_CRIMSON_FUNGUS);
    dropPottedContents(Blocks.POTTED_WARPED_FUNGUS);
    dropPottedContents(Blocks.POTTED_CRIMSON_ROOTS);
    dropPottedContents(Blocks.POTTED_WARPED_ROOTS);
    dropPottedContents(Blocks.POTTED_AZALEA);
    dropPottedContents(Blocks.POTTED_FLOWERING_AZALEA);
    dropPottedContents(Blocks.POTTED_TORCHFLOWER);
    vanillaBlockLoot1 = this;
    add(Blocks.OAK_SLAB, x$0 -> rec$.createSlabItemTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.PETRIFIED_OAK_SLAB, x$0 -> rec$.createSlabItemTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.SPRUCE_SLAB, x$0 -> rec$.createSlabItemTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.BIRCH_SLAB, x$0 -> rec$.createSlabItemTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.JUNGLE_SLAB, x$0 -> rec$.createSlabItemTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.ACACIA_SLAB, x$0 -> rec$.createSlabItemTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.DARK_OAK_SLAB, x$0 -> rec$.createSlabItemTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.PALE_OAK_SLAB, x$0 -> rec$.createSlabItemTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.MANGROVE_SLAB, x$0 -> rec$.createSlabItemTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.CHERRY_SLAB, x$0 -> rec$.createSlabItemTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.BAMBOO_SLAB, x$0 -> rec$.createSlabItemTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.BAMBOO_MOSAIC_SLAB, x$0 -> rec$.createSlabItemTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.BRICK_SLAB, x$0 -> rec$.createSlabItemTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.COBBLESTONE_SLAB, x$0 -> rec$.createSlabItemTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.DARK_PRISMARINE_SLAB, x$0 -> rec$.createSlabItemTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.NETHER_BRICK_SLAB, x$0 -> rec$.createSlabItemTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.PRISMARINE_BRICK_SLAB, x$0 -> rec$.createSlabItemTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.PRISMARINE_SLAB, x$0 -> rec$.createSlabItemTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.PURPUR_SLAB, x$0 -> rec$.createSlabItemTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.QUARTZ_SLAB, x$0 -> rec$.createSlabItemTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.RED_SANDSTONE_SLAB, x$0 -> rec$.createSlabItemTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.SANDSTONE_SLAB, x$0 -> rec$.createSlabItemTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.CUT_RED_SANDSTONE_SLAB, x$0 -> rec$.createSlabItemTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.CUT_SANDSTONE_SLAB, x$0 -> rec$.createSlabItemTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.STONE_BRICK_SLAB, x$0 -> rec$.createSlabItemTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.STONE_SLAB, x$0 -> rec$.createSlabItemTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.SMOOTH_STONE_SLAB, x$0 -> rec$.createSlabItemTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.POLISHED_GRANITE_SLAB, x$0 -> rec$.createSlabItemTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.SMOOTH_RED_SANDSTONE_SLAB, x$0 -> rec$.createSlabItemTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.MOSSY_STONE_BRICK_SLAB, x$0 -> rec$.createSlabItemTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.POLISHED_DIORITE_SLAB, x$0 -> rec$.createSlabItemTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.MOSSY_COBBLESTONE_SLAB, x$0 -> rec$.createSlabItemTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.END_STONE_BRICK_SLAB, x$0 -> rec$.createSlabItemTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.SMOOTH_SANDSTONE_SLAB, x$0 -> rec$.createSlabItemTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.SMOOTH_QUARTZ_SLAB, x$0 -> rec$.createSlabItemTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.GRANITE_SLAB, x$0 -> rec$.createSlabItemTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.ANDESITE_SLAB, x$0 -> rec$.createSlabItemTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.RED_NETHER_BRICK_SLAB, x$0 -> rec$.createSlabItemTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.POLISHED_ANDESITE_SLAB, x$0 -> rec$.createSlabItemTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.DIORITE_SLAB, x$0 -> rec$.createSlabItemTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.CRIMSON_SLAB, x$0 -> rec$.createSlabItemTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.WARPED_SLAB, x$0 -> rec$.createSlabItemTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.BLACKSTONE_SLAB, x$0 -> rec$.createSlabItemTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.POLISHED_BLACKSTONE_BRICK_SLAB, x$0 -> rec$.createSlabItemTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.POLISHED_BLACKSTONE_SLAB, x$0 -> rec$.createSlabItemTable(x$0));
    Blocks.CUT_COPPER_SLAB.forEach(block -> {
          VanillaBlockLoot rec$ = this;
          add(block, x$0 -> rec$.createSlabItemTable(x$0));
        });
    vanillaBlockLoot1 = this;
    add(Blocks.COBBLED_DEEPSLATE_SLAB, x$0 -> rec$.createSlabItemTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.POLISHED_DEEPSLATE_SLAB, x$0 -> rec$.createSlabItemTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.DEEPSLATE_TILE_SLAB, x$0 -> rec$.createSlabItemTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.DEEPSLATE_BRICK_SLAB, x$0 -> rec$.createSlabItemTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.MUD_BRICK_SLAB, x$0 -> rec$.createSlabItemTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.RESIN_BRICK_SLAB, x$0 -> rec$.createSlabItemTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.OAK_DOOR, x$0 -> rec$.createDoorTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.SPRUCE_DOOR, x$0 -> rec$.createDoorTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.BIRCH_DOOR, x$0 -> rec$.createDoorTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.JUNGLE_DOOR, x$0 -> rec$.createDoorTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.ACACIA_DOOR, x$0 -> rec$.createDoorTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.DARK_OAK_DOOR, x$0 -> rec$.createDoorTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.PALE_OAK_DOOR, x$0 -> rec$.createDoorTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.MANGROVE_DOOR, x$0 -> rec$.createDoorTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.CHERRY_DOOR, x$0 -> rec$.createDoorTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.BAMBOO_DOOR, x$0 -> rec$.createDoorTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.WARPED_DOOR, x$0 -> rec$.createDoorTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.CRIMSON_DOOR, x$0 -> rec$.createDoorTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.IRON_DOOR, x$0 -> rec$.createDoorTable(x$0));
    Blocks.COPPER_DOOR.forEach(block -> {
          VanillaBlockLoot rec$ = this;
          add(block, x$0 -> rec$.createDoorTable(x$0));
        });
    Blocks.BED.forEach(block -> add(block, paramBlock1 -> createSinglePropConditionTable(block, BedBlock.PART, BedPart.HEAD)));
    add(Blocks.LILAC, block -> createSinglePropConditionTable(block, DoublePlantBlock.HALF, DoubleBlockHalf.LOWER));
    add(Blocks.SUNFLOWER, block -> createSinglePropConditionTable(block, DoublePlantBlock.HALF, DoubleBlockHalf.LOWER));
    add(Blocks.PEONY, block -> createSinglePropConditionTable(block, DoublePlantBlock.HALF, DoubleBlockHalf.LOWER));
    add(Blocks.ROSE_BUSH, block -> createSinglePropConditionTable(block, DoublePlantBlock.HALF, DoubleBlockHalf.LOWER));
    add(Blocks.TNT, LootTable.lootTable()
        .withPool(applyExplosionCondition(Blocks.TNT, LootPool.lootPool()
            .setRolls(ConstantValue.exactly(1.0F))
            .add((LootPoolEntryContainer.Builder<?>)LootItem.lootTableItem(Blocks.TNT)
              .when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(Blocks.TNT).setProperties(StatePropertiesPredicate.Builder.properties().hasProperty(TntBlock.UNSTABLE, false)))))));
    add(Blocks.COCOA, block -> LootTable.lootTable()
        .withPool(LootPool.lootPool()
          .setRolls(ConstantValue.exactly(1.0F))
          .add(applyExplosionDecay(block, (FunctionUserBuilder<LootPoolEntryContainer.Builder<?>>)LootItem.lootTableItem(Items.COCOA_BEANS)
              .apply(
                (LootItemFunction.Builder)SetItemCountFunction.setCount(ConstantValue.exactly(3.0F)).when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(block).setProperties(StatePropertiesPredicate.Builder.properties().hasProperty(CocoaBlock.AGE, 2))))))));
    add(Blocks.SEA_PICKLE, block -> LootTable.lootTable()
        .withPool(LootPool.lootPool()
          .setRolls(ConstantValue.exactly(1.0F))
          .add(applyExplosionDecay(Blocks.SEA_PICKLE, (FunctionUserBuilder<LootPoolEntryContainer.Builder<?>>)LootItem.lootTableItem(block)
              .apply(List.of(Integer.valueOf(2), Integer.valueOf(3), Integer.valueOf(4)), count -> SetItemCountFunction.setCount(ConstantValue.exactly((float)count)).when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(block).setProperties(StatePropertiesPredicate.Builder.properties().hasProperty(SeaPickleBlock.PICKLES, count.intValue()))))))));
    add(Blocks.COMPOSTER, block -> LootTable.lootTable()
        .withPool(LootPool.lootPool()
          .add((LootPoolEntryContainer.Builder<?>)applyExplosionDecay(block, (FunctionUserBuilder)LootItem.lootTableItem(Items.COMPOSTER))))
        
        .withPool(LootPool.lootPool()
          .add(LootItem.lootTableItem(Items.BONE_MEAL)).when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(block).setProperties(StatePropertiesPredicate.Builder.properties().hasProperty(ComposterBlock.LEVEL, 8)))));
    vanillaBlockLoot1 = this;
    add(Blocks.CAVE_VINES, x$0 -> rec$.createCaveVinesDrop(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.CAVE_VINES_PLANT, x$0 -> rec$.createCaveVinesDrop(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.CANDLE, x$0 -> rec$.createCandleDrops(x$0));
    Blocks.DYED_CANDLE.forEach(block -> {
          VanillaBlockLoot rec$ = this;
          add(block, x$0 -> rec$.createCandleDrops(x$0));
        });
    vanillaBlockLoot1 = this;
    add(Blocks.BEACON, x$0 -> rec$.createNameableBlockEntityTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.BREWING_STAND, x$0 -> rec$.createNameableBlockEntityTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.CHEST, x$0 -> rec$.createNameableBlockEntityTable(x$0));
    Blocks.COPPER_CHEST.forEach(block -> {
          VanillaBlockLoot rec$ = this;
          add(block, x$0 -> rec$.createNameableBlockEntityTable(x$0));
        });
    vanillaBlockLoot1 = this;
    add(Blocks.DISPENSER, x$0 -> rec$.createNameableBlockEntityTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.DROPPER, x$0 -> rec$.createNameableBlockEntityTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.ENCHANTING_TABLE, x$0 -> rec$.createNameableBlockEntityTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.FURNACE, x$0 -> rec$.createNameableBlockEntityTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.HOPPER, x$0 -> rec$.createNameableBlockEntityTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.TRAPPED_CHEST, x$0 -> rec$.createNameableBlockEntityTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.SMOKER, x$0 -> rec$.createNameableBlockEntityTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.BLAST_FURNACE, x$0 -> rec$.createNameableBlockEntityTable(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.BARREL, x$0 -> rec$.createNameableBlockEntityTable(x$0));
    dropSelf(Blocks.CARTOGRAPHY_TABLE);
    dropSelf(Blocks.FLETCHING_TABLE);
    dropSelf(Blocks.GRINDSTONE);
    dropSelf(Blocks.LECTERN);
    dropSelf(Blocks.SMITHING_TABLE);
    dropSelf(Blocks.STONECUTTER);
    dropSelf(Blocks.ACACIA_SHELF);
    dropSelf(Blocks.BAMBOO_SHELF);
    dropSelf(Blocks.BIRCH_SHELF);
    dropSelf(Blocks.CHERRY_SHELF);
    dropSelf(Blocks.CRIMSON_SHELF);
    dropSelf(Blocks.DARK_OAK_SHELF);
    dropSelf(Blocks.JUNGLE_SHELF);
    dropSelf(Blocks.MANGROVE_SHELF);
    dropSelf(Blocks.OAK_SHELF);
    dropSelf(Blocks.PALE_OAK_SHELF);
    dropSelf(Blocks.SPRUCE_SHELF);
    dropSelf(Blocks.WARPED_SHELF);
    add(Blocks.BELL, this::createSingleItemTable);
    add(Blocks.LANTERN, this::createSingleItemTable);
    add(Blocks.SOUL_LANTERN, this::createSingleItemTable);
    Blocks.COPPER_LANTERN.forEach(block -> add(block, this::createSingleItemTable));
    vanillaBlockLoot1 = this;
    add(Blocks.SHULKER_BOX, x$0 -> rec$.createShulkerBoxDrop(x$0));
    Blocks.DYED_SHULKER_BOX.forEach(block -> {
          VanillaBlockLoot rec$ = this;
          add(block, x$0 -> rec$.createShulkerBoxDrop(x$0));
        });
    Blocks.BANNER.forEach(block -> {
          VanillaBlockLoot rec$ = this;
          add(block, x$0 -> rec$.createBannerDrop(x$0));
        });
    add(Blocks.PLAYER_HEAD, block -> LootTable.lootTable()
        .withPool(applyExplosionCondition(block, LootPool.lootPool()
            .setRolls(ConstantValue.exactly(1.0F))
            .add((LootPoolEntryContainer.Builder<?>)LootItem.lootTableItem(block)
              .apply(CopyComponentsFunction.copyComponentsFromBlockEntity(LootContextParams.BLOCK_ENTITY)
                .include(DataComponents.PROFILE)
                .include(DataComponents.NOTE_BLOCK_SOUND)
                .include(DataComponents.CUSTOM_NAME))))));
    add(Blocks.SKELETON_SKULL, this::createMobSkullDrop);
    add(Blocks.WITHER_SKELETON_SKULL, this::createMobSkullDrop);
    add(Blocks.ZOMBIE_HEAD, this::createMobSkullDrop);
    add(Blocks.CREEPER_HEAD, this::createMobSkullDrop);
    add(Blocks.PIGLIN_HEAD, this::createMobSkullDrop);
    add(Blocks.DRAGON_HEAD, this::createMobSkullDrop);
    vanillaBlockLoot1 = this;
    add(Blocks.BEE_NEST, x$0 -> rec$.createBeeNestDrop(x$0));
    vanillaBlockLoot1 = this;
    add(Blocks.BEEHIVE, x$0 -> rec$.createBeeHiveDrop(x$0));
    add(Blocks.OAK_LEAVES, block -> createOakLeavesDrops(block, Blocks.OAK_SAPLING, NORMAL_LEAVES_SAPLING_CHANCES));
    add(Blocks.SPRUCE_LEAVES, block -> createLeavesDrops(block, Blocks.SPRUCE_SAPLING, NORMAL_LEAVES_SAPLING_CHANCES));
    add(Blocks.BIRCH_LEAVES, block -> createLeavesDrops(block, Blocks.BIRCH_SAPLING, NORMAL_LEAVES_SAPLING_CHANCES));
    add(Blocks.JUNGLE_LEAVES, block -> createLeavesDrops(block, Blocks.JUNGLE_SAPLING, JUNGLE_LEAVES_SAPLING_CHANGES));
    add(Blocks.ACACIA_LEAVES, block -> createLeavesDrops(block, Blocks.ACACIA_SAPLING, NORMAL_LEAVES_SAPLING_CHANCES));
    add(Blocks.DARK_OAK_LEAVES, block -> createOakLeavesDrops(block, Blocks.DARK_OAK_SAPLING, NORMAL_LEAVES_SAPLING_CHANCES));
    add(Blocks.PALE_OAK_LEAVES, block -> createLeavesDrops(block, Blocks.PALE_OAK_SAPLING, NORMAL_LEAVES_SAPLING_CHANCES));
    add(Blocks.CHERRY_LEAVES, block -> createLeavesDrops(block, Blocks.CHERRY_SAPLING, NORMAL_LEAVES_SAPLING_CHANCES));
    add(Blocks.AZALEA_LEAVES, block -> createLeavesDrops(block, Blocks.AZALEA, NORMAL_LEAVES_SAPLING_CHANCES));
    add(Blocks.FLOWERING_AZALEA_LEAVES, block -> createLeavesDrops(block, Blocks.FLOWERING_AZALEA, NORMAL_LEAVES_SAPLING_CHANCES));
    LootItemCondition.Builder isBeetrootMaxAge = LootItemBlockStatePropertyCondition.hasBlockStateProperties(Blocks.BEETROOTS).setProperties(StatePropertiesPredicate.Builder.properties().hasProperty(BeetrootBlock.AGE, 3));
    add(Blocks.BEETROOTS, createCropDrops(Blocks.BEETROOTS, Items.BEETROOT, Items.BEETROOT_SEEDS, isBeetrootMaxAge));
    LootItemCondition.Builder isWheatMaxAge = LootItemBlockStatePropertyCondition.hasBlockStateProperties(Blocks.WHEAT).setProperties(StatePropertiesPredicate.Builder.properties().hasProperty(CropBlock.AGE, 7));
    add(Blocks.WHEAT, createCropDrops(Blocks.WHEAT, Items.WHEAT, Items.WHEAT_SEEDS, isWheatMaxAge));
    LootItemCondition.Builder isCarrotMaxAge = LootItemBlockStatePropertyCondition.hasBlockStateProperties(Blocks.CARROTS).setProperties(StatePropertiesPredicate.Builder.properties().hasProperty(CarrotBlock.AGE, 7));
    LootItemCondition.Builder isMangrovePropaguleMaxAge = LootItemBlockStatePropertyCondition.hasBlockStateProperties(Blocks.MANGROVE_PROPAGULE).setProperties(StatePropertiesPredicate.Builder.properties().hasProperty(MangrovePropaguleBlock.AGE, 4));
    add(Blocks.MANGROVE_PROPAGULE, applyExplosionDecay(Blocks.MANGROVE_PROPAGULE, LootTable.lootTable()
          .withPool(LootPool.lootPool()
            .when(isMangrovePropaguleMaxAge)
            .add(LootItem.lootTableItem(Items.MANGROVE_PROPAGULE)))));
    add(Blocks.TORCHFLOWER_CROP, applyExplosionDecay(Blocks.TORCHFLOWER_CROP, LootTable.lootTable()
          .withPool(LootPool.lootPool()
            .add(LootItem.lootTableItem(Items.TORCHFLOWER_SEEDS)))));
    dropSelf(Blocks.SNIFFER_EGG);
    dropSelf(Blocks.DRIED_GHAST);
    add(Blocks.PITCHER_CROP, block -> createPitcherCropLoot());
    dropSelf(Blocks.PITCHER_PLANT);
    add(Blocks.PITCHER_PLANT, applyExplosionDecay(Blocks.PITCHER_PLANT, LootTable.lootTable()
          .withPool(LootPool.lootPool()
            .add((LootPoolEntryContainer.Builder<?>)LootItem.lootTableItem(Items.PITCHER_PLANT)
              
              .when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(Blocks.PITCHER_PLANT).setProperties(StatePropertiesPredicate.Builder.properties()
                  .hasProperty(DoublePlantBlock.HALF, DoubleBlockHalf.LOWER)))))));
    add(Blocks.CARROTS, applyExplosionDecay(Blocks.CARROTS, LootTable.lootTable()
          .withPool(LootPool.lootPool()
            .add(LootItem.lootTableItem(Items.CARROT)))
          
          .withPool(LootPool.lootPool()
            .when(isCarrotMaxAge)
            .add((LootPoolEntryContainer.Builder<?>)LootItem.lootTableItem(Items.CARROT).apply(ApplyBonusCount.addBonusBinomialDistributionCount(enchantments.getOrThrow(Enchantments.FORTUNE), 0.5714286F, 3))))));
    LootItemCondition.Builder isPotatoMaxAge = LootItemBlockStatePropertyCondition.hasBlockStateProperties(Blocks.POTATOES).setProperties(StatePropertiesPredicate.Builder.properties().hasProperty(PotatoBlock.AGE, 7));
    add(Blocks.POTATOES, applyExplosionDecay(Blocks.POTATOES, LootTable.lootTable()
          .withPool(LootPool.lootPool()
            .add(LootItem.lootTableItem(Items.POTATO)))
          
          .withPool(LootPool.lootPool()
            .when(isPotatoMaxAge)
            .add((LootPoolEntryContainer.Builder<?>)LootItem.lootTableItem(Items.POTATO).apply(ApplyBonusCount.addBonusBinomialDistributionCount(enchantments.getOrThrow(Enchantments.FORTUNE), 0.5714286F, 3))))
          
          .withPool(LootPool.lootPool()
            .when(isPotatoMaxAge)
            .add((LootPoolEntryContainer.Builder<?>)LootItem.lootTableItem(Items.POISONOUS_POTATO).when(LootItemRandomChanceCondition.randomChance(0.02F))))));
    add(Blocks.SWEET_BERRY_BUSH, block -> applyExplosionDecay(block, LootTable.lootTable()
          .withPool(
            LootPool.lootPool()
            .when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(Blocks.SWEET_BERRY_BUSH).setProperties(StatePropertiesPredicate.Builder.properties().hasProperty(SweetBerryBushBlock.AGE, 3)))
            .add(LootItem.lootTableItem(Items.SWEET_BERRIES))
            .apply(SetItemCountFunction.setCount(UniformGenerator.between(2.0F, 3.0F)))
            .apply(ApplyBonusCount.addUniformBonusCount(enchantments.getOrThrow(Enchantments.FORTUNE))))
          
          .withPool(
            LootPool.lootPool()
            .when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(Blocks.SWEET_BERRY_BUSH).setProperties(StatePropertiesPredicate.Builder.properties().hasProperty(SweetBerryBushBlock.AGE, 2)))
            .add(LootItem.lootTableItem(Items.SWEET_BERRIES))
            .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 2.0F)))
            .apply(ApplyBonusCount.addUniformBonusCount(enchantments.getOrThrow(Enchantments.FORTUNE))))));
    add(Blocks.BROWN_MUSHROOM_BLOCK, block -> createMushroomBlockDrop(block, Blocks.BROWN_MUSHROOM));
    add(Blocks.RED_MUSHROOM_BLOCK, block -> createMushroomBlockDrop(block, Blocks.RED_MUSHROOM));
    add(Blocks.COAL_ORE, block -> createOreDrop(block, Items.COAL));
    add(Blocks.DEEPSLATE_COAL_ORE, block -> createOreDrop(block, Items.COAL));
    add(Blocks.EMERALD_ORE, block -> createOreDrop(block, Items.EMERALD));
    add(Blocks.DEEPSLATE_EMERALD_ORE, block -> createOreDrop(block, Items.EMERALD));
    add(Blocks.NETHER_QUARTZ_ORE, block -> createOreDrop(block, Items.QUARTZ));
    add(Blocks.DIAMOND_ORE, block -> createOreDrop(block, Items.DIAMOND));
    add(Blocks.DEEPSLATE_DIAMOND_ORE, block -> createOreDrop(block, Items.DIAMOND));
    VanillaBlockLoot vanillaBlockLoot2 = this;
    add(Blocks.COPPER_ORE, x$0 -> rec$.createCopperOreDrops(x$0));
    vanillaBlockLoot2 = this;
    add(Blocks.DEEPSLATE_COPPER_ORE, x$0 -> rec$.createCopperOreDrops(x$0));
    add(Blocks.IRON_ORE, block -> createOreDrop(block, Items.RAW_IRON));
    add(Blocks.DEEPSLATE_IRON_ORE, block -> createOreDrop(block, Items.RAW_IRON));
    add(Blocks.GOLD_ORE, block -> createOreDrop(block, Items.RAW_GOLD));
    add(Blocks.DEEPSLATE_GOLD_ORE, block -> createOreDrop(block, Items.RAW_GOLD));
    add(Blocks.NETHER_GOLD_ORE, block -> createSilkTouchDispatchTable(block, 
          applyExplosionDecay(block, LootItem.lootTableItem(Items.GOLD_NUGGET)
            .apply(SetItemCountFunction.setCount(UniformGenerator.between(2.0F, 6.0F)))
            .apply(ApplyBonusCount.addOreBonusCount(enchantments.getOrThrow(Enchantments.FORTUNE))))));
    vanillaBlockLoot2 = this;
    add(Blocks.LAPIS_ORE, x$0 -> rec$.createLapisOreDrops(x$0));
    vanillaBlockLoot2 = this;
    add(Blocks.DEEPSLATE_LAPIS_ORE, x$0 -> rec$.createLapisOreDrops(x$0));
    add(Blocks.COBWEB, block -> createSilkTouchOrShearsDispatchTable(block, (LootPoolEntryContainer.Builder<?>)
          applyExplosionCondition(block, (ConditionUserBuilder)LootItem.lootTableItem(Items.STRING))));
    add(Blocks.DEAD_BUSH, block -> createShearsDispatchTable(block, 
          applyExplosionDecay(block, (FunctionUserBuilder<LootPoolEntryContainer.Builder<?>>)LootItem.lootTableItem(Items.STICK).apply(SetItemCountFunction.setCount(UniformGenerator.between(0.0F, 2.0F))))));
    vanillaBlockLoot2 = this;
    add(Blocks.SHORT_DRY_GRASS, x$0 -> rec$.createShearsOrSilkTouchOnlyDrop(x$0));
    vanillaBlockLoot2 = this;
    add(Blocks.TALL_DRY_GRASS, x$0 -> rec$.createShearsOrSilkTouchOnlyDrop(x$0));
    vanillaBlockLoot2 = this;
    add(Blocks.BUSH, x$0 -> rec$.createShearsOrSilkTouchOnlyDrop(x$0));
    vanillaBlockLoot2 = this;
    add(Blocks.NETHER_SPROUTS, x$0 -> rec$.createShearsOnlyDrop(x$0));
    vanillaBlockLoot2 = this;
    add(Blocks.SEAGRASS, x$0 -> rec$.createShearsOnlyDrop(x$0));
    vanillaBlockLoot2 = this;
    add(Blocks.VINE, x$0 -> rec$.createShearsOnlyDrop(x$0));
    add(Blocks.GLOW_LICHEN, block -> createMultifaceBlockDrops(block, hasShears()));
    vanillaBlockLoot2 = this;
    add(Blocks.RESIN_CLUMP, x$0 -> rec$.createMultifaceBlockDrops(x$0));
    vanillaBlockLoot2 = this;
    add(Blocks.HANGING_ROOTS, x$0 -> rec$.createShearsOnlyDrop(x$0));
    vanillaBlockLoot2 = this;
    add(Blocks.SMALL_DRIPLEAF, x$0 -> rec$.createShearsOnlyDrop(x$0));
    vanillaBlockLoot2 = this;
    add(Blocks.MANGROVE_LEAVES, x$0 -> rec$.createMangroveLeavesDrops(x$0));
    add(Blocks.TALL_SEAGRASS, createDoublePlantShearsDrop(Blocks.SEAGRASS));
    add(Blocks.LARGE_FERN, block -> createDoublePlantWithSeedDrops(block, Blocks.FERN));
    add(Blocks.TALL_GRASS, block -> createDoublePlantWithSeedDrops(block, Blocks.SHORT_GRASS));
    add(Blocks.MELON_STEM, block -> createStemDrops(block, Items.MELON_SEEDS));
    add(Blocks.ATTACHED_MELON_STEM, block -> createAttachedStemDrops(block, Items.MELON_SEEDS));
    add(Blocks.PUMPKIN_STEM, block -> createStemDrops(block, Items.PUMPKIN_SEEDS));
    add(Blocks.ATTACHED_PUMPKIN_STEM, block -> createAttachedStemDrops(block, Items.PUMPKIN_SEEDS));
    add(Blocks.CHORUS_FLOWER, block -> LootTable.lootTable()
        .withPool(LootPool.lootPool()
          .setRolls(ConstantValue.exactly(1.0F))
          .add(applyExplosionCondition(block, (ConditionUserBuilder)LootItem.lootTableItem(block)).when(LootItemEntityPropertyCondition.entityPresent(LootContext.EntityTarget.THIS)))));
    vanillaBlockLoot2 = this;
    add(Blocks.FERN, x$0 -> rec$.createGrassDrops(x$0));
    vanillaBlockLoot2 = this;
    add(Blocks.SHORT_GRASS, x$0 -> rec$.createGrassDrops(x$0));
    add(Blocks.GLOWSTONE, block -> createSilkTouchDispatchTable(block, 
          applyExplosionDecay(block, LootItem.lootTableItem(Items.GLOWSTONE_DUST)
            .apply(SetItemCountFunction.setCount(UniformGenerator.between(2.0F, 4.0F)))
            .apply(ApplyBonusCount.addUniformBonusCount(enchantments.getOrThrow(Enchantments.FORTUNE)))
            .apply(LimitCount.limitCount(IntRange.range(1, 4))))));
    add(Blocks.MELON, block -> createSilkTouchDispatchTable(block, 
          applyExplosionDecay(block, LootItem.lootTableItem(Items.MELON_SLICE)
            .apply(SetItemCountFunction.setCount(UniformGenerator.between(3.0F, 7.0F)))
            .apply(ApplyBonusCount.addUniformBonusCount(enchantments.getOrThrow(Enchantments.FORTUNE)))
            .apply(LimitCount.limitCount(IntRange.upperBound(9))))));
    vanillaBlockLoot2 = this;
    add(Blocks.REDSTONE_ORE, x$0 -> rec$.createRedstoneOreDrops(x$0));
    vanillaBlockLoot2 = this;
    add(Blocks.DEEPSLATE_REDSTONE_ORE, x$0 -> rec$.createRedstoneOreDrops(x$0));
    add(Blocks.SEA_LANTERN, block -> createSilkTouchDispatchTable(block, 
          applyExplosionDecay(block, LootItem.lootTableItem(Items.PRISMARINE_CRYSTALS)
            .apply(SetItemCountFunction.setCount(UniformGenerator.between(2.0F, 3.0F)))
            .apply(ApplyBonusCount.addUniformBonusCount(enchantments.getOrThrow(Enchantments.FORTUNE)))
            .apply(LimitCount.limitCount(IntRange.range(1, 5))))));
    add(Blocks.CREAKING_HEART, block -> createSilkTouchDispatchTable(block, 
          applyExplosionDecay(block, LootItem.lootTableItem(Items.RESIN_CLUMP)
            .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 3.0F)))
            .apply(ApplyBonusCount.addUniformBonusCount(enchantments.getOrThrow(Enchantments.FORTUNE)))
            .apply(LimitCount.limitCount(IntRange.upperBound(9))))));
    add(Blocks.NETHER_WART, block -> LootTable.lootTable()
        .withPool(applyExplosionDecay(block, LootPool.lootPool()
            .setRolls(ConstantValue.exactly(1.0F))
            .add(LootItem.lootTableItem(Items.NETHER_WART)
              .apply((LootItemFunction.Builder)SetItemCountFunction.setCount(UniformGenerator.between(2.0F, 4.0F))
                .when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(block).setProperties(StatePropertiesPredicate.Builder.properties().hasProperty(NetherWartBlock.AGE, 3))))
              
              .apply((LootItemFunction.Builder)ApplyBonusCount.addUniformBonusCount(enchantments.getOrThrow(Enchantments.FORTUNE))
                .when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(block).setProperties(StatePropertiesPredicate.Builder.properties().hasProperty(NetherWartBlock.AGE, 3))))))));
    add(Blocks.SNOW, block -> LootTable.lootTable()
        .withPool(LootPool.lootPool()
          .when(LootItemEntityPropertyCondition.entityPresent(LootContext.EntityTarget.THIS))
          .add(
            AlternativesEntry.alternatives(
              AlternativesEntry.<Integer>alternatives(SnowLayerBlock.LAYERS.getPossibleValues(), layers -> 
                LootItem.lootTableItem(Items.SNOWBALL).when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(block).setProperties(StatePropertiesPredicate.Builder.properties().hasProperty(SnowLayerBlock.LAYERS, layers.intValue()))).apply(SetItemCountFunction.setCount(ConstantValue.exactly((float)layers))))
              .when(doesNotHaveSilkTouch()), 
              AlternativesEntry.alternatives(SnowLayerBlock.LAYERS.getPossibleValues(), layers -> (layers == 8) ? 
                LootItem.lootTableItem(Blocks.SNOW_BLOCK) : 
                LootItem.lootTableItem(Blocks.SNOW).apply(SetItemCountFunction.setCount(ConstantValue.exactly((float)layers))).when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(block).setProperties(StatePropertiesPredicate.Builder.properties().hasProperty(SnowLayerBlock.LAYERS, layers.intValue()))))))));
    add(Blocks.GRAVEL, block -> createSilkTouchDispatchTable(block, (LootPoolEntryContainer.Builder<?>)
          applyExplosionCondition(block, (ConditionUserBuilder<ConditionUserBuilder>)LootItem.lootTableItem(Items.FLINT)
            .when(BonusLevelTableCondition.bonusLevelFlatChance(enchantments.getOrThrow(Enchantments.FORTUNE), 0.1F, 0.14285715F, 0.25F, 1.0F))
            .otherwise(LootItem.lootTableItem(block)))));
    add(Blocks.CAMPFIRE, block -> createSilkTouchDispatchTable(block, 
          applyExplosionCondition(block, (ConditionUserBuilder<LootPoolEntryContainer.Builder<?>>)LootItem.lootTableItem(Items.CHARCOAL).apply(SetItemCountFunction.setCount(ConstantValue.exactly(2.0F))))));
    add(Blocks.GILDED_BLACKSTONE, block -> createSilkTouchDispatchTable(block, (LootPoolEntryContainer.Builder<?>)
          applyExplosionCondition(block, (ConditionUserBuilder<ConditionUserBuilder>)LootItem.lootTableItem(Items.GOLD_NUGGET).apply(SetItemCountFunction.setCount(UniformGenerator.between(2.0F, 5.0F)))
            .when(BonusLevelTableCondition.bonusLevelFlatChance(enchantments.getOrThrow(Enchantments.FORTUNE), 0.1F, 0.14285715F, 0.25F, 1.0F))
            .otherwise(LootItem.lootTableItem(block)))));
    add(Blocks.SOUL_CAMPFIRE, block -> createSilkTouchDispatchTable(block, 
          applyExplosionCondition(block, (ConditionUserBuilder<LootPoolEntryContainer.Builder<?>>)LootItem.lootTableItem(Items.SOUL_SOIL).apply(SetItemCountFunction.setCount(ConstantValue.exactly(1.0F))))));
    add(Blocks.AMETHYST_CLUSTER, block -> createSilkTouchDispatchTable(block, 
          LootItem.lootTableItem(Items.AMETHYST_SHARD)
          .apply(SetItemCountFunction.setCount(ConstantValue.exactly(4.0F)))
          .apply(ApplyBonusCount.addOreBonusCount(enchantments.getOrThrow(Enchantments.FORTUNE)))
          .when(MatchTool.toolMatches(ItemPredicate.Builder.item().of(items, ItemTags.CLUSTER_MAX_HARVESTABLES)))
          .otherwise(
            applyExplosionDecay(block, (FunctionUserBuilder<LootPoolEntryContainer.Builder<?>>)LootItem.lootTableItem(Items.AMETHYST_SHARD).apply(SetItemCountFunction.setCount(ConstantValue.exactly(2.0F)))))));
    dropWhenSilkTouch(Blocks.SMALL_AMETHYST_BUD);
    dropWhenSilkTouch(Blocks.MEDIUM_AMETHYST_BUD);
    dropWhenSilkTouch(Blocks.LARGE_AMETHYST_BUD);
    dropWhenSilkTouch(Blocks.GLASS);
    vanillaBlockLoot2 = this;
    Blocks.STAINED_GLASS.forEach(x$0 -> rec$.dropWhenSilkTouch(x$0));
    dropWhenSilkTouch(Blocks.GLASS_PANE);
    vanillaBlockLoot2 = this;
    Blocks.STAINED_GLASS_PANE.forEach(x$0 -> rec$.dropWhenSilkTouch(x$0));
    dropWhenSilkTouch(Blocks.ICE);
    dropWhenSilkTouch(Blocks.PACKED_ICE);
    dropWhenSilkTouch(Blocks.BLUE_ICE);
    dropWhenSilkTouch(Blocks.TURTLE_EGG);
    dropWhenSilkTouch(Blocks.MUSHROOM_STEM);
    dropWhenSilkTouch(Blocks.DEAD_TUBE_CORAL);
    dropWhenSilkTouch(Blocks.DEAD_BRAIN_CORAL);
    dropWhenSilkTouch(Blocks.DEAD_BUBBLE_CORAL);
    dropWhenSilkTouch(Blocks.DEAD_FIRE_CORAL);
    dropWhenSilkTouch(Blocks.DEAD_HORN_CORAL);
    dropWhenSilkTouch(Blocks.TUBE_CORAL);
    dropWhenSilkTouch(Blocks.BRAIN_CORAL);
    dropWhenSilkTouch(Blocks.BUBBLE_CORAL);
    dropWhenSilkTouch(Blocks.FIRE_CORAL);
    dropWhenSilkTouch(Blocks.HORN_CORAL);
    dropWhenSilkTouch(Blocks.DEAD_TUBE_CORAL_FAN);
    dropWhenSilkTouch(Blocks.DEAD_BRAIN_CORAL_FAN);
    dropWhenSilkTouch(Blocks.DEAD_BUBBLE_CORAL_FAN);
    dropWhenSilkTouch(Blocks.DEAD_FIRE_CORAL_FAN);
    dropWhenSilkTouch(Blocks.DEAD_HORN_CORAL_FAN);
    dropWhenSilkTouch(Blocks.TUBE_CORAL_FAN);
    dropWhenSilkTouch(Blocks.BRAIN_CORAL_FAN);
    dropWhenSilkTouch(Blocks.BUBBLE_CORAL_FAN);
    dropWhenSilkTouch(Blocks.FIRE_CORAL_FAN);
    dropWhenSilkTouch(Blocks.HORN_CORAL_FAN);
    otherWhenSilkTouch(Blocks.INFESTED_STONE, Blocks.STONE);
    otherWhenSilkTouch(Blocks.INFESTED_COBBLESTONE, Blocks.COBBLESTONE);
    otherWhenSilkTouch(Blocks.INFESTED_STONE_BRICKS, Blocks.STONE_BRICKS);
    otherWhenSilkTouch(Blocks.INFESTED_MOSSY_STONE_BRICKS, Blocks.MOSSY_STONE_BRICKS);
    otherWhenSilkTouch(Blocks.INFESTED_CRACKED_STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS);
    otherWhenSilkTouch(Blocks.INFESTED_CHISELED_STONE_BRICKS, Blocks.CHISELED_STONE_BRICKS);
    otherWhenSilkTouch(Blocks.INFESTED_DEEPSLATE, Blocks.DEEPSLATE);
    addNetherVinesDropTable(Blocks.WEEPING_VINES, Blocks.WEEPING_VINES_PLANT);
    addNetherVinesDropTable(Blocks.TWISTING_VINES, Blocks.TWISTING_VINES_PLANT);
    add(Blocks.CAKE, noDrop());
    add(Blocks.CANDLE_CAKE, createCandleCakeDrops(Blocks.CANDLE));
    ColorCollection.zipApply(Blocks.DYED_CANDLE_CAKE, Blocks.DYED_CANDLE, (cake, candle) -> add(cake, createCandleCakeDrops(candle)));
    add(Blocks.FROSTED_ICE, noDrop());
    add(Blocks.SPAWNER, noDrop());
    add(Blocks.TRIAL_SPAWNER, noDrop());
    add(Blocks.VAULT, noDrop());
    add(Blocks.FIRE, noDrop());
    add(Blocks.SOUL_FIRE, noDrop());
    add(Blocks.NETHER_PORTAL, noDrop());
    add(Blocks.BUDDING_AMETHYST, noDrop());
    add(Blocks.POWDER_SNOW, noDrop());
    add(Blocks.FROGSPAWN, noDrop());
    add(Blocks.REINFORCED_DEEPSLATE, noDrop());
    add(Blocks.SUSPICIOUS_SAND, noDrop());
    add(Blocks.SUSPICIOUS_GRAVEL, noDrop());
  }
  
  private LootTable.Builder createDecoratedPotTable(Block original) {
    return LootTable.lootTable()
      .withPool(LootPool.lootPool()
        .setRolls(ConstantValue.exactly(1.0F))
        .add(DynamicLoot.dynamicEntry(DecoratedPotBlock.SHERDS_DYNAMIC_DROP_ID)
          .when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(original).setProperties(StatePropertiesPredicate.Builder.properties().hasProperty(DecoratedPotBlock.CRACKED, true)))
          .otherwise((LootPoolEntryContainer.Builder<?>)LootItem.lootTableItem(original)
            .apply(CopyComponentsFunction.copyComponentsFromBlockEntity(LootContextParams.BLOCK_ENTITY)
              .include(DataComponents.POT_DECORATIONS)))));
  }
  
  private LootTable.Builder createPitcherCropLoot() {
    return applyExplosionDecay(Blocks.PITCHER_CROP, 
        LootTable.lootTable()
        .withPool(LootPool.lootPool()
          .add(AlternativesEntry.alternatives(PitcherCropBlock.AGE.getPossibleValues(), age -> {
                LootItemBlockStatePropertyCondition.Builder isLowerPart = LootItemBlockStatePropertyCondition.hasBlockStateProperties(Blocks.PITCHER_CROP).setProperties(StatePropertiesPredicate.Builder.properties()
                    .hasProperty(DoublePlantBlock.HALF, DoubleBlockHalf.LOWER));
                LootItemBlockStatePropertyCondition.Builder isAge = LootItemBlockStatePropertyCondition.hasBlockStateProperties(Blocks.PITCHER_CROP).setProperties(StatePropertiesPredicate.Builder.properties()
                    .hasProperty(PitcherCropBlock.AGE, age.intValue()));
                if (age == 4)
                  return LootItem.lootTableItem(Items.PITCHER_PLANT)
                    .when(isAge)
                    .when(isLowerPart)
                    .apply(SetItemCountFunction.setCount(ConstantValue.exactly(1.0F))); 
                return LootItem.lootTableItem(Items.PITCHER_POD)
                  .when(isAge)
                  .when(isLowerPart)
                  .apply(SetItemCountFunction.setCount(ConstantValue.exactly(1.0F)));
              }))));
  }
  
  private LootTable.Builder createMobSkullDrop(Block block) {
    return LootTable.lootTable()
      .withPool(applyExplosionCondition(block, LootPool.lootPool()
          .setRolls(ConstantValue.exactly(1.0F))
          .add((LootPoolEntryContainer.Builder<?>)LootItem.lootTableItem(block)
            .apply(CopyComponentsFunction.copyComponentsFromBlockEntity(LootContextParams.BLOCK_ENTITY)
              .include(DataComponents.CUSTOM_NAME)))));
  }
}
