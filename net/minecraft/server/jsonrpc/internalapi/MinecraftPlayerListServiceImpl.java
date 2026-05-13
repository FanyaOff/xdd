package net.minecraft.server.jsonrpc.internalapi;

import com.mojang.authlib.yggdrasil.ProfileResult;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.server.dedicated.DedicatedServer;
import net.minecraft.server.jsonrpc.JsonRpcLogger;
import net.minecraft.server.jsonrpc.methods.ClientInfo;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.notifications.NotificationManager;
import net.minecraft.server.players.NameAndId;

public class MinecraftPlayerListServiceImpl implements MinecraftPlayerListService {
  private final NotificationManager notificationManager;
  
  private final JsonRpcLogger jsonRpcLogger;
  
  public MinecraftPlayerListServiceImpl(NotificationManager notificationManager, JsonRpcLogger jsonRpcLogger) {
    this.notificationManager = notificationManager;
    this.jsonRpcLogger = jsonRpcLogger;
  }
  
  private DedicatedServer server() {
    return Objects.<DedicatedServer>requireNonNull(this.notificationManager.server());
  }
  
  public List<ServerPlayer> getPlayers() {
    return server().getPlayerList().getPlayers();
  }
  
  public ServerPlayer getPlayer(UUID uuid) {
    return server().getPlayerList().getPlayer(uuid);
  }
  
  public Optional<NameAndId> fetchUserByName(String name) {
    return server().services().nameToIdCache().get(name);
  }
  
  public Optional<NameAndId> fetchUserById(UUID id) {
    return Optional.<ProfileResult>ofNullable(server().services().sessionService().fetchProfile(id, true))
      .map(profile -> new NameAndId(profile.profile()));
  }
  
  public Optional<NameAndId> getCachedUserById(UUID id) {
    return server().services().nameToIdCache().get(id);
  }
  
  public Optional<ServerPlayer> getPlayer(Optional<UUID> id, Optional<String> name) {
    if (id.isPresent())
      return Optional.ofNullable(server().getPlayerList().getPlayer(id.get())); 
    if (name.isPresent())
      return Optional.ofNullable(server().getPlayerList().getPlayerByName(name.get())); 
    return Optional.empty();
  }
  
  public List<ServerPlayer> getPlayersWithAddress(String ip) {
    return server().getPlayerList().getPlayersWithAddress(ip);
  }
  
  public void remove(ServerPlayer serverPlayer, ClientInfo clientInfo) {
    server().getPlayerList().remove(serverPlayer);
    this.jsonRpcLogger.log(clientInfo, "Remove player '{}'", serverPlayer.getPlainTextName());
  }
  
  public ServerPlayer getPlayerByName(String name) {
    return server().getPlayerList().getPlayerByName(name);
  }
}
