package net.minecraft.server.jsonrpc.internalapi;

import java.util.Objects;
import net.minecraft.server.dedicated.DedicatedServer;
import net.minecraft.server.jsonrpc.JsonRpcLogger;
import net.minecraft.server.jsonrpc.methods.ClientInfo;
import net.minecraft.server.notifications.NotificationManager;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameType;

public class MinecraftServerSettingsServiceImpl implements MinecraftServerSettingsService {
  private final NotificationManager notificationManager;
  
  private final JsonRpcLogger jsonrpcLogger;
  
  public MinecraftServerSettingsServiceImpl(NotificationManager notificationManager, JsonRpcLogger jsonrpcLogger) {
    this.notificationManager = notificationManager;
    this.jsonrpcLogger = jsonrpcLogger;
  }
  
  private DedicatedServer server() {
    return Objects.<DedicatedServer>requireNonNull(this.notificationManager.server());
  }
  
  public boolean isAutoSave() {
    return server().isAutoSave();
  }
  
  public boolean setAutoSave(boolean enabled, ClientInfo clientInfo) {
    this.jsonrpcLogger.log(clientInfo, "Update autosave from {} to {}", isAutoSave(), enabled);
    server().setAutoSave(enabled);
    return isAutoSave();
  }
  
  public Difficulty getDifficulty() {
    return server().getWorldData().getDifficulty();
  }
  
  public Difficulty setDifficulty(Difficulty difficulty, ClientInfo clientInfo) {
    this.jsonrpcLogger.log(clientInfo, "Update difficulty from '{}' to '{}'", getDifficulty(), difficulty);
    server().setDifficulty(difficulty);
    return getDifficulty();
  }
  
  public boolean isEnforceWhitelist() {
    return server().isEnforceWhitelist();
  }
  
  public boolean setEnforceWhitelist(boolean enforce, ClientInfo clientInfo) {
    this.jsonrpcLogger.log(clientInfo, "Update enforce allowlist from {} to {}", isEnforceWhitelist(), enforce);
    server().setEnforceWhitelist(enforce);
    server().kickUnlistedPlayers();
    return isEnforceWhitelist();
  }
  
  public boolean isUsingWhitelist() {
    return server().isUsingWhitelist();
  }
  
  public boolean setUsingWhitelist(boolean use, ClientInfo clientInfo) {
    this.jsonrpcLogger.log(clientInfo, "Update using allowlist from {} to {}", isUsingWhitelist(), use);
    server().setUsingWhitelist(use);
    server().kickUnlistedPlayers();
    return isUsingWhitelist();
  }
  
  public int getMaxPlayers() {
    return server().getMaxPlayers();
  }
  
  public int setMaxPlayers(int maxPlayers, ClientInfo clientInfo) {
    this.jsonrpcLogger.log(clientInfo, "Update max players from {} to {}", getMaxPlayers(), maxPlayers);
    server().setMaxPlayers(maxPlayers);
    return getMaxPlayers();
  }
  
  public int getPauseWhenEmptySeconds() {
    return server().pauseWhenEmptySeconds();
  }
  
  public int setPauseWhenEmptySeconds(int emptySeconds, ClientInfo clientInfo) {
    this.jsonrpcLogger.log(clientInfo, "Update pause when empty from {} seconds to {} seconds", getPauseWhenEmptySeconds(), emptySeconds);
    server().setPauseWhenEmptySeconds(emptySeconds);
    return getPauseWhenEmptySeconds();
  }
  
  public int getPlayerIdleTimeout() {
    return server().playerIdleTimeout();
  }
  
  public int setPlayerIdleTimeout(int idleTime, ClientInfo clientInfo) {
    this.jsonrpcLogger.log(clientInfo, "Update player idle timeout from {} minutes to {} minutes", getPlayerIdleTimeout(), idleTime);
    server().setPlayerIdleTimeout(idleTime);
    return getPlayerIdleTimeout();
  }
  
  public boolean allowFlight() {
    return server().allowFlight();
  }
  
  public boolean setAllowFlight(boolean allow, ClientInfo clientInfo) {
    this.jsonrpcLogger.log(clientInfo, "Update allow flight from {} to {}", allowFlight(), allow);
    server().setAllowFlight(allow);
    return allowFlight();
  }
  
  public int getSpawnProtectionRadius() {
    return server().spawnProtectionRadius();
  }
  
  public int setSpawnProtectionRadius(int spawnProtection, ClientInfo clientInfo) {
    this.jsonrpcLogger.log(clientInfo, "Update spawn protection radius from {} to {}", getSpawnProtectionRadius(), spawnProtection);
    server().setSpawnProtectionRadius(spawnProtection);
    return getSpawnProtectionRadius();
  }
  
  public String getMotd() {
    return server().getMotd();
  }
  
  public String setMotd(String motd, ClientInfo clientInfo) {
    this.jsonrpcLogger.log(clientInfo, "Update MOTD from '{}' to '{}'", getMotd(), motd);
    server().setMotd(motd);
    return getMotd();
  }
  
  public boolean forceGameMode() {
    return server().forceGameMode();
  }
  
  public boolean setForceGameMode(boolean force, ClientInfo clientInfo) {
    this.jsonrpcLogger.log(clientInfo, "Update force game mode from {} to {}", forceGameMode(), force);
    server().setForceGameMode(force);
    return forceGameMode();
  }
  
  public GameType getGameMode() {
    return server().gameMode();
  }
  
  public GameType setGameMode(GameType gameMode, ClientInfo clientInfo) {
    this.jsonrpcLogger.log(clientInfo, "Update game mode from '{}' to '{}'", getGameMode(), gameMode);
    server().setGameMode(gameMode);
    return getGameMode();
  }
  
  public int getViewDistance() {
    return server().viewDistance();
  }
  
  public int setViewDistance(int viewDistance, ClientInfo clientInfo) {
    this.jsonrpcLogger.log(clientInfo, "Update view distance from {} to {}", getViewDistance(), viewDistance);
    server().setViewDistance(viewDistance);
    return getViewDistance();
  }
  
  public int getSimulationDistance() {
    return server().simulationDistance();
  }
  
  public int setSimulationDistance(int simulationDistance, ClientInfo clientInfo) {
    this.jsonrpcLogger.log(clientInfo, "Update simulation distance from {} to {}", getSimulationDistance(), simulationDistance);
    server().setSimulationDistance(simulationDistance);
    return getSimulationDistance();
  }
  
  public boolean acceptsTransfers() {
    return server().acceptsTransfers();
  }
  
  public boolean setAcceptsTransfers(boolean accept, ClientInfo clientInfo) {
    this.jsonrpcLogger.log(clientInfo, "Update accepts transfers from {} to {}", acceptsTransfers(), accept);
    server().setAcceptsTransfers(accept);
    return acceptsTransfers();
  }
  
  public int getStatusHeartbeatInterval() {
    return server().statusHeartbeatInterval();
  }
  
  public int setStatusHeartbeatInterval(int statusHeartbeatInterval, ClientInfo clientInfo) {
    if (server().setStatusHeartbeatInterval(statusHeartbeatInterval)) {
      this.jsonrpcLogger.log(clientInfo, "Updated status heartbeat interval from {} to {}", getStatusHeartbeatInterval(), statusHeartbeatInterval);
    } else {
      this.jsonrpcLogger.log(clientInfo, "The heartbeat interval was not updated to the new value of {} seconds as the json rpc server is null or a pre-existing heartbeat failed to get canceled", statusHeartbeatInterval);
    } 
    return getStatusHeartbeatInterval();
  }
  
  public LevelBasedPermissionSet getOperatorUserPermissions() {
    return server().operatorUserPermissions();
  }
  
  public LevelBasedPermissionSet setOperatorUserPermissions(LevelBasedPermissionSet permissions, ClientInfo clientInfo) {
    this.jsonrpcLogger.log(clientInfo, "Update operator user permission level from {} to {}", getOperatorUserPermissions(), permissions.level());
    server().setOperatorUserPermissions(permissions);
    return getOperatorUserPermissions();
  }
  
  public boolean hidesOnlinePlayers() {
    return server().hidesOnlinePlayers();
  }
  
  public boolean setHidesOnlinePlayers(boolean hide, ClientInfo clientInfo) {
    this.jsonrpcLogger.log(clientInfo, "Update hides online players from {} to {}", hidesOnlinePlayers(), hide);
    server().setHidesOnlinePlayers(hide);
    return hidesOnlinePlayers();
  }
  
  public boolean repliesToStatus() {
    return server().repliesToStatus();
  }
  
  public boolean setRepliesToStatus(boolean enable, ClientInfo clientInfo) {
    this.jsonrpcLogger.log(clientInfo, "Update replies to status from {} to {}", repliesToStatus(), enable);
    server().setRepliesToStatus(enable);
    return repliesToStatus();
  }
  
  public int getEntityBroadcastRangePercentage() {
    return server().entityBroadcastRangePercentage();
  }
  
  public int setEntityBroadcastRangePercentage(int percentage, ClientInfo clientInfo) {
    this.jsonrpcLogger.log(clientInfo, "Update entity broadcast range percentage from {}% to {}%", getEntityBroadcastRangePercentage(), percentage);
    server().setEntityBroadcastRangePercentage(percentage);
    return getEntityBroadcastRangePercentage();
  }
}
