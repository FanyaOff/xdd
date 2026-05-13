package net.minecraft.server.jsonrpc.internalapi;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.dedicated.DedicatedServer;
import net.minecraft.server.jsonrpc.JsonRpcLogger;
import net.minecraft.server.jsonrpc.methods.ClientInfo;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.notifications.NotificationManager;
import net.minecraft.world.entity.player.Player;

public class MinecraftServerStateServiceImpl implements MinecraftServerStateService {
  private final NotificationManager notificationManager;
  
  private final JsonRpcLogger jsonrpcLogger;
  
  public MinecraftServerStateServiceImpl(NotificationManager notificationManager, JsonRpcLogger jsonrpcLogger) {
    this.notificationManager = notificationManager;
    this.jsonrpcLogger = jsonrpcLogger;
  }
  
  private DedicatedServer server() {
    return Objects.<DedicatedServer>requireNonNull(this.notificationManager.server());
  }
  
  public boolean isReady() {
    MinecraftServer server = this.notificationManager.server();
    return (server != null && server.isReady());
  }
  
  public boolean saveEverything(boolean suppressLogs, boolean flush, boolean force, ClientInfo clientInfo) {
    this.jsonrpcLogger.log(clientInfo, "Save everything. SuppressLogs: {}, flush: {}, force: {}", suppressLogs, flush, force);
    return server().saveEverything(suppressLogs, flush, force);
  }
  
  public void halt(boolean waitForShutdown, ClientInfo clientInfo) {
    this.jsonrpcLogger.log(clientInfo, "Halt server. WaitForShutdown: {}", waitForShutdown);
    server().halt(waitForShutdown);
  }
  
  public void sendSystemMessage(Component message, ClientInfo clientInfo) {
    this.jsonrpcLogger.log(clientInfo, "Send system message: '{}'", message.getString());
    server().sendSystemMessage(message);
  }
  
  public void sendSystemMessage(Component message, boolean overlay, Collection<ServerPlayer> players, ClientInfo clientInfo) {
    List<String> playerNames = players.stream().map(Player::getPlainTextName).toList();
    this.jsonrpcLogger.log(clientInfo, "Send system message to '{}' players (overlay: {}): '{}'", playerNames.size(), overlay, message.getString());
    for (ServerPlayer player : players) {
      if (overlay) {
        player.sendOverlayMessage(message);
        continue;
      } 
      player.sendSystemMessage(message);
    } 
  }
  
  public void broadcastSystemMessage(Component message, boolean overlay, ClientInfo clientInfo) {
    this.jsonrpcLogger.log(clientInfo, "Broadcast system message (overlay: {}): '{}'", overlay, message.getString());
    for (ServerPlayer player : server().getPlayerList().getPlayers()) {
      if (overlay) {
        player.sendOverlayMessage(message);
        continue;
      } 
      player.sendSystemMessage(message);
    } 
  }
}
