package net.minecraft.server.jsonrpc.internalapi;

import java.util.Collection;
import java.util.Objects;
import net.minecraft.server.dedicated.DedicatedServer;
import net.minecraft.server.jsonrpc.JsonRpcLogger;
import net.minecraft.server.jsonrpc.methods.ClientInfo;
import net.minecraft.server.notifications.NotificationManager;
import net.minecraft.server.players.NameAndId;
import net.minecraft.server.players.UserWhiteListEntry;

public class MinecraftAllowListServiceImpl implements MinecraftAllowListService {
  private final NotificationManager notificationManager;
  
  private final JsonRpcLogger jsonrpcLogger;
  
  public MinecraftAllowListServiceImpl(NotificationManager notificationManager, JsonRpcLogger jsonrpcLogger) {
    this.notificationManager = notificationManager;
    this.jsonrpcLogger = jsonrpcLogger;
  }
  
  private DedicatedServer server() {
    return Objects.<DedicatedServer>requireNonNull(this.notificationManager.server());
  }
  
  public Collection<UserWhiteListEntry> getEntries() {
    return server().getPlayerList().getWhiteList().getEntries();
  }
  
  public boolean add(UserWhiteListEntry infos, ClientInfo clientInfo) {
    this.jsonrpcLogger.log(clientInfo, "Add player '{}' to allowlist", infos.getUser());
    return server().getPlayerList().getWhiteList().add(infos);
  }
  
  public void clear(ClientInfo clientInfo) {
    this.jsonrpcLogger.log(clientInfo, "Clear allowlist");
    server().getPlayerList().getWhiteList().clear();
  }
  
  public void remove(NameAndId nameAndId, ClientInfo clientInfo) {
    this.jsonrpcLogger.log(clientInfo, "Remove player '{}' from allowlist", nameAndId);
    server().getPlayerList().getWhiteList().remove(nameAndId);
  }
  
  public void kickUnlistedPlayers(ClientInfo clientInfo) {
    this.jsonrpcLogger.log(clientInfo, "Kick unlisted players");
    server().kickUnlistedPlayers();
  }
}
