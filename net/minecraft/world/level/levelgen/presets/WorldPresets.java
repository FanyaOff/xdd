package net.minecraft.world.level.levelgen.presets;

import java.util.Map;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.FixedBiomeSource;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterList;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterLists;
import net.minecraft.world.level.biome.TheEndBiomeSource;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.DebugLevelSource;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.WorldDimensions;
import net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.structure.StructureSet;

public class WorldPresets {
  public static final ResourceKey<WorldPreset> NORMAL = register("normal");
  
  public static final ResourceKey<WorldPreset> FLAT = register("flat");
  
  public static final ResourceKey<WorldPreset> LARGE_BIOMES = register("large_biomes");
  
  public static final ResourceKey<WorldPreset> AMPLIFIED = register("amplified");
  
  public static final ResourceKey<WorldPreset> SINGLE_BIOME_SURFACE = register("single_biome_surface");
  
  public static final ResourceKey<WorldPreset> DEBUG = register("debug_all_block_states");
  
  private static class Bootstrap {
    private final BootstrapContext<WorldPreset> context;
    
    private final HolderGetter<NoiseGeneratorSettings> noiseSettings;
    
    private final HolderGetter<Biome> biomes;
    
    private final HolderGetter<PlacedFeature> placedFeatures;
    
    private final HolderGetter<StructureSet> structureSets;
    
    private final HolderGetter<MultiNoiseBiomeSourceParameterList> multiNoiseBiomeSourceParameterLists;
    
    private final Holder<DimensionType> overworldDimensionType;
    
    private final LevelStem netherStem;
    
    private final LevelStem endStem;
    
    private Bootstrap(BootstrapContext<WorldPreset> context) {
      this.context = context;
      HolderGetter<DimensionType> dimensionTypes = context.lookup(Registries.DIMENSION_TYPE);
      this.noiseSettings = context.lookup(Registries.NOISE_SETTINGS);
      this.biomes = context.lookup(Registries.BIOME);
      this.placedFeatures = context.lookup(Registries.PLACED_FEATURE);
      this.structureSets = context.lookup(Registries.STRUCTURE_SET);
      this.multiNoiseBiomeSourceParameterLists = context.lookup(Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST);
      this.overworldDimensionType = dimensionTypes.getOrThrow(BuiltinDimensionTypes.OVERWORLD);
      Holder<DimensionType> netherDimensionType = dimensionTypes.getOrThrow(BuiltinDimensionTypes.NETHER);
      Holder<NoiseGeneratorSettings> netherNoiseSettings = this.noiseSettings.getOrThrow(NoiseGeneratorSettings.NETHER);
      Holder.Reference<MultiNoiseBiomeSourceParameterList> netherBiomePreset = this.multiNoiseBiomeSourceParameterLists.getOrThrow(MultiNoiseBiomeSourceParameterLists.NETHER);
      this.netherStem = new LevelStem(netherDimensionType, new NoiseBasedChunkGenerator(MultiNoiseBiomeSource.createFromPreset(netherBiomePreset), netherNoiseSettings));
      Holder<DimensionType> endDimensionType = dimensionTypes.getOrThrow(BuiltinDimensionTypes.END);
      Holder<NoiseGeneratorSettings> endNoiseSettings = this.noiseSettings.getOrThrow(NoiseGeneratorSettings.END);
      this.endStem = new LevelStem(endDimensionType, new NoiseBasedChunkGenerator(TheEndBiomeSource.create(this.biomes), endNoiseSettings));
    }
    
    private LevelStem makeOverworld(ChunkGenerator generator) {
      return new LevelStem(this.overworldDimensionType, generator);
    }
    
    private LevelStem makeNoiseBasedOverworld(BiomeSource overworldBiomeSource, Holder<NoiseGeneratorSettings> noiseSettings) {
      return makeOverworld(new NoiseBasedChunkGenerator(overworldBiomeSource, noiseSettings));
    }
    
    private WorldPreset createPresetWithCustomOverworld(LevelStem overworldStem) {
      return new WorldPreset(
          Map.of(LevelStem.OVERWORLD, overworldStem, LevelStem.NETHER, this.netherStem, LevelStem.END, this.endStem));
    }
    
    private void registerCustomOverworldPreset(ResourceKey<WorldPreset> debug, LevelStem overworld) {
      this.context.register(debug, createPresetWithCustomOverworld(overworld));
    }
    
    private void registerOverworlds(BiomeSource biomeSource) {
      Holder<NoiseGeneratorSettings> overworldNoiseSettings = this.noiseSettings.getOrThrow(NoiseGeneratorSettings.OVERWORLD);
      registerCustomOverworldPreset(WorldPresets.NORMAL, makeNoiseBasedOverworld(biomeSource, overworldNoiseSettings));
      Holder<NoiseGeneratorSettings> largeBiomesNoiseSettings = this.noiseSettings.getOrThrow(NoiseGeneratorSettings.LARGE_BIOMES);
      registerCustomOverworldPreset(WorldPresets.LARGE_BIOMES, makeNoiseBasedOverworld(biomeSource, largeBiomesNoiseSettings));
      Holder<NoiseGeneratorSettings> amplifiedNoiseSettings = this.noiseSettings.getOrThrow(NoiseGeneratorSettings.AMPLIFIED);
      registerCustomOverworldPreset(WorldPresets.AMPLIFIED, makeNoiseBasedOverworld(biomeSource, amplifiedNoiseSettings));
    }
    
    public void bootstrap() {
      Holder.Reference<MultiNoiseBiomeSourceParameterList> overworldPreset = this.multiNoiseBiomeSourceParameterLists.getOrThrow(MultiNoiseBiomeSourceParameterLists.OVERWORLD);
      registerOverworlds(MultiNoiseBiomeSource.createFromPreset(overworldPreset));
      Holder<NoiseGeneratorSettings> overworldNoiseSettings = this.noiseSettings.getOrThrow(NoiseGeneratorSettings.OVERWORLD);
      Holder.Reference<Biome> plains = this.biomes.getOrThrow(Biomes.PLAINS);
      registerCustomOverworldPreset(WorldPresets.SINGLE_BIOME_SURFACE, makeNoiseBasedOverworld(new FixedBiomeSource(plains), overworldNoiseSettings));
      registerCustomOverworldPreset(WorldPresets.FLAT, makeOverworld(new FlatLevelSource(FlatLevelGeneratorSettings.getDefault(this.biomes, this.structureSets, this.placedFeatures))));
      registerCustomOverworldPreset(WorldPresets.DEBUG, makeOverworld(new DebugLevelSource(plains)));
    }
  }
  
  public static void bootstrap(BootstrapContext<WorldPreset> context) {
    new Bootstrap(context).bootstrap();
  }
  
  private static ResourceKey<WorldPreset> register(String name) {
    return ResourceKey.create(Registries.WORLD_PRESET, Identifier.withDefaultNamespace(name));
  }
  
  public static Optional<ResourceKey<WorldPreset>> fromSettings(WorldDimensions dimensions) {
    return dimensions.get(LevelStem.OVERWORLD).flatMap(levelStem -> {
          assert false : "Decompilation failed at line #137 -> offsets [0]";
          assert false : "Decompilation failed at line #138 -> offsets [44]";
          assert false : "Decompilation failed at line #139 -> offsets [58]";
          assert false : "Decompilation failed at line #142 -> offsets [73, 91]";
          assert false : "Decompilation failed at line #143 -> offsets [88]";
        });
  }
  
  public static WorldDimensions createNormalWorldDimensions(HolderLookup.Provider registries) {
    return registries.<WorldPreset>lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(NORMAL).value().createWorldDimensions();
  }
  
  public static LevelStem getNormalOverworld(HolderLookup.Provider registries) {
    return registries.<WorldPreset>lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(NORMAL).value().overworld().orElseThrow();
  }
  
  public static WorldDimensions createFlatWorldDimensions(HolderLookup.Provider registries) {
    return registries.<WorldPreset>lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(FLAT).value().createWorldDimensions();
  }
}
