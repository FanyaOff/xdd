package net.minecraft.data;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Collection;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiFunction;
import joptsimple.AbstractOptionSpec;
import joptsimple.ArgumentAcceptingOptionSpec;
import joptsimple.OptionParser;
import joptsimple.OptionSet;
import joptsimple.OptionSpec;
import joptsimple.OptionSpecBuilder;
import net.minecraft.SharedConstants;
import net.minecraft.SuppressForbidden;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.data.advancements.packs.VanillaAdvancementProvider;
import net.minecraft.data.loot.packs.TradeRebalanceLootTableProvider;
import net.minecraft.data.loot.packs.VanillaLootTableProvider;
import net.minecraft.data.metadata.PackMetadataGenerator;
import net.minecraft.data.registries.TradeRebalanceRegistries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.data.structures.NbtToSnbt;
import net.minecraft.data.structures.SnbtToNbt;
import net.minecraft.data.structures.StructureUpdater;
import net.minecraft.data.tags.TagsProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BannerPattern;
import net.minecraft.world.level.levelgen.structure.Structure;

public class Main {
  @SuppressForbidden(reason = "System.out needed before bootstrap")
  public static void main(String[] args) throws IOException {
    SharedConstants.tryDetectVersion();
    OptionParser parser = new OptionParser();
    AbstractOptionSpec abstractOptionSpec = parser.accepts("help", "Show the help menu").forHelp();
    OptionSpecBuilder optionSpecBuilder1 = parser.accepts("server", "Include server generators");
    OptionSpecBuilder optionSpecBuilder2 = parser.accepts("dev", "Include development tools");
    OptionSpecBuilder optionSpecBuilder3 = parser.accepts("reports", "Include data reports");
    parser.accepts("validate", "Validate inputs");
    OptionSpecBuilder optionSpecBuilder4 = parser.accepts("all", "Include all generators");
    ArgumentAcceptingOptionSpec argumentAcceptingOptionSpec1 = parser.accepts("output", "Output folder").withRequiredArg().defaultsTo("generated", new String[0]);
    ArgumentAcceptingOptionSpec argumentAcceptingOptionSpec2 = parser.accepts("input", "Input folder").withRequiredArg();
    OptionSet optionSet = parser.parse(args);
    if (optionSet.has((OptionSpec)abstractOptionSpec) || !optionSet.hasOptions()) {
      parser.printHelpOn(System.out);
      return;
    } 
    Path output = Paths.get((String)argumentAcceptingOptionSpec1.value(optionSet));
    boolean allOptions = optionSet.has((OptionSpec)optionSpecBuilder4);
    boolean server = (allOptions || optionSet.has((OptionSpec)optionSpecBuilder1));
    boolean dev = (allOptions || optionSet.has((OptionSpec)optionSpecBuilder2));
    boolean reports = (allOptions || optionSet.has((OptionSpec)optionSpecBuilder3));
    Collection<Path> input = optionSet.valuesOf((OptionSpec)argumentAcceptingOptionSpec2).stream().map(x$0 -> Paths.get(x$0)).toList();
    DataGenerator generator = new DataGenerator.Cached(output, SharedConstants.getCurrentVersion(), true);
    addServerDefinitionProviders(generator, server, reports);
    addServerConverters(generator, input, server, dev);
    generator.run();
    Util.shutdownExecutors();
  }
  
  private static <T extends DataProvider> DataProvider.Factory<T> bindRegistries(BiFunction<PackOutput, CompletableFuture<HolderLookup.Provider>, T> target, CompletableFuture<HolderLookup.Provider> registries) {
    return output -> target.apply(output, registries);
  }
  
  public static void addServerConverters(DataGenerator generator, Collection<Path> input, boolean server, boolean dev) {
    DataGenerator.PackGenerator commonVanillaPack = generator.getVanillaPack(server);
    commonVanillaPack.addProvider(o -> new SnbtToNbt(o, input).addFilter(new StructureUpdater()));
    DataGenerator.PackGenerator devVanillaPack = generator.getVanillaPack(dev);
    devVanillaPack.addProvider(o -> new NbtToSnbt(o, input));
  }
  
  public static void addServerDefinitionProviders(DataGenerator generator, boolean server, boolean reports) {
    CompletableFuture<HolderLookup.Provider> vanillaRegistries = CompletableFuture.supplyAsync(VanillaRegistries::createLookup, Util.backgroundExecutor());
    DataGenerator.PackGenerator serverVanillaPack = generator.getVanillaPack(server);
    serverVanillaPack.addProvider(bindRegistries(net.minecraft.data.registries.RegistriesDatapackGenerator::new, vanillaRegistries));
    serverVanillaPack.addProvider(bindRegistries(VanillaAdvancementProvider::create, vanillaRegistries));
    serverVanillaPack.addProvider(bindRegistries(VanillaLootTableProvider::create, vanillaRegistries));
    serverVanillaPack.addProvider(bindRegistries(net.minecraft.data.recipes.packs.VanillaRecipeProvider.Runner::new, vanillaRegistries));
    TagsProvider<Block> vanillaBlockTagsProvider = (TagsProvider<Block>)serverVanillaPack.addProvider(bindRegistries(net.minecraft.data.tags.VanillaBlockTagsProvider::new, vanillaRegistries));
    TagsProvider<Item> vanillaItemTagsProvider = (TagsProvider<Item>)serverVanillaPack.addProvider(bindRegistries(net.minecraft.data.tags.VanillaItemTagsProvider::new, vanillaRegistries));
    TagsProvider<Biome> vanillaBiomeTagsProvider = (TagsProvider<Biome>)serverVanillaPack.addProvider(bindRegistries(net.minecraft.data.tags.BiomeTagsProvider::new, vanillaRegistries));
    TagsProvider<BannerPattern> vanillaBannerPatternTagsProvider = (TagsProvider<BannerPattern>)serverVanillaPack.addProvider(bindRegistries(net.minecraft.data.tags.BannerPatternTagsProvider::new, vanillaRegistries));
    TagsProvider<Structure> vanillaStructureTagsProvider = (TagsProvider<Structure>)serverVanillaPack.addProvider(bindRegistries(net.minecraft.data.tags.StructureTagsProvider::new, vanillaRegistries));
    serverVanillaPack.addProvider(bindRegistries(net.minecraft.data.tags.DamageTypeTagsProvider::new, vanillaRegistries));
    serverVanillaPack.addProvider(bindRegistries(net.minecraft.data.tags.DialogTagsProvider::new, vanillaRegistries));
    serverVanillaPack.addProvider(bindRegistries(net.minecraft.data.tags.EntityTypeTagsProvider::new, vanillaRegistries));
    serverVanillaPack.addProvider(bindRegistries(net.minecraft.data.tags.FlatLevelGeneratorPresetTagsProvider::new, vanillaRegistries));
    serverVanillaPack.addProvider(bindRegistries(net.minecraft.data.tags.FluidTagsProvider::new, vanillaRegistries));
    serverVanillaPack.addProvider(bindRegistries(net.minecraft.data.tags.GameEventTagsProvider::new, vanillaRegistries));
    serverVanillaPack.addProvider(bindRegistries(net.minecraft.data.tags.InstrumentTagsProvider::new, vanillaRegistries));
    serverVanillaPack.addProvider(bindRegistries(net.minecraft.data.tags.PaintingVariantTagsProvider::new, vanillaRegistries));
    serverVanillaPack.addProvider(bindRegistries(net.minecraft.data.tags.PoiTypeTagsProvider::new, vanillaRegistries));
    serverVanillaPack.addProvider(bindRegistries(net.minecraft.data.tags.WorldPresetTagsProvider::new, vanillaRegistries));
    serverVanillaPack.addProvider(bindRegistries(net.minecraft.data.tags.VanillaEnchantmentTagsProvider::new, vanillaRegistries));
    serverVanillaPack.addProvider(bindRegistries(net.minecraft.data.tags.TimelineTagsProvider::new, vanillaRegistries));
    serverVanillaPack.addProvider(bindRegistries(net.minecraft.data.tags.PotionTagsProvider::new, vanillaRegistries));
    serverVanillaPack.addProvider(bindRegistries(net.minecraft.data.tags.VillagerTradesTagsProvider::new, vanillaRegistries));
    serverVanillaPack.addProvider(bindRegistries(net.minecraft.data.tags.FeatureTagsProvider::new, vanillaRegistries));
    DataGenerator.PackGenerator reportsVanillaPack = generator.getVanillaPack(reports);
    reportsVanillaPack.addProvider(bindRegistries(net.minecraft.data.info.BiomeParametersDumpReport::new, vanillaRegistries));
    reportsVanillaPack.addProvider(bindRegistries(net.minecraft.data.info.RegistryComponentsReport::new, vanillaRegistries));
    reportsVanillaPack.addProvider(bindRegistries(net.minecraft.data.info.BlockListReport::new, vanillaRegistries));
    reportsVanillaPack.addProvider(bindRegistries(net.minecraft.data.info.CommandsReport::new, vanillaRegistries));
    reportsVanillaPack.addProvider(net.minecraft.data.info.RegistryDumpReport::new);
    reportsVanillaPack.addProvider(net.minecraft.data.info.PacketReport::new);
    reportsVanillaPack.addProvider(net.minecraft.data.info.DatapackStructureReport::new);
    reportsVanillaPack.addProvider(net.minecraft.server.jsonrpc.dataprovider.JsonRpcApiSchema::new);
    CompletableFuture<RegistrySetBuilder.PatchedRegistries> tradeRebalanceRegistries = TradeRebalanceRegistries.createLookup(vanillaRegistries);
    CompletableFuture<HolderLookup.Provider> patchedRegistrySet = tradeRebalanceRegistries.thenApply(RegistrySetBuilder.PatchedRegistries::patches);
    DataGenerator.PackGenerator tradeRebalancePack = generator.getBuiltinDatapack(server, "trade_rebalance");
    tradeRebalancePack.addProvider(bindRegistries(net.minecraft.data.registries.RegistriesDatapackGenerator::new, patchedRegistrySet));
    tradeRebalancePack.addProvider(o -> PackMetadataGenerator.forFeaturePack(o, Component.translatable("dataPack.trade_rebalance.description"), FeatureFlagSet.of(FeatureFlags.TRADE_REBALANCE)));
    CompletableFuture<HolderLookup.Provider> patchedRegistries = tradeRebalanceRegistries.thenApply(RegistrySetBuilder.PatchedRegistries::full);
    tradeRebalancePack.addProvider(bindRegistries(TradeRebalanceLootTableProvider::create, patchedRegistries));
    tradeRebalancePack.addProvider(bindRegistries(net.minecraft.data.tags.TradeRebalanceEnchantmentTagsProvider::new, patchedRegistries));
    tradeRebalancePack.addProvider(bindRegistries(net.minecraft.data.tags.TradeRebalanceTradeTagsProvider::new, patchedRegistries));
    DataGenerator.PackGenerator redstoneChangesPack = generator.getBuiltinDatapack(server, "redstone_experiments");
    redstoneChangesPack.addProvider(o -> PackMetadataGenerator.forFeaturePack(o, Component.translatable("dataPack.redstone_experiments.description"), FeatureFlagSet.of(FeatureFlags.REDSTONE_EXPERIMENTS)));
    DataGenerator.PackGenerator minecartImprovementsPack = generator.getBuiltinDatapack(server, "minecart_improvements");
    minecartImprovementsPack.addProvider(o -> PackMetadataGenerator.forFeaturePack(o, Component.translatable("dataPack.minecart_improvements.description"), FeatureFlagSet.of(FeatureFlags.MINECART_IMPROVEMENTS)));
  }
}
