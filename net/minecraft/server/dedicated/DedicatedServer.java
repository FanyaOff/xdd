package net.minecraft.server.dedicated;

import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Lists;
import com.mojang.datafixers.DataFixer;
import com.mojang.logging.LogUtils;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Writer;
import java.net.InetAddress;
import java.net.Proxy;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.stream.Stream;
import net.minecraft.DefaultUncaughtExceptionHandler;
import net.minecraft.DefaultUncaughtExceptionHandlerWithName;
import net.minecraft.SharedConstants;
import net.minecraft.SystemReport;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundLowDiskSpaceWarningPacket;
import net.minecraft.server.ConsoleInput;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ServerInterface;
import net.minecraft.server.ServerLinks;
import net.minecraft.server.Services;
import net.minecraft.server.WorldStem;
import net.minecraft.server.gui.MinecraftServerGui;
import net.minecraft.server.jsonrpc.ManagementServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.progress.LoggingLevelLoadListener;
import net.minecraft.server.network.ServerTextFilter;
import net.minecraft.server.network.TextFilter;
import net.minecraft.server.notifications.NotificationManager;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.server.permissions.Permission;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.server.players.NameAndId;
import net.minecraft.server.players.OldUsersConverter;
import net.minecraft.server.players.PlayerList;
import net.minecraft.server.rcon.RconConsoleSource;
import net.minecraft.server.rcon.thread.QueryThreadGs4;
import net.minecraft.server.rcon.thread.RconThread;
import net.minecraft.util.Mth;
import net.minecraft.util.StringUtil;
import net.minecraft.util.Util;
import net.minecraft.util.debug.DebugSubscriptions;
import net.minecraft.util.debugchart.RemoteDebugSampleType;
import net.minecraft.util.debugchart.RemoteSampleLogger;
import net.minecraft.util.debugchart.SampleLogger;
import net.minecraft.util.debugchart.TpsDebugDimensions;
import net.minecraft.util.monitoring.jmx.MinecraftServerStatistics;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.level.storage.LevelStorageSource;
import org.slf4j.Logger;

public class DedicatedServer extends MinecraftServer implements ServerInterface {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  private static final int CONVERSION_RETRY_DELAY_MS = 5000;
  
  private static final int CONVERSION_RETRIES = 2;
  
  private final List<ConsoleInput> consoleInput = Collections.synchronizedList(Lists.newArrayList());
  
  private QueryThreadGs4 queryThreadGs4;
  
  private final RconConsoleSource rconConsoleSource;
  
  private RconThread rconThread;
  
  private final DedicatedServerSettings settings;
  
  private MinecraftServerGui gui;
  
  private final ServerTextFilter serverTextFilter;
  
  private RemoteSampleLogger tickTimeLogger;
  
  private boolean isTickTimeLoggingEnabled;
  
  private final ServerLinks serverLinks;
  
  private final Map<String, String> codeOfConductTexts;
  
  private final ManagementServer jsonRpcServer;
  
  public DedicatedServer(Thread serverThread, LevelStorageSource.LevelStorageAccess levelStorageSource, PackRepository packRepository, WorldStem worldStem, Optional<GameRules> gameRules, DedicatedServerSettings settings, DataFixer fixerUpper, Services services, ManagementServer jsonRpcServer, NotificationManager notificationManager) {
    super(serverThread, levelStorageSource, packRepository, worldStem, gameRules, Proxy.NO_PROXY, fixerUpper, services, LoggingLevelLoadListener.forDedicatedServer(), true, notificationManager);
    this.settings = settings;
    this.rconConsoleSource = new RconConsoleSource(this);
    this.serverTextFilter = ServerTextFilter.createFromConfig(settings.getProperties());
    this.jsonRpcServer = jsonRpcServer;
    this.serverLinks = createServerLinks(settings);
    if ((settings.getProperties()).codeOfConduct) {
      this.codeOfConductTexts = readCodeOfConducts();
    } else {
      this.codeOfConductTexts = Map.of();
    } 
  }
  
  private static Map<String, String> readCodeOfConducts() {
    Path path = Path.of("codeofconduct");
    if (!Files.isDirectory(path, LinkOption.NOFOLLOW_LINKS))
      throw new IllegalArgumentException("Code of Conduct folder does not exist: " + String.valueOf(path)); 
    try {
      ImmutableMap.Builder<String, String> builder = ImmutableMap.builder();
      try (Stream<Path> files = Files.list(path)) {
        for (Path file : files.toList()) {
          String filename = file.getFileName().toString();
          if (filename.endsWith(".txt")) {
            String language = filename.substring(0, filename.length() - 4).toLowerCase(Locale.ROOT);
            if (!file.toRealPath().getParent().equals(path.toAbsolutePath()))
              throw new IllegalArgumentException("Failed to read Code of Conduct file \"" + filename + "\" because it links to a file outside the allowed directory"); 
            try {
              String codeOfConduct = String.join("\n", Files.readAllLines(file, StandardCharsets.UTF_8));
              builder.put(language, StringUtil.stripColor(codeOfConduct));
            } catch (IOException e) {
              throw new IllegalArgumentException("Failed to read Code of Conduct file " + filename, e);
            } 
          } 
        } 
      } 
      return (Map<String, String>)builder.build();
    } catch (IOException e) {
      throw new IllegalArgumentException("Failed to read Code of Conduct folder", e);
    } 
  }
  
  protected boolean initServer() throws IOException {
    Thread consoleThread = new Thread("Server console handler") {
        public void run() {
          BufferedReader reader = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
          try {
            String line;
            while (!DedicatedServer.this.isStopped() && DedicatedServer.this.isRunning() && (line = reader.readLine()) != null)
              DedicatedServer.this.handleConsoleInput(line, DedicatedServer.this.createCommandSourceStack()); 
          } catch (IOException e) {
            DedicatedServer.LOGGER.error("Exception handling console input", (Throwable)e);
          } 
        }
      };
    consoleThread.setDaemon(true);
    consoleThread.setUncaughtExceptionHandler(new DefaultUncaughtExceptionHandler(LOGGER));
    consoleThread.start();
    LOGGER.info("Starting minecraft server version {}", SharedConstants.getCurrentVersion().name());
    if (Runtime.getRuntime().maxMemory() / 1024L / 1024L < 512L)
      LOGGER.warn("To start the server with more ram, launch it as \"java -Xmx1024M -Xms1024M -jar minecraft_server.jar\""); 
    LOGGER.info("Loading properties");
    DedicatedServerProperties properties = this.settings.getProperties();
    if (isSingleplayer()) {
      setLocalIp("127.0.0.1");
    } else {
      setUsesAuthentication(properties.onlineMode);
      setPreventProxyConnections(properties.preventProxyConnections);
      setLocalIp(properties.serverIp);
    } 
    this.worldData.setGameType(properties.gameMode.get());
    LOGGER.info("Default game type: {}", properties.gameMode.get());
    InetAddress localAddress = null;
    if (!getLocalIp().isEmpty())
      localAddress = InetAddress.getByName(getLocalIp()); 
    if (getPort() < 0)
      setPort(properties.serverPort); 
    initializeKeyPair();
    LOGGER.info("Starting Minecraft server on {}:{}", getLocalIp().isEmpty() ? "*" : getLocalIp(), Integer.valueOf(getPort()));
    try {
      getConnection().startTcpServerListener(localAddress, getPort());
    } catch (IOException e) {
      LOGGER.warn("**** FAILED TO BIND TO PORT!");
      LOGGER.warn("The exception was: {}", e.toString());
      LOGGER.warn("Perhaps a server is already running on that port?");
      return false;
    } 
    if (!usesAuthentication()) {
      LOGGER.warn("**** SERVER IS RUNNING IN OFFLINE/INSECURE MODE!");
      LOGGER.warn("The server will make no attempt to authenticate usernames. Beware.");
      LOGGER.warn("While this makes the game possible to play without internet access, it also opens up the ability for hackers to connect with any username they choose.");
      LOGGER.warn("To change this, set \"online-mode\" to \"true\" in the server.properties file.");
    } 
    if (convertOldUsers())
      this.services.nameToIdCache().save(); 
    if (!OldUsersConverter.areOldUserlistsRemoved())
      return false; 
    setPlayerList(new DedicatedPlayerList(this, registries(), this.playerDataStorage));
    this.tickTimeLogger = new RemoteSampleLogger((TpsDebugDimensions.values()).length, debugSubscribers(), RemoteDebugSampleType.TICK_TIME);
    long levelNanoTime = Util.getNanos();
    this.services.nameToIdCache().resolveOfflineUsers(!usesAuthentication());
    LOGGER.info("Preparing level \"{}\"", getLevelIdName());
    loadLevel();
    long elapsed = Util.getNanos() - levelNanoTime;
    String time = String.format(Locale.ROOT, "%.3fs", (double)elapsed / 1.0E9D);
    LOGGER.info("Done ({})! For help, type \"help\"", time);
    if (properties.announcePlayerAchievements != null)
      getGameRules().set(GameRules.SHOW_ADVANCEMENT_MESSAGES, properties.announcePlayerAchievements, this); 
    if (properties.enableQuery) {
      LOGGER.info("Starting GS4 status listener");
      this.queryThreadGs4 = QueryThreadGs4.create(this);
    } 
    if (properties.enableRcon) {
      LOGGER.info("Starting remote control listener");
      this.rconThread = RconThread.create(this);
    } 
    if (getMaxTickLength() > 0L) {
      Thread watchdog = new Thread(new ServerWatchdog(this), "Server Watchdog");
      watchdog.setUncaughtExceptionHandler(new DefaultUncaughtExceptionHandlerWithName(LOGGER));
      watchdog.setDaemon(true);
      watchdog.start();
    } 
    if (properties.enableJmxMonitoring) {
      MinecraftServerStatistics.registerJmxMonitoring(this);
      LOGGER.info("JMX monitoring enabled");
    } 
    saveEverything(false, true, true);
    notificationManager().serverStarted();
    return true;
  }
  
  public boolean isEnforceWhitelist() {
    return (this.settings.getProperties()).enforceWhitelist.get();
  }
  
  public void setEnforceWhitelist(boolean enforceWhitelist) {
    this.settings.update(p -> p.enforceWhitelist.update(registryAccess(), Boolean.valueOf(enforceWhitelist)));
  }
  
  public boolean isUsingWhitelist() {
    return (this.settings.getProperties()).whiteList.get();
  }
  
  public void setUsingWhitelist(boolean usingWhitelist) {
    this.settings.update(p -> p.whiteList.update(registryAccess(), Boolean.valueOf(usingWhitelist)));
  }
  
  protected void tickServer(BooleanSupplier haveTime) {
    super.tickServer(haveTime);
    if (this.jsonRpcServer != null)
      this.jsonRpcServer.tick(); 
  }
  
  public boolean saveAllChunks(boolean silent, boolean flush, boolean force) {
    notificationManager().serverSaveStarted();
    boolean savedChunks = super.saveAllChunks(silent, flush, force);
    notificationManager().serverSaveCompleted();
    return savedChunks;
  }
  
  public void sendLowDiskSpaceWarning() {
    super.sendLowDiskSpaceWarning();
    Permission.HasCommandLevel adminCheck = new Permission.HasCommandLevel(PermissionLevel.ADMINS);
    getPlayerList()
      .getPlayers()
      .stream()
      .filter(p -> p.permissions().hasPermission(adminCheck))
      .forEach(p -> p.connection.send(ClientboundLowDiskSpaceWarningPacket.INSTANCE));
  }
  
  public boolean allowFlight() {
    return (this.settings.getProperties()).allowFlight.get();
  }
  
  public void setAllowFlight(boolean allowed) {
    this.settings.update(p -> p.allowFlight.update(registryAccess(), Boolean.valueOf(allowed)));
  }
  
  public DedicatedServerProperties getProperties() {
    return this.settings.getProperties();
  }
  
  public void setDifficulty(Difficulty difficulty) {
    this.settings.update(p -> p.difficulty.update(registryAccess(), difficulty));
    forceDifficulty();
  }
  
  protected void forceDifficulty() {
    setDifficulty((getProperties()).difficulty.get(), true);
  }
  
  public int viewDistance() {
    return (this.settings.getProperties()).viewDistance.get();
  }
  
  public void setViewDistance(int viewDistance) {
    this.settings.update(p -> p.viewDistance.update(registryAccess(), Integer.valueOf(viewDistance)));
    getPlayerList().setViewDistance(viewDistance);
  }
  
  public int simulationDistance() {
    return (this.settings.getProperties()).simulationDistance.get();
  }
  
  public void setSimulationDistance(int simulationDistance) {
    this.settings.update(p -> p.simulationDistance.update(registryAccess(), Integer.valueOf(simulationDistance)));
    getPlayerList().setSimulationDistance(simulationDistance);
  }
  
  public SystemReport fillServerSystemReport(SystemReport systemReport) {
    systemReport.setDetail("Is Modded", () -> getModdedStatus().fullDescription());
    systemReport.setDetail("Type", () -> "Dedicated Server");
    return systemReport;
  }
  
  public void dumpServerProperties(Path path) throws IOException {
    DedicatedServerProperties serverProperties = getProperties();
    try (Writer output = Files.newBufferedWriter(path)) {
      output.write(String.format(Locale.ROOT, "sync-chunk-writes=%s%n", serverProperties.syncChunkWrites));
      output.write(String.format(Locale.ROOT, "gamemode=%s%n", serverProperties.gameMode.get()));
      output.write(String.format(Locale.ROOT, "entity-broadcast-range-percentage=%d%n", serverProperties.entityBroadcastRangePercentage.get()));
      output.write(String.format(Locale.ROOT, "max-world-size=%d%n", serverProperties.maxWorldSize));
      output.write(String.format(Locale.ROOT, "view-distance=%d%n", serverProperties.viewDistance.get()));
      output.write(String.format(Locale.ROOT, "simulation-distance=%d%n", serverProperties.simulationDistance.get()));
      output.write(String.format(Locale.ROOT, "generate-structures=%s%n", serverProperties.worldOptions.generateStructures()));
      output.write(String.format(Locale.ROOT, "use-native=%s%n", serverProperties.useNativeTransport));
      output.write(String.format(Locale.ROOT, "rate-limit=%d%n", serverProperties.rateLimitPacketsPerSecond));
    } 
  }
  
  protected void onServerExit() {
    if (this.serverTextFilter != null)
      this.serverTextFilter.close(); 
    if (this.gui != null)
      this.gui.close(); 
    if (this.rconThread != null)
      this.rconThread.stop(); 
    if (this.queryThreadGs4 != null)
      this.queryThreadGs4.stop(); 
    if (this.jsonRpcServer != null)
      try {
        this.jsonRpcServer.stop(true);
      } catch (InterruptedException e) {
        LOGGER.error("Interrupted while stopping the management server", (Throwable)e);
      }  
  }
  
  protected void tickConnection() {
    super.tickConnection();
    handleConsoleInputs();
  }
  
  public void handleConsoleInput(String msg, CommandSourceStack source) {
    this.consoleInput.add(new ConsoleInput(msg, source));
  }
  
  public void handleConsoleInputs() {
    while (!this.consoleInput.isEmpty()) {
      ConsoleInput input = (ConsoleInput)this.consoleInput.remove(0);
      getCommands().performPrefixedCommand(input.source, input.msg);
    } 
  }
  
  public boolean isDedicatedServer() {
    return true;
  }
  
  public int getRateLimitPacketsPerSecond() {
    return (getProperties()).rateLimitPacketsPerSecond;
  }
  
  public boolean useNativeTransport() {
    return (getProperties()).useNativeTransport;
  }
  
  public DedicatedPlayerList getPlayerList() {
    return (DedicatedPlayerList)super.getPlayerList();
  }
  
  public int getMaxPlayers() {
    return (this.settings.getProperties()).maxPlayers.get();
  }
  
  public void setMaxPlayers(int maxPlayers) {
    this.settings.update(p -> p.maxPlayers.update(registryAccess(), Integer.valueOf(maxPlayers)));
  }
  
  public boolean isPublished() {
    return true;
  }
  
  public String getServerIp() {
    return getLocalIp();
  }
  
  public int getServerPort() {
    return getPort();
  }
  
  public String getServerName() {
    return getMotd();
  }
  
  public void showGui() {
    if (this.gui == null)
      this.gui = MinecraftServerGui.showFrameFor(this); 
  }
  
  public int spawnProtectionRadius() {
    return (getProperties()).spawnProtection.get();
  }
  
  public void setSpawnProtectionRadius(int spawnProtectionRadius) {
    this.settings.update(p -> p.spawnProtection.update(registryAccess(), Integer.valueOf(spawnProtectionRadius)));
  }
  
  public boolean isUnderSpawnProtection(ServerLevel level, BlockPos pos, Player player) {
    LevelData.RespawnData respawnData = level.getRespawnData();
    if (level.dimension() != respawnData.dimension())
      return false; 
    if (getPlayerList().getOps().isEmpty())
      return false; 
    if (getPlayerList().isOp(player.nameAndId()))
      return false; 
    if (spawnProtectionRadius() <= 0)
      return false; 
    BlockPos spawnPos = respawnData.pos();
    int xd = Mth.abs(pos.getX() - spawnPos.getX());
    int zd = Mth.abs(pos.getZ() - spawnPos.getZ());
    int dist = Math.max(xd, zd);
    return (dist <= spawnProtectionRadius());
  }
  
  public boolean repliesToStatus() {
    return (getProperties()).enableStatus.get();
  }
  
  public void setRepliesToStatus(boolean enable) {
    this.settings.update(p -> p.enableStatus.update(registryAccess(), Boolean.valueOf(enable)));
  }
  
  public boolean hidesOnlinePlayers() {
    return (getProperties()).hideOnlinePlayers.get();
  }
  
  public void setHidesOnlinePlayers(boolean hide) {
    this.settings.update(p -> p.hideOnlinePlayers.update(registryAccess(), Boolean.valueOf(hide)));
  }
  
  public LevelBasedPermissionSet operatorUserPermissions() {
    return (getProperties()).opPermissions.get();
  }
  
  public void setOperatorUserPermissions(LevelBasedPermissionSet permissions) {
    this.settings.update(p -> p.opPermissions.update(registryAccess(), permissions));
  }
  
  public PermissionSet getFunctionCompilationPermissions() {
    return (getProperties()).functionPermissions;
  }
  
  public int playerIdleTimeout() {
    return (this.settings.getProperties()).playerIdleTimeout.get();
  }
  
  public void setPlayerIdleTimeout(int playerIdleTimeout) {
    this.settings.update(p -> p.playerIdleTimeout.update(registryAccess(), Integer.valueOf(playerIdleTimeout)));
  }
  
  public int statusHeartbeatInterval() {
    return (this.settings.getProperties()).statusHeartbeatInterval.get();
  }
  
  public boolean setStatusHeartbeatInterval(int statusHeartbeatInterval) {
    if (this.jsonRpcServer != null && 
      this.jsonRpcServer.scheduleHeartbeat(notificationManager(), (long)statusHeartbeatInterval)) {
      this.settings.update(p -> p.statusHeartbeatInterval.update(registryAccess(), Integer.valueOf(statusHeartbeatInterval)));
      return true;
    } 
    return false;
  }
  
  public String getMotd() {
    return (this.settings.getProperties()).motd.get();
  }
  
  public void setMotd(String motd) {
    this.settings.update(p -> p.motd.update(registryAccess(), motd));
  }
  
  public boolean shouldRconBroadcast() {
    return (getProperties()).broadcastRconToOps;
  }
  
  public boolean shouldInformAdmins() {
    return (getProperties()).broadcastConsoleToOps;
  }
  
  public int getAbsoluteMaxWorldSize() {
    return (getProperties()).maxWorldSize;
  }
  
  public int getCompressionThreshold() {
    return (getProperties()).networkCompressionThreshold;
  }
  
  public boolean enforceSecureProfile() {
    DedicatedServerProperties properties = getProperties();
    return (properties.enforceSecureProfile && properties.onlineMode && this.services.canValidateProfileKeys());
  }
  
  public boolean logIPs() {
    return (getProperties()).logIPs;
  }
  
  protected boolean convertOldUsers() {
    boolean userBanlistConverted = false;
    int retries = 0;
    while (!userBanlistConverted && retries <= 2) {
      if (retries > 0) {
        LOGGER.warn("Encountered a problem while converting the user banlist, retrying in a few seconds");
        waitForRetry();
      } 
      userBanlistConverted = OldUsersConverter.convertUserBanlist(this);
      retries++;
    } 
    boolean ipBanlistConverted = false;
    retries = 0;
    while (!ipBanlistConverted && retries <= 2) {
      if (retries > 0) {
        LOGGER.warn("Encountered a problem while converting the ip banlist, retrying in a few seconds");
        waitForRetry();
      } 
      ipBanlistConverted = OldUsersConverter.convertIpBanlist(this);
      retries++;
    } 
    boolean opListConverted = false;
    retries = 0;
    while (!opListConverted && retries <= 2) {
      if (retries > 0) {
        LOGGER.warn("Encountered a problem while converting the op list, retrying in a few seconds");
        waitForRetry();
      } 
      opListConverted = OldUsersConverter.convertOpsList(this);
      retries++;
    } 
    boolean whitelistConverted = false;
    retries = 0;
    while (!whitelistConverted && retries <= 2) {
      if (retries > 0) {
        LOGGER.warn("Encountered a problem while converting the whitelist, retrying in a few seconds");
        waitForRetry();
      } 
      whitelistConverted = OldUsersConverter.convertWhiteList(this);
      retries++;
    } 
    boolean playersConverted = false;
    retries = 0;
    while (!playersConverted && retries <= 2) {
      if (retries > 0) {
        LOGGER.warn("Encountered a problem while converting the player save files, retrying in a few seconds");
        waitForRetry();
      } 
      playersConverted = OldUsersConverter.convertPlayers(this);
      retries++;
    } 
    return (userBanlistConverted || ipBanlistConverted || opListConverted || whitelistConverted || playersConverted);
  }
  
  private void waitForRetry() {
    try {
      Thread.sleep(5000L);
    } catch (InterruptedException ignored) {
      return;
    } 
  }
  
  public long getMaxTickLength() {
    return (getProperties()).maxTickTime;
  }
  
  public int getMaxChainedNeighborUpdates() {
    return (getProperties()).maxChainedNeighborUpdates;
  }
  
  public String getPluginNames() {
    return "";
  }
  
  public String runCommand(String command) {
    this.rconConsoleSource.prepareForCommand();
    executeBlocking(() -> getCommands().performPrefixedCommand(this.rconConsoleSource.createCommandSourceStack(), command));
    return this.rconConsoleSource.getCommandResponse();
  }
  
  protected void stopServer() {
    notificationManager().serverShuttingDown();
    super.stopServer();
    Util.shutdownExecutors();
  }
  
  public boolean isSingleplayerOwner(NameAndId nameAndId) {
    return false;
  }
  
  public int getScaledTrackingDistance(int range) {
    return entityBroadcastRangePercentage() * range / 100;
  }
  
  public int entityBroadcastRangePercentage() {
    return (getProperties()).entityBroadcastRangePercentage.get();
  }
  
  public void setEntityBroadcastRangePercentage(int range) {
    this.settings.update(p -> p.entityBroadcastRangePercentage.update(registryAccess(), Integer.valueOf(range)));
  }
  
  public String getLevelIdName() {
    return this.storageSource.getLevelId();
  }
  
  public boolean forceSynchronousWrites() {
    return (this.settings.getProperties()).syncChunkWrites;
  }
  
  public TextFilter createTextFilterForPlayer(ServerPlayer player) {
    if (this.serverTextFilter != null)
      return this.serverTextFilter.createContext(player.getGameProfile()); 
    return TextFilter.DUMMY;
  }
  
  public GameType getForcedGameType() {
    return forceGameMode() ? this.worldData.getGameType() : null;
  }
  
  public boolean forceGameMode() {
    return (this.settings.getProperties()).forceGameMode.get();
  }
  
  public void setForceGameMode(boolean forceGameMode) {
    this.settings.update(p -> p.forceGameMode.update(registryAccess(), Boolean.valueOf(forceGameMode)));
    enforceGameTypeForPlayers(getForcedGameType());
  }
  
  public GameType gameMode() {
    return (getProperties()).gameMode.get();
  }
  
  public void setGameMode(GameType gameMode) {
    this.settings.update(p -> p.gameMode.update(registryAccess(), gameMode));
    this.worldData.setGameType(gameMode());
    enforceGameTypeForPlayers(getForcedGameType());
  }
  
  public Optional<MinecraftServer.ServerResourcePackInfo> getServerResourcePack() {
    return (this.settings.getProperties()).serverResourcePackInfo;
  }
  
  protected void endMetricsRecordingTick() {
    super.endMetricsRecordingTick();
    this.isTickTimeLoggingEnabled = debugSubscribers().hasAnySubscriberFor(DebugSubscriptions.DEDICATED_SERVER_TICK_TIME);
  }
  
  protected SampleLogger getTickTimeLogger() {
    return this.tickTimeLogger;
  }
  
  public boolean isTickTimeLoggingEnabled() {
    return this.isTickTimeLoggingEnabled;
  }
  
  public boolean acceptsTransfers() {
    return (this.settings.getProperties()).acceptsTransfers.get();
  }
  
  public void setAcceptsTransfers(boolean acceptTransfers) {
    this.settings.update(p -> p.acceptsTransfers.update(registryAccess(), Boolean.valueOf(acceptTransfers)));
  }
  
  public ServerLinks serverLinks() {
    return this.serverLinks;
  }
  
  public int pauseWhenEmptySeconds() {
    return (this.settings.getProperties()).pauseWhenEmptySeconds.get();
  }
  
  public void setPauseWhenEmptySeconds(int seconds) {
    this.settings.update(p -> p.pauseWhenEmptySeconds.update(registryAccess(), Integer.valueOf(seconds)));
  }
  
  private static ServerLinks createServerLinks(DedicatedServerSettings settings) {
    Optional<URI> bugReportLink = parseBugReportLink(settings.getProperties());
    return bugReportLink.map(bugLink -> new ServerLinks(List.of(ServerLinks.KnownLinkType.BUG_REPORT.create(bugLink)))).orElse(ServerLinks.EMPTY);
  }
  
  private static Optional<URI> parseBugReportLink(DedicatedServerProperties properties) {
    String bugReportLink = properties.bugReportLink;
    if (bugReportLink.isEmpty())
      return Optional.empty(); 
    try {
      return Optional.of(Util.parseAndValidateUntrustedUri(bugReportLink));
    } catch (Exception e) {
      LOGGER.warn("Failed to parse bug link {}", bugReportLink, e);
      return Optional.empty();
    } 
  }
  
  public Map<String, String> getCodeOfConducts() {
    return this.codeOfConductTexts;
  }
}
