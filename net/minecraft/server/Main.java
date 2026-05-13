package net.minecraft.server;

import com.mojang.authlib.yggdrasil.YggdrasilAuthenticationService;
import com.mojang.datafixers.DataFixer;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.Lifecycle;
import java.awt.GraphicsEnvironment;
import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.BooleanSupplier;
import joptsimple.AbstractOptionSpec;
import joptsimple.ArgumentAcceptingOptionSpec;
import joptsimple.NonOptionArgumentSpec;
import joptsimple.OptionParser;
import joptsimple.OptionSet;
import joptsimple.OptionSpec;
import joptsimple.OptionSpecBuilder;
import joptsimple.util.PathConverter;
import net.minecraft.CrashReport;
import net.minecraft.DefaultUncaughtExceptionHandler;
import net.minecraft.SharedConstants;
import net.minecraft.SuppressForbidden;
import net.minecraft.commands.Commands;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.dedicated.DedicatedServer;
import net.minecraft.server.dedicated.DedicatedServerProperties;
import net.minecraft.server.dedicated.DedicatedServerSettings;
import net.minecraft.server.jsonrpc.JsonRpc;
import net.minecraft.server.jsonrpc.ManagementServer;
import net.minecraft.server.notifications.NotificationManager;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.server.packs.repository.ServerPacksSource;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.util.profiling.jfr.Environment;
import net.minecraft.util.profiling.jfr.JvmProfiler;
import net.minecraft.util.worldupdate.UpgradeProgress;
import net.minecraft.util.worldupdate.WorldUpgrader;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.chunk.storage.RegionFileVersion;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.WorldDimensions;
import net.minecraft.world.level.levelgen.WorldGenSettings;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.LevelDataAndDimensions;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.storage.LevelSummary;
import net.minecraft.world.level.storage.PrimaryLevelData;
import net.minecraft.world.level.storage.WorldData;
import org.slf4j.Logger;

public class Main {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  @SuppressForbidden(reason = "System.out needed before bootstrap")
  public static void main(String[] args) {
    SharedConstants.tryDetectVersion();
    OptionParser parser = new OptionParser();
    OptionSpecBuilder optionSpecBuilder1 = parser.accepts("nogui");
    OptionSpecBuilder optionSpecBuilder2 = parser.accepts("initSettings", "Initializes 'server.properties' and 'eula.txt', then quits");
    OptionSpecBuilder optionSpecBuilder3 = parser.accepts("demo");
    OptionSpecBuilder optionSpecBuilder4 = parser.accepts("bonusChest");
    OptionSpecBuilder optionSpecBuilder5 = parser.accepts("forceUpgrade");
    OptionSpecBuilder optionSpecBuilder6 = parser.accepts("eraseCache");
    OptionSpecBuilder optionSpecBuilder7 = parser.accepts("recreateRegionFiles");
    OptionSpecBuilder optionSpecBuilder8 = parser.accepts("safeMode", "Loads level with vanilla datapack only");
    AbstractOptionSpec abstractOptionSpec = parser.accepts("help").forHelp();
    ArgumentAcceptingOptionSpec argumentAcceptingOptionSpec1 = parser.accepts("universe").withRequiredArg().defaultsTo(".", new String[0]);
    ArgumentAcceptingOptionSpec argumentAcceptingOptionSpec2 = parser.accepts("world").withRequiredArg();
    ArgumentAcceptingOptionSpec argumentAcceptingOptionSpec3 = parser.accepts("port").withRequiredArg().ofType(Integer.class).defaultsTo(Integer.valueOf(-1), new Integer[0]);
    ArgumentAcceptingOptionSpec argumentAcceptingOptionSpec4 = parser.accepts("serverId").withRequiredArg();
    OptionSpecBuilder optionSpecBuilder9 = parser.accepts("jfrProfile");
    ArgumentAcceptingOptionSpec argumentAcceptingOptionSpec5 = parser.accepts("pidFile").withRequiredArg().withValuesConvertedBy(new PathConverter(new joptsimple.util.PathProperties[0]));
    NonOptionArgumentSpec nonOptionArgumentSpec = parser.nonOptions();
    try {
      Dynamic<?> levelDataTag;
      WorldStem worldStem;
      OptionSet options = parser.parse(args);
      if (options.has((OptionSpec)abstractOptionSpec)) {
        parser.printHelpOn(System.err);
        return;
      } 
      Path pidFilePath = (Path)options.valueOf((OptionSpec)argumentAcceptingOptionSpec5);
      if (pidFilePath != null)
        writePidFile(pidFilePath); 
      CrashReport.preload();
      if (options.has((OptionSpec)optionSpecBuilder9))
        JvmProfiler.INSTANCE.start(Environment.SERVER); 
      Bootstrap.bootStrap();
      Bootstrap.validate();
      Util.startTimerHackThread();
      Path settingsFile = Paths.get("server.properties");
      DedicatedServerSettings settings = new DedicatedServerSettings(settingsFile);
      settings.forceSave();
      RegionFileVersion.configure((settings.getProperties()).regionFileComression);
      Path eulaFile = Paths.get("eula.txt");
      Eula eula = new Eula(eulaFile);
      if (options.has((OptionSpec)optionSpecBuilder2)) {
        LOGGER.info("Initialized '{}' and '{}'", settingsFile.toAbsolutePath(), eulaFile.toAbsolutePath());
        return;
      } 
      if (!eula.hasAgreedToEULA()) {
        LOGGER.info("You need to agree to the EULA in order to run the server. Go to eula.txt for more info.");
        return;
      } 
      File universePath = new File((String)options.valueOf((OptionSpec)argumentAcceptingOptionSpec1));
      Services services = Services.create(new YggdrasilAuthenticationService(Proxy.NO_PROXY), universePath);
      NotificationManager notificationManager = new NotificationManager();
      ManagementServer jsonRpcServer = JsonRpc.create(settings, notificationManager);
      String levelName = Optional.<String>ofNullable((String)options.valueOf((OptionSpec)argumentAcceptingOptionSpec2)).orElse((settings.getProperties()).levelName);
      LevelStorageSource levelStorageSource = LevelStorageSource.createDefault(universePath.toPath());
      LevelStorageSource.LevelStorageAccess access = levelStorageSource.validateAndCreateAccess(levelName);
      if (access.hasWorldData()) {
        Dynamic<?> levelDataUnfixed;
        try {
          levelDataUnfixed = access.getUnfixedDataTagWithFallback();
        } catch (IOException|net.minecraft.nbt.NbtException|net.minecraft.nbt.ReportedNbtException ex) {
          LOGGER.error("Failed to load world data. World files may be corrupted. Shutting down.", (Throwable)ex);
          return;
        } 
        LevelSummary summary = access.fixAndGetSummaryFromTag(levelDataUnfixed);
        if (summary.requiresManualConversion()) {
          LOGGER.info("This world must be opened in an older version (like 1.6.4) to be safely converted");
          return;
        } 
        if (!summary.isCompatible()) {
          LOGGER.info("This world was created by an incompatible version.");
          return;
        } 
        levelDataTag = DataFixers.getFileFixer().fix(access, levelDataUnfixed, new UpgradeProgress());
      } else {
        levelDataTag = null;
      } 
      boolean safeModeEnabled = options.has((OptionSpec)optionSpecBuilder8);
      if (safeModeEnabled)
        LOGGER.warn("Safe mode active, only vanilla datapack will be loaded"); 
      PackRepository packRepository = ServerPacksSource.createPackRepository(access);
      try {
        WorldLoader.InitConfig worldLoadConfig = loadOrCreateConfig(settings.getProperties(), levelDataTag, safeModeEnabled, packRepository);
        worldStem = Util.blockUntilDone(executor -> WorldLoader.load(worldLoadConfig, context -> {
                Registry<LevelStem> datapackDimensions = context.datapackDimensions().lookupOrThrow(Registries.LEVEL_STEM);
                if (levelDataTag != null) {
                  LevelDataAndDimensions worldData = LevelStorageSource.getLevelDataAndDimensions(access, levelDataTag, context.dataConfiguration(), datapackDimensions, context.datapackWorldgen());
                  return new WorldLoader.DataLoadOutput<>(worldData.worldDataAndGenSettings(), worldData.dimensions().dimensionsRegistryAccess());
                } 
                LOGGER.info("No existing world data, creating new world");
                return createNewWorldData(settings, context, datapackDimensions, options.has(demo), options.has(bonusChest));
              }, WorldStem::new, Util.backgroundExecutor(), executor)).get();
      } catch (Exception e) {
        LOGGER.warn("Failed to load datapacks, can't proceed with server load. You can either fix your datapacks or reset to vanilla with --safeMode", (Throwable)e);
        return;
      } 
      RegistryAccess.Frozen registryHolder = worldStem.registries().compositeAccess();
      WorldData data = worldStem.worldDataAndGenSettings().data();
      boolean recreateRegionFilesValue = options.has((OptionSpec)optionSpecBuilder7);
      if (options.has((OptionSpec)optionSpecBuilder5) || recreateRegionFilesValue)
        forceUpgrade(access, DataFixers.getDataFixer(), options.has((OptionSpec)optionSpecBuilder6), () -> true, registryHolder, recreateRegionFilesValue); 
      access.saveDataTag(data);
      final DedicatedServer dedicatedServer = MinecraftServer.spin(thread -> {
            DedicatedServer server = new DedicatedServer(thread, access, packRepository, worldStem, Optional.empty(), settings, DataFixers.getDataFixer(), services, jsonRpcServer, notificationManager);
            notificationManager.setServer(server);
            server.setPort(((Integer)options.valueOf(port)).intValue());
            server.setDemo(options.has(demo));
            server.setId((String)options.valueOf(serverId));
            boolean gui = (!options.has(nogui) && !options.valuesOf(nonOptions).contains("nogui"));
            if (gui && !GraphicsEnvironment.isHeadless())
              server.showGui(); 
            return server;
          });
      Thread shutdownThread = new Thread("Server Shutdown Thread") {
          public void run() {
            dedicatedServer.halt(true);
          }
        };
      shutdownThread.setUncaughtExceptionHandler(new DefaultUncaughtExceptionHandler(LOGGER));
      Runtime.getRuntime().addShutdownHook(shutdownThread);
    } catch (Throwable t) {
      LOGGER.error(LogUtils.FATAL_MARKER, "Failed to start the minecraft server", t);
    } 
  }
  
  private static WorldLoader.DataLoadOutput<LevelDataAndDimensions.WorldDataAndGenSettings> createNewWorldData(DedicatedServerSettings settings, WorldLoader.DataLoadContext context, Registry<LevelStem> datapackDimensions, boolean demoMode, boolean bonusChest) {
    LevelSettings createLevelSettings;
    WorldOptions worldOptions;
    WorldDimensions dimensions;
    if (demoMode) {
      createLevelSettings = MinecraftServer.DEMO_SETTINGS;
      worldOptions = WorldOptions.DEMO_OPTIONS;
      dimensions = WorldPresets.createNormalWorldDimensions(context.datapackWorldgen());
    } else {
      DedicatedServerProperties properties = settings.getProperties();
      createLevelSettings = new LevelSettings(properties.levelName, properties.gameMode.get(), new LevelSettings.DifficultySettings(properties.difficulty.get(), properties.hardcore, false), false, context.dataConfiguration());
      worldOptions = bonusChest ? properties.worldOptions.withBonusChest(true) : properties.worldOptions;
      dimensions = properties.createDimensions(context.datapackWorldgen());
    } 
    WorldDimensions.Complete finalDimensions = dimensions.bake(datapackDimensions);
    Lifecycle lifecycle = finalDimensions.lifecycle().add(context.datapackWorldgen().allRegistriesLifecycle());
    PrimaryLevelData primaryLevelData = new PrimaryLevelData(createLevelSettings, finalDimensions.specialWorldProperty(), lifecycle);
    return new WorldLoader.DataLoadOutput<>(new LevelDataAndDimensions.WorldDataAndGenSettings(primaryLevelData, new WorldGenSettings(worldOptions, dimensions)), 
        
        finalDimensions.dimensionsRegistryAccess());
  }
  
  private static void writePidFile(Path path) {
    try {
      long pid = ProcessHandle.current().pid();
      Files.writeString(path, Long.toString(pid));
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    } 
  }
  
  private static WorldLoader.InitConfig loadOrCreateConfig(DedicatedServerProperties properties, Dynamic<?> levelDataTag, boolean safeModeEnabled, PackRepository packRepository) {
    boolean initMode;
    WorldDataConfiguration dataConfigToUse;
    if (levelDataTag != null) {
      WorldDataConfiguration storedConfiguration = LevelStorageSource.readDataConfig(levelDataTag);
      initMode = false;
      dataConfigToUse = storedConfiguration;
    } else {
      initMode = true;
      dataConfigToUse = new WorldDataConfiguration(properties.initialDataPackConfiguration, FeatureFlags.DEFAULT_FLAGS);
    } 
    WorldLoader.PackConfig packConfig = new WorldLoader.PackConfig(packRepository, dataConfigToUse, safeModeEnabled, initMode);
    return new WorldLoader.InitConfig(packConfig, Commands.CommandSelection.DEDICATED, properties.functionPermissions);
  }
  
  private static void forceUpgrade(LevelStorageSource.LevelStorageAccess storageSource, DataFixer fixerUpper, boolean eraseCache, BooleanSupplier isRunning, RegistryAccess registryAccess, boolean recreateRegionFiles) {
    LOGGER.info("Forcing world upgrade!");
    try (WorldUpgrader upgrader = new WorldUpgrader(storageSource, fixerUpper, registryAccess, eraseCache, recreateRegionFiles)) {
      Component lastStatus = null;
      while (!upgrader.isFinished()) {
        Component status = upgrader.getStatus();
        if (lastStatus != status) {
          lastStatus = status;
          LOGGER.info(upgrader.getStatus().getString());
        } 
        int totalChunks = upgrader.getTotalChunks();
        if (totalChunks > 0) {
          int done = upgrader.getConverted() + upgrader.getSkipped();
          LOGGER.info("{}% completed ({} / {} chunks)...", Mth.floor((float)done / (float)totalChunks * 100.0F), done, totalChunks);
        } 
        if (!isRunning.getAsBoolean()) {
          upgrader.cancel();
          continue;
        } 
        try {
          Thread.sleep(1000L);
        } catch (InterruptedException e) {}
      } 
    } 
  }
}
