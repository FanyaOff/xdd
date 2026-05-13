package net.minecraft.server.jsonrpc.internalapi;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.minecraft.server.jsonrpc.methods.ClientInfo;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.NameAndId;
import net.minecraft.util.Util;

public interface MinecraftPlayerListService {
  default CompletableFuture<Optional<NameAndId>> getUser(Optional<UUID> id, Optional<String> name) {
    if (id.isPresent()) {
      Optional<NameAndId> nameAndId = getCachedUserById(id.get());
      if (nameAndId.isPresent())
        return CompletableFuture.completedFuture(nameAndId); 
      return CompletableFuture.supplyAsync(() -> fetchUserById(id.get()), Util.nonCriticalIoPool());
    } 
    if (name.isPresent())
      return CompletableFuture.supplyAsync(() -> fetchUserByName(name.get()), Util.nonCriticalIoPool()); 
    return CompletableFuture.completedFuture(Optional.empty());
  }
  
  List<ServerPlayer> getPlayers();
  
  ServerPlayer getPlayer(UUID paramUUID);
  
  Optional<NameAndId> fetchUserByName(String paramString);
  
  Optional<NameAndId> fetchUserById(UUID paramUUID);
  
  Optional<NameAndId> getCachedUserById(UUID paramUUID);
  
  Optional<ServerPlayer> getPlayer(Optional<UUID> paramOptional, Optional<String> paramOptional1);
  
  List<ServerPlayer> getPlayersWithAddress(String paramString);
  
  ServerPlayer getPlayerByName(String paramString);
  
  void remove(ServerPlayer paramServerPlayer, ClientInfo paramClientInfo);
}
