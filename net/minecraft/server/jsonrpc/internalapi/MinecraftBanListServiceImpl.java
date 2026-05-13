package net.minecraft.server.jsonrpc.internalapi;

import java.util.Collection;
import java.util.Objects;
import net.minecraft.server.dedicated.DedicatedServer;
import net.minecraft.server.jsonrpc.JsonRpcLogger;
import net.minecraft.server.jsonrpc.methods.ClientInfo;
import net.minecraft.server.notifications.NotificationManager;
import net.minecraft.server.players.IpBanListEntry;
import net.minecraft.server.players.NameAndId;
import net.minecraft.server.players.UserBanListEntry;

public class MinecraftBanListServiceImpl implements MinecraftBanListService {
  private final NotificationManager notificationManager;
  
  private final JsonRpcLogger jsonrpcLogger;
  
  public MinecraftBanListServiceImpl(NotificationManager notificationManager, JsonRpcLogger jsonrpcLogger) {
    this.notificationManager = notificationManager;
    this.jsonrpcLogger = jsonrpcLogger;
  }
  
  private DedicatedServer server() {
    return Objects.<DedicatedServer>requireNonNull(this.notificationManager.server());
  }
  
  public void addUserBan(UserBanListEntry ban, ClientInfo clientInfo) {
    this.jsonrpcLogger.log(clientInfo, "Add player '{}' to banlist. Reason: '{}'", ban.getDisplayName(), ban.getReasonMessage().getString());
    server().getPlayerList().getBans().add(ban);
  }
  
  public void removeUserBan(NameAndId nameAndId, ClientInfo clientInfo) {
    this.jsonrpcLogger.log(clientInfo, "Remove player '{}' from banlist", nameAndId);
    server().getPlayerList().getBans().remove(nameAndId);
  }
  
  public void clearUserBans(ClientInfo clientInfo) {
    server().getPlayerList().getBans().clear();
  }
  
  public Collection<UserBanListEntry> getUserBanEntries() {
    return server().getPlayerList().getBans().getEntries();
  }
  
  public Collection<IpBanListEntry> getIpBanEntries() {
    return server().getPlayerList().getIpBans().getEntries();
  }
  
  public void addIpBan(IpBanListEntry ipBanEntry, ClientInfo clientInfo) {
    this.jsonrpcLogger.log(clientInfo, "Add ip '{}' to ban list", ipBanEntry.getUser());
    server().getPlayerList().getIpBans().add(ipBanEntry);
  }
  
  public void clearIpBans(ClientInfo clientInfo) {
    this.jsonrpcLogger.log(clientInfo, "Clear ip ban list");
    server().getPlayerList().getIpBans().clear();
  }
  
  public void removeIpBan(String ip, ClientInfo clientInfo) {
    this.jsonrpcLogger.log(clientInfo, "Remove ip '{}' from ban list", ip);
    server().getPlayerList().getIpBans().remove(ip);
  }
}
