package net.minecraft.client.server;

import com.google.common.base.MoreObjects;
import com.google.common.collect.Lists;
import com.mojang.authlib.GameProfile;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import net.minecraft.CrashReport;
import net.minecraft.SharedConstants;
import net.minecraft.SystemReport;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.gizmos.SimpleGizmoCollector;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.Services;
import net.minecraft.server.WorldStem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.progress.LevelLoadListener;
import net.minecraft.server.notifications.NotificationManager;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.server.players.NameAndId;
import net.minecraft.stats.Stats;
import net.minecraft.util.ModCheck;
import net.minecraft.util.ProblemReporter;
import net.minecraft.util.debugchart.LocalSampleLogger;
import net.minecraft.util.debugchart.SampleLogger;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.util.thread.BlockableEventLoop;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.chunk.storage.RegionStorageInfo;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.ValueInput;
import org.slf4j.Logger;

public class IntegratedServer extends MinecraftServer {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  private static final int MIN_SIM_DISTANCE = 2;
  
  public static final int MAX_PLAYERS = 8;
  
  private final Minecraft minecraft;
  
  private boolean paused = true;
  
  private int publishedPort = -1;
  
  private GameType publishedGameType;
  
  private LanServerPinger lanPinger;
  
  private UUID uuid;
  
  private int previousSimulationDistance = 0;
  
  private volatile List<SimpleGizmoCollector.GizmoInstance> latestTicksGizmos = new ArrayList<>();
  
  private final SimpleGizmoCollector gizmoCollector = new SimpleGizmoCollector();
  
  private MultiplayerScope multiplayerScope = MultiplayerScope.OFF;
  
  public IntegratedServer(Thread serverThread, Minecraft minecraft, LevelStorageSource.LevelStorageAccess levelStorageAccess, PackRepository packRepository, WorldStem worldStem, Optional<GameRules> gameRules, Services services, LevelLoadListener levelLoadListener) {
    super(serverThread, levelStorageAccess, packRepository, worldStem, gameRules, minecraft.getProxy(), minecraft.getFixerUpper(), services, levelLoadListener, false, new NotificationManager());
    setSingleplayerProfile(minecraft.getGameProfile());
    setDemo(minecraft.isDemo());
    setPlayerList(new IntegratedPlayerList(this, registries(), this.playerDataStorage));
    this.minecraft = minecraft;
  }
  
  protected boolean initServer() {
    LOGGER.info("Starting integrated minecraft server version {}", SharedConstants.getCurrentVersion().name());
    setUsesAuthentication(true);
    initializeKeyPair();
    loadLevel();
    GameProfile host = getSingleplayerProfile();
    String levelName = getWorldData().getLevelName();
    setMotd((host != null) ? (host.name() + " - " + host.name()) : levelName);
    saveEverything(false, true, true);
    return true;
  }
  
  public boolean isPaused() {
    return this.paused;
  }
  
  protected void processPacketsAndTick(boolean sprinting) {
    try (Gizmos.TemporaryCollection ignored = Gizmos.withCollector(this.gizmoCollector)) {
      super.processPacketsAndTick(sprinting);
    } 
    if (tickRateManager().runsNormally())
      this.latestTicksGizmos = this.gizmoCollector.drainGizmos(); 
  }
  
  protected void tickServer(BooleanSupplier haveTime) {
    boolean wasPaused = this.paused;
    this.paused = (Minecraft.getInstance().isPaused() || getPlayerList().getPlayers().isEmpty());
    ProfilerFiller profiler = Profiler.get();
    if (!wasPaused && this.paused) {
      profiler.push("autoSave");
      LOGGER.info("Saving and pausing game...");
      saveEverything(false, false, false);
      profiler.pop();
    } 
    if (this.paused) {
      tickPaused();
      return;
    } 
    if (wasPaused)
      forceGameTimeSynchronization(); 
    super.tickServer(haveTime);
    int serverViewDistance = Math.max(2, this.minecraft.options.renderDistance().get().intValue());
    if (serverViewDistance != getPlayerList().getViewDistance()) {
      LOGGER.info("Changing view distance to {}, from {}", Integer.valueOf(serverViewDistance), Integer.valueOf(getPlayerList().getViewDistance()));
      getPlayerList().setViewDistance(serverViewDistance);
    } 
    int serverSimulationDistance = Math.max(2, this.minecraft.options.simulationDistance().get().intValue());
    if (serverSimulationDistance != this.previousSimulationDistance) {
      LOGGER.info("Changing simulation distance to {}, from {}", Integer.valueOf(serverSimulationDistance), Integer.valueOf(this.previousSimulationDistance));
      getPlayerList().setSimulationDistance(serverSimulationDistance);
      this.previousSimulationDistance = serverSimulationDistance;
    } 
  }
  
  protected LocalSampleLogger getTickTimeLogger() {
    return this.minecraft.getDebugOverlay().getTickTimeLogger();
  }
  
  public boolean isTickTimeLoggingEnabled() {
    return true;
  }
  
  private void tickPaused() {
    tickConnection();
    for (ServerPlayer player : getPlayerList().getPlayers())
      player.awardStat(Stats.TOTAL_WORLD_TIME); 
  }
  
  public boolean shouldRconBroadcast() {
    return true;
  }
  
  public boolean shouldInformAdmins() {
    return true;
  }
  
  public Path getServerDirectory() {
    return this.minecraft.gameDirectory.toPath();
  }
  
  public boolean isDedicatedServer() {
    return false;
  }
  
  public int getRateLimitPacketsPerSecond() {
    return 0;
  }
  
  public boolean useNativeTransport() {
    return this.minecraft.options.useNativeTransport();
  }
  
  protected void onServerCrash(CrashReport report) {
    BlockableEventLoop.relayDelayCrash(report);
  }
  
  public SystemReport fillServerSystemReport(SystemReport systemReport) {
    systemReport.setDetail("Type", "Integrated Server");
    systemReport.setDetail("Is Modded", () -> getModdedStatus().fullDescription());
    Objects.requireNonNull(this.minecraft);
    systemReport.setDetail("Launched Version", this.minecraft::getLaunchedVersion);
    return systemReport;
  }
  
  public ModCheck getModdedStatus() {
    return Minecraft.checkModStatus().merge(super.getModdedStatus());
  }
  
  public boolean publishServer(GameType gameMode, boolean allowCommands, int port) {
    try {
      this.minecraft.prepareForMultiplayer();
      this.minecraft.getConnection().prepareKeyPair();
      getConnection().startTcpServerListener(null, port);
      LOGGER.info("Started serving on {}", Integer.valueOf(port));
      this.publishedPort = port;
      this.lanPinger = new LanServerPinger(getMotd(), "" + port);
      this.lanPinger.start();
      this.publishedGameType = gameMode;
      setCommandsAllowedForAllPlayers(allowCommands);
      this.minecraft.p2pManager.onHostScopeChanged(this.multiplayerScope);
      return true;
    } catch (IOException e) {
      return false;
    } 
  }
  
  public void applyDefaultGameMode(GameType gameMode) {
    setDefaultGameType(gameMode);
    enforceGameTypeForPlayers(getForcedGameType());
  }
  
  public void setCommandsAllowedForAllPlayers(boolean allowCommands) {
    getPlayerList().setAllowCommandsForAllPlayers(allowCommands);
    PermissionSet newProfilePermissions = getProfilePermissions(this.minecraft.player.nameAndId());
    this.minecraft.player.setPermissions(newProfilePermissions);
    this.minecraft.player.refreshChatAbilities();
    for (ServerPlayer player : getPlayerList().getPlayers())
      getPlayerList().sendPlayerPermissionLevel(player); 
  }
  
  public boolean unpublishServer() {
    if (!isPublished())
      return false; 
    LOGGER.info("Unpublishing integrated server (was on port {})", Integer.valueOf(this.publishedPort));
    getConnection().stopTcpServerListener();
    if (this.lanPinger != null) {
      this.lanPinger.interrupt();
      this.lanPinger = null;
    } 
    Component reason = Component.translatable("multiplayer.disconnect.server_shutdown");
    for (ServerPlayer player : (Iterable<ServerPlayer>)Lists.newArrayList(getPlayerList().getPlayers())) {
      if (!player.getUUID().equals(this.uuid))
        player.connection.disconnect(reason); 
    } 
    getPlayerList().setAllowCommandsForAllPlayers(false);
    this.publishedPort = -1;
    this.publishedGameType = null;
    MultiplayerScope previousScope = this.multiplayerScope;
    this.multiplayerScope = MultiplayerScope.OFF;
    this.minecraft.p2pManager.onHostServerStopping();
    if (previousScope != MultiplayerScope.OFF)
      this.minecraft.p2pManager.onHostScopeChanged(MultiplayerScope.OFF); 
    return true;
  }
  
  public void stopServer() {
    this.minecraft.p2pManager.onHostServerStopping();
    super.stopServer();
    if (this.lanPinger != null) {
      this.lanPinger.interrupt();
      this.lanPinger = null;
    } 
  }
  
  public void onPlayerListChanged() {
    this.minecraft.p2pManager.notifyJoinStateChanged();
  }
  
  public void halt(boolean wait) {
    executeBlocking(() -> {
          List<ServerPlayer> players = Lists.newArrayList(getPlayerList().getPlayers());
          for (ServerPlayer player : players) {
            if (!player.getUUID().equals(this.uuid))
              getPlayerList().remove(player); 
          } 
        });
    super.halt(wait);
    if (this.lanPinger != null) {
      this.lanPinger.interrupt();
      this.lanPinger = null;
    } 
  }
  
  public boolean isPublished() {
    return (this.publishedPort > -1);
  }
  
  public int getPort() {
    return this.publishedPort;
  }
  
  public void setDefaultGameType(GameType gameType) {
    super.setDefaultGameType(gameType);
    this.publishedGameType = null;
  }
  
  public LevelBasedPermissionSet operatorUserPermissions() {
    return LevelBasedPermissionSet.GAMEMASTER;
  }
  
  public LevelBasedPermissionSet getFunctionCompilationPermissions() {
    return LevelBasedPermissionSet.GAMEMASTER;
  }
  
  public void setUUID(UUID uuid) {
    this.uuid = uuid;
  }
  
  public boolean isSingleplayerOwner(NameAndId nameAndId) {
    return (getSingleplayerProfile() != null && nameAndId.name().equalsIgnoreCase(getSingleplayerProfile().name()));
  }
  
  public int getScaledTrackingDistance(int baseRange) {
    return (int)(this.minecraft.options.entityDistanceScaling().get() * (double)baseRange);
  }
  
  public boolean forceSynchronousWrites() {
    return this.minecraft.options.syncWrites;
  }
  
  public GameType getForcedGameType() {
    if (isPublished() && !isHardcore())
      return (GameType)MoreObjects.firstNonNull(this.publishedGameType, this.worldData.getGameType()); 
    return null;
  }
  
  protected GlobalPos selectLevelLoadFocusPos() {
    UUID lastSinglePlayerOwnerUUID = this.worldData.getSinglePlayerUUID();
    if (lastSinglePlayerOwnerUUID == null)
      return super.selectLevelLoadFocusPos(); 
    Optional<CompoundTag> playerData = this.playerDataStorage.load(new NameAndId(lastSinglePlayerOwnerUUID, "<single player owner>"));
    if (playerData.isEmpty())
      return super.selectLevelLoadFocusPos(); 
    try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(LOGGER)) {
      ValueInput input = TagValueInput.create(reporter, registryAccess(), playerData.get());
      ServerPlayer.SavedPosition loadedPosition = input.<ServerPlayer.SavedPosition>read(ServerPlayer.SavedPosition.MAP_CODEC).orElse(ServerPlayer.SavedPosition.EMPTY);
      if (loadedPosition.dimension().isPresent() && loadedPosition.position().isPresent())
        return new GlobalPos(loadedPosition.dimension().get(), BlockPos.containing(loadedPosition.position().get())); 
    } 
    return super.selectLevelLoadFocusPos();
  }
  
  public void sendLowDiskSpaceWarning() {
    super.sendLowDiskSpaceWarning();
    this.minecraft.sendLowDiskSpaceWarning();
  }
  
  public void reportChunkLoadFailure(Throwable throwable, RegionStorageInfo storageInfo, ChunkPos pos) {
    super.reportChunkLoadFailure(throwable, storageInfo, pos);
    warnOnLowDiskSpace();
    this.minecraft.execute(() -> SystemToast.onChunkLoadFailure(this.minecraft, pos));
  }
  
  public void reportChunkSaveFailure(Throwable throwable, RegionStorageInfo storageInfo, ChunkPos pos) {
    super.reportChunkSaveFailure(throwable, storageInfo, pos);
    warnOnLowDiskSpace();
    this.minecraft.execute(() -> SystemToast.onChunkSaveFailure(this.minecraft, pos));
  }
  
  public int getMaxPlayers() {
    return 8;
  }
  
  public Collection<SimpleGizmoCollector.GizmoInstance> getPerTickGizmos() {
    return this.latestTicksGizmos;
  }
  
  public void setMultiplayerScope(MultiplayerScope multiplayerScope) {
    this.multiplayerScope = multiplayerScope;
    this.minecraft.p2pManager.onHostScopeChanged(multiplayerScope);
  }
  
  public MultiplayerScope getMultiplayerScope() {
    return this.multiplayerScope;
  }
  
  public boolean enforceSecureProfile() {
    return isPublishedOnline();
  }
  
  public boolean isPublishedOnline() {
    return (isRunning() && 
      isPublished() && this.multiplayerScope == MultiplayerScope.ONLINE);
  }
  
  public enum MultiplayerScope {
    OFF("off"),
    LAN("lan"),
    ONLINE("online");
    
    private final Component translatable;
    
    private final Tooltip tooltip;
    
    MultiplayerScope(String key) {
      this.translatable = Component.translatable("menu.multiplayerOptions.network." + key);
      this.tooltip = Tooltip.create(Component.translatable("menu.multiplayerOptions.network." + key + ".tooltip"));
    }
    
    public Component getDisplayName() {
      return this.translatable;
    }
    
    public Tooltip getTooltip() {
      return this.tooltip;
    }
  }
}
