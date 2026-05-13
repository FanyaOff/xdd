package net.minecraft.client.main;

import com.google.common.base.Stopwatch;
import com.google.common.base.Ticker;
import com.mojang.blaze3d.TracyBootstrap;
import com.mojang.blaze3d.platform.ClientShutdownWatchdog;
import com.mojang.blaze3d.platform.DisplayData;
import com.mojang.blaze3d.platform.NativeLibrariesBootstrap;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.jtracy.TracyClient;
import com.mojang.logging.LogUtils;
import com.mojang.util.UndashedUuid;
import java.io.File;
import java.net.Authenticator;
import java.net.InetSocketAddress;
import java.net.PasswordAuthentication;
import java.net.Proxy;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.stream.Stream;
import joptsimple.ArgumentAcceptingOptionSpec;
import joptsimple.NonOptionArgumentSpec;
import joptsimple.OptionParser;
import joptsimple.OptionSet;
import joptsimple.OptionSpec;
import joptsimple.OptionSpecBuilder;
import joptsimple.util.EnumConverter;
import net.minecraft.CrashReport;
import net.minecraft.CrashReportCategory;
import net.minecraft.DefaultUncaughtExceptionHandler;
import net.minecraft.Optionull;
import net.minecraft.SharedConstants;
import net.minecraft.SuppressForbidden;
import net.minecraft.client.ClientBootstrap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.PreferredGraphicsApi;
import net.minecraft.client.User;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.client.telemetry.TelemetryProperty;
import net.minecraft.client.telemetry.events.GameLoadTimesEvent;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.Bootstrap;
import net.minecraft.util.NativeModuleLister;
import net.minecraft.util.Util;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.util.profiling.jfr.Environment;
import net.minecraft.util.profiling.jfr.JvmProfiler;
import org.apache.commons.lang3.StringEscapeUtils;
import org.slf4j.Logger;

public class Main {
  static {
    System.setProperty("java.awt.headless", "true");
  }
  
  public static void main(String[] args) {
    OptionParser parser;
    OptionSet optionSet;
    Logger logger;
    GameConfig gameConfig;
    try {
      SharedConstants.tryDetectVersion();
    } catch (Throwable t) {
      logEarlyException(t);
      System.exit(-7);
      return;
    } 
    try {
      parser = new OptionParser();
    } catch (Throwable t) {
      logEarlyException(t);
      System.exit(-4);
      return;
    } 
    parser.allowsUnrecognizedOptions();
    parser.accepts("demo");
    parser.accepts("disableMultiplayer");
    parser.accepts("disableChat");
    parser.accepts("fullscreen");
    parser.accepts("checkGlErrors");
    OptionSpecBuilder optionSpecBuilder1 = parser.accepts("renderDebugLabels");
    OptionSpecBuilder optionSpecBuilder2 = parser.accepts("vulkanValidation");
    ArgumentAcceptingOptionSpec argumentAcceptingOptionSpec1 = parser.accepts("graphicsBackend").withRequiredArg().withValuesConvertedBy(new EnumConverter<>(PreferredGraphicsApi.class) {
        
        });
    OptionSpecBuilder optionSpecBuilder3 = parser.accepts("jfrProfile");
    OptionSpecBuilder optionSpecBuilder4 = parser.accepts("tracy");
    OptionSpecBuilder optionSpecBuilder5 = parser.accepts("tracyNoImages");
    ArgumentAcceptingOptionSpec argumentAcceptingOptionSpec2 = parser.accepts("quickPlayPath").withRequiredArg();
    ArgumentAcceptingOptionSpec argumentAcceptingOptionSpec3 = parser.accepts("quickPlaySingleplayer").withOptionalArg();
    ArgumentAcceptingOptionSpec argumentAcceptingOptionSpec4 = parser.accepts("quickPlayMultiplayer").withRequiredArg();
    ArgumentAcceptingOptionSpec argumentAcceptingOptionSpec5 = parser.accepts("quickPlayRealms").withRequiredArg();
    ArgumentAcceptingOptionSpec argumentAcceptingOptionSpec6 = parser.accepts("gameDir").withRequiredArg().ofType(File.class).defaultsTo(new File("."), new File[0]);
    ArgumentAcceptingOptionSpec argumentAcceptingOptionSpec7 = parser.accepts("assetsDir").withRequiredArg().ofType(File.class);
    ArgumentAcceptingOptionSpec argumentAcceptingOptionSpec8 = parser.accepts("resourcePackDir").withRequiredArg().ofType(File.class);
    ArgumentAcceptingOptionSpec argumentAcceptingOptionSpec9 = parser.accepts("proxyHost").withRequiredArg();
    ArgumentAcceptingOptionSpec argumentAcceptingOptionSpec10 = parser.accepts("proxyPort").withRequiredArg().defaultsTo("8080", new String[0]).ofType(Integer.class);
    ArgumentAcceptingOptionSpec argumentAcceptingOptionSpec11 = parser.accepts("proxyUser").withRequiredArg();
    ArgumentAcceptingOptionSpec argumentAcceptingOptionSpec12 = parser.accepts("proxyPass").withRequiredArg();
    ArgumentAcceptingOptionSpec argumentAcceptingOptionSpec13 = parser.accepts("username").withRequiredArg().defaultsTo("Player" + System.currentTimeMillis() % 1000L, new String[0]);
    OptionSpecBuilder optionSpecBuilder6 = parser.accepts("offlineDeveloperMode");
    ArgumentAcceptingOptionSpec argumentAcceptingOptionSpec14 = parser.accepts("uuid").withRequiredArg();
    ArgumentAcceptingOptionSpec argumentAcceptingOptionSpec15 = parser.accepts("xuid").withOptionalArg().defaultsTo("", new String[0]);
    ArgumentAcceptingOptionSpec argumentAcceptingOptionSpec16 = parser.accepts("clientId").withOptionalArg().defaultsTo("", new String[0]);
    ArgumentAcceptingOptionSpec argumentAcceptingOptionSpec17 = parser.accepts("accessToken").withRequiredArg().required();
    ArgumentAcceptingOptionSpec argumentAcceptingOptionSpec18 = parser.accepts("version").withRequiredArg().required();
    ArgumentAcceptingOptionSpec argumentAcceptingOptionSpec19 = parser.accepts("width").withRequiredArg().ofType(Integer.class).defaultsTo(Integer.valueOf(854), new Integer[0]);
    ArgumentAcceptingOptionSpec argumentAcceptingOptionSpec20 = parser.accepts("height").withRequiredArg().ofType(Integer.class).defaultsTo(Integer.valueOf(480), new Integer[0]);
    ArgumentAcceptingOptionSpec argumentAcceptingOptionSpec21 = parser.accepts("fullscreenWidth").withRequiredArg().ofType(Integer.class);
    ArgumentAcceptingOptionSpec argumentAcceptingOptionSpec22 = parser.accepts("fullscreenHeight").withRequiredArg().ofType(Integer.class);
    ArgumentAcceptingOptionSpec argumentAcceptingOptionSpec23 = parser.accepts("assetIndex").withRequiredArg();
    ArgumentAcceptingOptionSpec argumentAcceptingOptionSpec24 = parser.accepts("versionType").withRequiredArg().defaultsTo("release", new String[0]);
    NonOptionArgumentSpec nonOptionArgumentSpec = parser.nonOptions();
    try {
      optionSet = parser.parse(args);
    } catch (Throwable t) {
      logEarlyException(t);
      System.exit(-5);
      return;
    } 
    File gameDir = Main.<File>parseArgument(optionSet, (OptionSpec<File>)argumentAcceptingOptionSpec6);
    String launchedVersion = Main.<String>parseArgument(optionSet, (OptionSpec<String>)argumentAcceptingOptionSpec18);
    try {
      NativeLibrariesBootstrap.loadLibraries();
    } catch (Throwable t) {
      CrashReport report = CrashReport.forThrowable(t, "Loading native libraries");
      CrashReportCategory initialization = report.addCategory("Initialization");
      NativeModuleLister.addCrashSection(initialization);
      Minecraft.fillReport(null, null, launchedVersion, null, report);
      Minecraft.crash(null, gameDir, report, -3);
      return;
    } 
    String stage = "Pre-bootstrap";
    try {
      if (optionSet.has((OptionSpec)optionSpecBuilder3))
        JvmProfiler.INSTANCE.start(Environment.CLIENT); 
      if (optionSet.has((OptionSpec)optionSpecBuilder4))
        TracyBootstrap.setup(); 
      Stopwatch totalTimePreClassLoadTimer = Stopwatch.createStarted(Ticker.systemTicker());
      Stopwatch preWindowPreClassLoadTimer = Stopwatch.createStarted(Ticker.systemTicker());
      GameLoadTimesEvent.INSTANCE.beginStep(TelemetryProperty.LOAD_TIME_TOTAL_TIME_MS, totalTimePreClassLoadTimer);
      GameLoadTimesEvent.INSTANCE.beginStep(TelemetryProperty.LOAD_TIME_PRE_WINDOW_MS, preWindowPreClassLoadTimer);
      TracyClient.reportAppInfo("Minecraft Java Edition " + SharedConstants.getCurrentVersion().name());
      CompletableFuture<?> dataFixerOptimization = DataFixers.optimize(DataFixTypes.TYPES_FOR_LEVEL_LIST);
      CrashReport.preload();
      logger = LogUtils.getLogger();
      stage = "Bootstrap";
      Bootstrap.bootStrap();
      ClientBootstrap.bootstrap();
      GameLoadTimesEvent.INSTANCE.setBootstrapTime(Bootstrap.bootstrapDuration.get());
      Bootstrap.validate();
      stage = "Argument parsing";
      List<String> leftoverArgs = optionSet.valuesOf((OptionSpec)nonOptionArgumentSpec);
      if (!leftoverArgs.isEmpty())
        logger.info("Completely ignored arguments: {}", leftoverArgs); 
      String hostName = Main.<String>parseArgument(optionSet, (OptionSpec<String>)argumentAcceptingOptionSpec9);
      Proxy proxy = Proxy.NO_PROXY;
      if (hostName != null)
        try {
          proxy = new Proxy(Proxy.Type.SOCKS, new InetSocketAddress(hostName, parseArgument(optionSet, (OptionSpec<Integer>)argumentAcceptingOptionSpec10)));
        } catch (Exception e) {} 
      final String proxyUser = Main.<String>parseArgument(optionSet, (OptionSpec<String>)argumentAcceptingOptionSpec11);
      final String proxyPass = Main.<String>parseArgument(optionSet, (OptionSpec<String>)argumentAcceptingOptionSpec12);
      if (!proxy.equals(Proxy.NO_PROXY) && stringHasValue(proxyUser) && stringHasValue(proxyPass))
        Authenticator.setDefault(new Authenticator() {
              protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(proxyUser, proxyPass.toCharArray());
              }
            }); 
      int width = parseArgument(optionSet, (OptionSpec<Integer>)argumentAcceptingOptionSpec19);
      int height = parseArgument(optionSet, (OptionSpec<Integer>)argumentAcceptingOptionSpec20);
      OptionalInt fullscreenWidth = ofNullable(Main.<Integer>parseArgument(optionSet, (OptionSpec<Integer>)argumentAcceptingOptionSpec21));
      OptionalInt fullscreenHeight = ofNullable(Main.<Integer>parseArgument(optionSet, (OptionSpec<Integer>)argumentAcceptingOptionSpec22));
      boolean isFullscreen = optionSet.has("fullscreen");
      boolean isDemo = optionSet.has("demo");
      boolean disableMultiplayer = optionSet.has("disableMultiplayer");
      boolean disableChat = optionSet.has("disableChat");
      boolean captureTracyImages = !optionSet.has((OptionSpec)optionSpecBuilder5);
      boolean renderDebugLabels = optionSet.has((OptionSpec)optionSpecBuilder1);
      String versionType = Main.<String>parseArgument(optionSet, (OptionSpec<String>)argumentAcceptingOptionSpec24);
      boolean vulkanValidation = optionSet.has((OptionSpec)optionSpecBuilder2);
      PreferredGraphicsApi forcedGraphicsApi = Main.<PreferredGraphicsApi>parseArgument(optionSet, (OptionSpec<PreferredGraphicsApi>)argumentAcceptingOptionSpec1);
      File assetsDir = optionSet.has((OptionSpec)argumentAcceptingOptionSpec7) ? Main.<File>parseArgument(optionSet, (OptionSpec<File>)argumentAcceptingOptionSpec7) : new File(gameDir, "assets/");
      File resourcePackDir = optionSet.has((OptionSpec)argumentAcceptingOptionSpec8) ? Main.<File>parseArgument(optionSet, (OptionSpec<File>)argumentAcceptingOptionSpec8) : new File(gameDir, "resourcepacks/");
      UUID uuid = hasValidUuid((OptionSpec<String>)argumentAcceptingOptionSpec14, optionSet, logger) ? UndashedUuid.fromStringLenient((String)argumentAcceptingOptionSpec14.value(optionSet)) : UUIDUtil.createOfflinePlayerUUID((String)argumentAcceptingOptionSpec13.value(optionSet));
      String assetIndex = optionSet.has((OptionSpec)argumentAcceptingOptionSpec23) ? (String)argumentAcceptingOptionSpec23.value(optionSet) : null;
      String xuid = (String)optionSet.valueOf((OptionSpec)argumentAcceptingOptionSpec15);
      String clientId = (String)optionSet.valueOf((OptionSpec)argumentAcceptingOptionSpec16);
      String quickPlayLogPath = Main.<String>parseArgument(optionSet, (OptionSpec<String>)argumentAcceptingOptionSpec2);
      GameConfig.QuickPlayVariant quickPlayVariant = getQuickPlayVariant(optionSet, (OptionSpec<String>)argumentAcceptingOptionSpec3, (OptionSpec<String>)argumentAcceptingOptionSpec4, (OptionSpec<String>)argumentAcceptingOptionSpec5);
      User user = new User((String)argumentAcceptingOptionSpec13.value(optionSet), uuid, (String)argumentAcceptingOptionSpec17.value(optionSet), emptyStringToEmptyOptional(xuid), emptyStringToEmptyOptional(clientId));
      gameConfig = new GameConfig(new GameConfig.UserData(user, proxy), new DisplayData(width, height, fullscreenWidth, fullscreenHeight, isFullscreen), new GameConfig.FolderData(gameDir, resourcePackDir, assetsDir, assetIndex), new GameConfig.GameData(isDemo, launchedVersion, versionType, disableMultiplayer, disableChat, captureTracyImages, vulkanValidation, renderDebugLabels, forcedGraphicsApi, optionSet.has((OptionSpec)optionSpecBuilder6)), new GameConfig.QuickPlayData(quickPlayLogPath, quickPlayVariant));
      Util.startTimerHackThread();
      dataFixerOptimization.join();
    } catch (Throwable t) {
      CrashReport report = CrashReport.forThrowable(t, stage);
      CrashReportCategory initialization = report.addCategory("Initialization");
      NativeModuleLister.addCrashSection(initialization);
      Minecraft.fillReport(null, null, launchedVersion, null, report);
      Minecraft.crash(null, gameDir, report, -1);
      return;
    } 
    Thread shutdownThread = new Thread("Client Shutdown Thread") {
        public void run() {
          Minecraft instance = Minecraft.getInstance();
          if (instance == null)
            return; 
          IntegratedServer server = instance.getSingleplayerServer();
          if (server != null)
            server.halt(true); 
        }
      };
    shutdownThread.setUncaughtExceptionHandler(new DefaultUncaughtExceptionHandler(logger));
    Runtime.getRuntime().addShutdownHook(shutdownThread);
    Minecraft minecraft = null;
    try {
      Thread.currentThread().setName("Render thread");
      RenderSystem.initRenderThread();
      minecraft = new Minecraft(gameConfig);
    } catch (SilentInitException e) {
      Util.shutdownExecutors();
      logger.warn("Failed to create window: ", (Throwable)e);
      return;
    } catch (Throwable t) {
      CrashReport report = CrashReport.forThrowable(t, "Initializing game");
      CrashReportCategory initialization = report.addCategory("Initialization");
      NativeModuleLister.addCrashSection(initialization);
      Minecraft.fillReport(minecraft, null, gameConfig.game.launchVersion, null, report);
      Minecraft.crash(minecraft, gameConfig.location.gameDirectory, report, -1);
      return;
    } 
    minecraft.run();
    try {
      minecraft.exitWorldAndClose();
    } catch (Throwable t) {
      CrashReport report = CrashReport.forThrowable(t, "Game shutdown");
      Minecraft.fillReport(null, null, launchedVersion, null, report);
      Minecraft.crash(null, gameDir, report, -6);
      return;
    } 
    ClientShutdownWatchdog.startShutdownWatchdog("post-main", null, gameConfig, Thread.currentThread().threadId());
  }
  
  @SuppressForbidden(reason = "Logging not available yet")
  private static void logEarlyException(Throwable t) {
    t.printStackTrace();
  }
  
  private static GameConfig.QuickPlayVariant getQuickPlayVariant(OptionSet optionSet, OptionSpec<String> quickPlaySingleplayerOption, OptionSpec<String> quickPlayMultiplayerOption, OptionSpec<String> quickPlayRealmsOption) {
    Objects.requireNonNull(optionSet);
    long enabledOptions = Stream.<OptionSpec>of(quickPlaySingleplayerOption, quickPlayMultiplayerOption, quickPlayRealmsOption).filter(optionSet::has)
      .count();
    if (enabledOptions == 0L)
      return GameConfig.QuickPlayVariant.DISABLED; 
    if (enabledOptions > 1L)
      throw new IllegalArgumentException("Only one quick play option can be specified"); 
    if (optionSet.has(quickPlaySingleplayerOption)) {
      String worldId = unescapeJavaArgument(Main.<String>parseArgument(optionSet, quickPlaySingleplayerOption));
      return new GameConfig.QuickPlaySinglePlayerData(worldId);
    } 
    if (optionSet.has(quickPlayMultiplayerOption)) {
      String serverAddress = unescapeJavaArgument(Main.<String>parseArgument(optionSet, quickPlayMultiplayerOption));
      return Optionull.<String, GameConfig.QuickPlayVariant>mapOrDefault(serverAddress, QuickPlayMultiplayerData::new, GameConfig.QuickPlayVariant.DISABLED);
    } 
    if (optionSet.has(quickPlayRealmsOption)) {
      String realmId = unescapeJavaArgument(Main.<String>parseArgument(optionSet, quickPlayRealmsOption));
      return Optionull.<String, GameConfig.QuickPlayVariant>mapOrDefault(realmId, QuickPlayRealmsData::new, GameConfig.QuickPlayVariant.DISABLED);
    } 
    return GameConfig.QuickPlayVariant.DISABLED;
  }
  
  private static String unescapeJavaArgument(String arg) {
    if (arg == null)
      return null; 
    return StringEscapeUtils.unescapeJava(arg);
  }
  
  private static Optional<String> emptyStringToEmptyOptional(String xuid) {
    return xuid.isEmpty() ? Optional.<String>empty() : Optional.<String>of(xuid);
  }
  
  private static OptionalInt ofNullable(Integer value) {
    return (value != null) ? OptionalInt.of(value.intValue()) : OptionalInt.empty();
  }
  
  private static <T> T parseArgument(OptionSet optionSet, OptionSpec<T> optionSpec) {
    try {
      return (T)optionSet.valueOf(optionSpec);
    } catch (Throwable t) {
      if (optionSpec instanceof ArgumentAcceptingOptionSpec) {
        ArgumentAcceptingOptionSpec<T> options = (ArgumentAcceptingOptionSpec<T>)optionSpec;
        List<T> defaultValues = options.defaultValues();
        if (!defaultValues.isEmpty())
          return defaultValues.get(0); 
      } 
      throw t;
    } 
  }
  
  private static boolean stringHasValue(String string) {
    return (string != null && !string.isEmpty());
  }
  
  private static boolean hasValidUuid(OptionSpec<String> uuidOption, OptionSet optionSet, Logger logger) {
    return (optionSet.has(uuidOption) && isUuidValid(uuidOption, optionSet, logger));
  }
  
  private static boolean isUuidValid(OptionSpec<String> uuidOption, OptionSet optionSet, Logger logger) {
    try {
      UndashedUuid.fromStringLenient((String)uuidOption.value(optionSet));
    } catch (IllegalArgumentException e) {
      logger.warn("Invalid UUID: '{}", uuidOption.value(optionSet));
      return false;
    } 
    return true;
  }
}
