package net.minecraft.data.registries;

import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.Carvers;
import net.minecraft.data.worldgen.DimensionTypes;
import net.minecraft.data.worldgen.NoiseData;
import net.minecraft.data.worldgen.Pools;
import net.minecraft.data.worldgen.ProcessorLists;
import net.minecraft.data.worldgen.StructureSets;
import net.minecraft.data.worldgen.Structures;
import net.minecraft.data.worldgen.biome.BiomeData;
import net.minecraft.data.worldgen.features.FeatureUtils;
import net.minecraft.data.worldgen.placement.PlacementUtils;
import net.minecraft.gametest.framework.GameTestEnvironments;
import net.minecraft.gametest.framework.GameTestInstance;
import net.minecraft.gametest.framework.GameTestInstances;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.network.chat.ChatType;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.dialog.Dialog;
import net.minecraft.server.dialog.Dialogs;
import net.minecraft.util.Util;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.clock.WorldClocks;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.SulfurCubeArchetype;
import net.minecraft.world.entity.SulfurCubeArchetypes;
import net.minecraft.world.entity.animal.chicken.ChickenSoundVariant;
import net.minecraft.world.entity.animal.chicken.ChickenSoundVariants;
import net.minecraft.world.entity.animal.chicken.ChickenVariant;
import net.minecraft.world.entity.animal.chicken.ChickenVariants;
import net.minecraft.world.entity.animal.cow.CowSoundVariant;
import net.minecraft.world.entity.animal.cow.CowSoundVariants;
import net.minecraft.world.entity.animal.cow.CowVariant;
import net.minecraft.world.entity.animal.cow.CowVariants;
import net.minecraft.world.entity.animal.feline.CatSoundVariant;
import net.minecraft.world.entity.animal.feline.CatSoundVariants;
import net.minecraft.world.entity.animal.feline.CatVariant;
import net.minecraft.world.entity.animal.feline.CatVariants;
import net.minecraft.world.entity.animal.frog.FrogVariant;
import net.minecraft.world.entity.animal.frog.FrogVariants;
import net.minecraft.world.entity.animal.nautilus.ZombieNautilusVariant;
import net.minecraft.world.entity.animal.nautilus.ZombieNautilusVariants;
import net.minecraft.world.entity.animal.pig.PigSoundVariant;
import net.minecraft.world.entity.animal.pig.PigSoundVariants;
import net.minecraft.world.entity.animal.pig.PigVariant;
import net.minecraft.world.entity.animal.pig.PigVariants;
import net.minecraft.world.entity.animal.wolf.WolfSoundVariant;
import net.minecraft.world.entity.animal.wolf.WolfSoundVariants;
import net.minecraft.world.entity.animal.wolf.WolfVariant;
import net.minecraft.world.entity.animal.wolf.WolfVariants;
import net.minecraft.world.entity.decoration.painting.PaintingVariant;
import net.minecraft.world.entity.decoration.painting.PaintingVariants;
import net.minecraft.world.item.Instrument;
import net.minecraft.world.item.Instruments;
import net.minecraft.world.item.JukeboxSong;
import net.minecraft.world.item.JukeboxSongs;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.providers.EnchantmentProvider;
import net.minecraft.world.item.enchantment.providers.VanillaEnchantmentProviders;
import net.minecraft.world.item.equipment.trim.TrimMaterial;
import net.minecraft.world.item.equipment.trim.TrimMaterials;
import net.minecraft.world.item.equipment.trim.TrimPattern;
import net.minecraft.world.item.equipment.trim.TrimPatterns;
import net.minecraft.world.item.trading.TradeSets;
import net.minecraft.world.item.trading.VillagerTrade;
import net.minecraft.world.item.trading.VillagerTrades;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterList;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterLists;
import net.minecraft.world.level.block.entity.BannerPattern;
import net.minecraft.world.level.block.entity.BannerPatterns;
import net.minecraft.world.level.block.entity.trialspawner.TrialSpawnerConfig;
import net.minecraft.world.level.block.entity.trialspawner.TrialSpawnerConfigs;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.NoiseRouterData;
import net.minecraft.world.level.levelgen.carver.ConfiguredWorldCarver;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorPreset;
import net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorPresets;
import net.minecraft.world.level.levelgen.placement.BiomeFilter;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorList;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import net.minecraft.world.timeline.Timeline;
import net.minecraft.world.timeline.Timelines;

public class VanillaRegistries {
  private static final RegistrySetBuilder BUILDER = new RegistrySetBuilder()
    .<DimensionType>add(Registries.DIMENSION_TYPE, DimensionTypes::bootstrap)
    .<ConfiguredWorldCarver<?>>add(Registries.CONFIGURED_CARVER, Carvers::bootstrap)
    .<ConfiguredFeature<?, ?>>add(Registries.CONFIGURED_FEATURE, FeatureUtils::bootstrap)
    .<PlacedFeature>add(Registries.PLACED_FEATURE, PlacementUtils::bootstrap)
    .<Structure>add(Registries.STRUCTURE, Structures::bootstrap)
    .<StructureSet>add(Registries.STRUCTURE_SET, StructureSets::bootstrap)
    .<StructureProcessorList>add(Registries.PROCESSOR_LIST, ProcessorLists::bootstrap)
    .<StructureTemplatePool>add(Registries.TEMPLATE_POOL, Pools::bootstrap)
    .<Biome>add(Registries.BIOME, BiomeData::bootstrap)
    .<MultiNoiseBiomeSourceParameterList>add(Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST, MultiNoiseBiomeSourceParameterLists::bootstrap)
    .<NormalNoise.NoiseParameters>add(Registries.NOISE, NoiseData::bootstrap)
    .<DensityFunction>add(Registries.DENSITY_FUNCTION, NoiseRouterData::bootstrap)
    .<NoiseGeneratorSettings>add(Registries.NOISE_SETTINGS, NoiseGeneratorSettings::bootstrap)
    .<WorldPreset>add(Registries.WORLD_PRESET, WorldPresets::bootstrap)
    .<FlatLevelGeneratorPreset>add(Registries.FLAT_LEVEL_GENERATOR_PRESET, FlatLevelGeneratorPresets::bootstrap)
    .<ChatType>add(Registries.CHAT_TYPE, ChatType::bootstrap)
    .<TrimPattern>add(Registries.TRIM_PATTERN, TrimPatterns::bootstrap)
    .<TrimMaterial>add(Registries.TRIM_MATERIAL, TrimMaterials::bootstrap)
    .<TrialSpawnerConfig>add(Registries.TRIAL_SPAWNER_CONFIG, TrialSpawnerConfigs::bootstrap)
    .<WolfVariant>add(Registries.WOLF_VARIANT, WolfVariants::bootstrap)
    .<WolfSoundVariant>add(Registries.WOLF_SOUND_VARIANT, WolfSoundVariants::bootstrap)
    .<PaintingVariant>add(Registries.PAINTING_VARIANT, PaintingVariants::bootstrap)
    .<DamageType>add(Registries.DAMAGE_TYPE, DamageTypes::bootstrap)
    .<BannerPattern>add(Registries.BANNER_PATTERN, BannerPatterns::bootstrap)
    .<Enchantment>add(Registries.ENCHANTMENT, Enchantments::bootstrap)
    .<EnchantmentProvider>add(Registries.ENCHANTMENT_PROVIDER, VanillaEnchantmentProviders::bootstrap)
    .<JukeboxSong>add(Registries.JUKEBOX_SONG, JukeboxSongs::bootstrap)
    .<Instrument>add(Registries.INSTRUMENT, Instruments::bootstrap)
    .<PigVariant>add(Registries.PIG_VARIANT, PigVariants::bootstrap)
    .<PigSoundVariant>add(Registries.PIG_SOUND_VARIANT, PigSoundVariants::bootstrap)
    .<CowVariant>add(Registries.COW_VARIANT, CowVariants::bootstrap)
    .<CowSoundVariant>add(Registries.COW_SOUND_VARIANT, CowSoundVariants::bootstrap)
    .<ChickenVariant>add(Registries.CHICKEN_VARIANT, ChickenVariants::bootstrap)
    .<ChickenSoundVariant>add(Registries.CHICKEN_SOUND_VARIANT, ChickenSoundVariants::bootstrap)
    .<ZombieNautilusVariant>add(Registries.ZOMBIE_NAUTILUS_VARIANT, ZombieNautilusVariants::bootstrap)
    .<SulfurCubeArchetype>add(Registries.SULFUR_CUBE_ARCHETYPE, SulfurCubeArchetypes::bootstrap)
    .<TestEnvironmentDefinition<?>>add(Registries.TEST_ENVIRONMENT, GameTestEnvironments::bootstrap)
    .<GameTestInstance>add(Registries.TEST_INSTANCE, GameTestInstances::bootstrap)
    .<FrogVariant>add(Registries.FROG_VARIANT, FrogVariants::bootstrap)
    .<CatVariant>add(Registries.CAT_VARIANT, CatVariants::bootstrap)
    .<CatSoundVariant>add(Registries.CAT_SOUND_VARIANT, CatSoundVariants::bootstrap)
    .<Dialog>add(Registries.DIALOG, Dialogs::bootstrap)
    .<WorldClock>add(Registries.WORLD_CLOCK, WorldClocks::bootstrap)
    .<Timeline>add(Registries.TIMELINE, Timelines::bootstrap)
    .<VillagerTrade>add(Registries.VILLAGER_TRADE, VillagerTrades::bootstrap)
    .add(Registries.TRADE_SET, TradeSets::bootstrap);
  
  private static void validateThatAllBiomeFeaturesHaveBiomeFilter(HolderLookup.Provider provider) {
    validateThatAllBiomeFeaturesHaveBiomeFilter(provider.lookupOrThrow(Registries.PLACED_FEATURE), provider.lookupOrThrow(Registries.BIOME));
  }
  
  public static void validateThatAllBiomeFeaturesHaveBiomeFilter(HolderGetter<PlacedFeature> placedFeatures, HolderLookup<Biome> biomes) {
    biomes.listElements().forEach(biome -> {
          Identifier biomeKey = biome.key().identifier();
          List<HolderSet<PlacedFeature>> biomeFeatures = biome.value().getGenerationSettings().features();
          biomeFeatures.stream().flatMap(HolderSet::stream).forEach(feature -> 
              feature.unwrap()
              .ifLeft(key -> {
                  Holder.Reference<PlacedFeature> value = placedFeatures.getOrThrow(key);
                  if (!validatePlacedFeature(value.value()))
                    Util.logAndPauseIfInIde("Placed feature " + String.valueOf(key.identifier()) + " in biome " + String.valueOf(biomeKey) + " is missing BiomeFilter.biome()"); 
                }).ifRight(value -> {
                  if (!validatePlacedFeature(value))
                    Util.logAndPauseIfInIde("Placed inline feature in biome " + String.valueOf(biome) + " is missing BiomeFilter.biome()"); 
                }));
        });
  }
  
  private static boolean validatePlacedFeature(PlacedFeature value) {
    return value.placement().contains(BiomeFilter.biome());
  }
  
  public static HolderLookup.Provider createLookup() {
    RegistryAccess.Frozen staticRegistries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    HolderLookup.Provider newRegistries = BUILDER.build(staticRegistries);
    validateThatAllBiomeFeaturesHaveBiomeFilter(newRegistries);
    return newRegistries;
  }
}
