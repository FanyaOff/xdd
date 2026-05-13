package net.minecraft.server.notifications;

import com.google.common.collect.Lists;
import java.util.List;
import net.minecraft.server.dedicated.DedicatedServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.IpBanListEntry;
import net.minecraft.server.players.NameAndId;
import net.minecraft.server.players.ServerOpListEntry;
import net.minecraft.server.players.UserBanListEntry;
import net.minecraft.world.level.gamerules.GameRule;

public class NotificationManager implements NotificationService {
  private final List<NotificationService> notificationServices = Lists.newArrayList();
  
  private DedicatedServer server;
  
  public void registerService(NotificationService notificationService) {
    this.notificationServices.add(notificationService);
  }
  
  public void setServer(DedicatedServer server) {
    if (this.server != null)
      throw new IllegalStateException("Server already set"); 
    this.server = server;
  }
  
  public DedicatedServer server() {
    return this.server;
  }
  
  public void playerJoined(ServerPlayer player) {
    this.notificationServices.forEach(notificationService -> notificationService.playerJoined(player));
  }
  
  public void playerLeft(ServerPlayer player) {
    this.notificationServices.forEach(notificationService -> notificationService.playerLeft(player));
  }
  
  public void serverStarted() {
    this.notificationServices.forEach(NotificationService::serverStarted);
  }
  
  public void serverShuttingDown() {
    this.notificationServices.forEach(NotificationService::serverShuttingDown);
  }
  
  public void serverSaveStarted() {
    this.notificationServices.forEach(NotificationService::serverSaveStarted);
  }
  
  public void serverSaveCompleted() {
    this.notificationServices.forEach(NotificationService::serverSaveCompleted);
  }
  
  public void serverActivityOccured() {
    this.notificationServices.forEach(NotificationService::serverActivityOccured);
  }
  
  public void playerOped(ServerOpListEntry operator) {
    this.notificationServices.forEach(notificationService -> notificationService.playerOped(operator));
  }
  
  public void playerDeoped(ServerOpListEntry operator) {
    this.notificationServices.forEach(notificationService -> notificationService.playerDeoped(operator));
  }
  
  public void playerAddedToAllowlist(NameAndId player) {
    this.notificationServices.forEach(notificationService -> notificationService.playerAddedToAllowlist(player));
  }
  
  public void playerRemovedFromAllowlist(NameAndId player) {
    this.notificationServices.forEach(notificationService -> notificationService.playerRemovedFromAllowlist(player));
  }
  
  public void ipBanned(IpBanListEntry ban) {
    this.notificationServices.forEach(notificationService -> notificationService.ipBanned(ban));
  }
  
  public void ipUnbanned(String ip) {
    this.notificationServices.forEach(notificationService -> notificationService.ipUnbanned(ip));
  }
  
  public void playerBanned(UserBanListEntry ban) {
    this.notificationServices.forEach(notificationService -> notificationService.playerBanned(ban));
  }
  
  public void playerUnbanned(NameAndId player) {
    this.notificationServices.forEach(notificationService -> notificationService.playerUnbanned(player));
  }
  
  public <T> void onGameRuleChanged(GameRule<T> gameRule, T value) {
    this.notificationServices.forEach(notificationService -> notificationService.onGameRuleChanged(gameRule, value));
  }
  
  public void statusHeartbeat() {
    this.notificationServices.forEach(NotificationService::statusHeartbeat);
  }
}
