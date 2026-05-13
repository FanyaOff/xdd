package net.minecraft.client.server;

import java.net.SocketAddress;
import net.minecraft.core.LayeredRegistryAccess;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.RegistryLayer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.players.NameAndId;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.level.storage.PlayerDataStorage;

public class IntegratedPlayerList extends PlayerList {
  public IntegratedPlayerList(IntegratedServer server, LayeredRegistryAccess<RegistryLayer> registryHolder, PlayerDataStorage playerDataStorage) {
    super(server, registryHolder, playerDataStorage, server.notificationManager());
    setViewDistance(10);
  }
  
  public Component canPlayerLogin(SocketAddress address, NameAndId nameAndId) {
    if (getServer().isSingleplayerOwner(nameAndId) && getPlayerByName(nameAndId.name()) != null)
      return Component.translatable("multiplayer.disconnect.name_taken"); 
    return super.canPlayerLogin(address, nameAndId);
  }
  
  public void placeNewPlayer(Connection connection, ServerPlayer player, CommonListenerCookie cookie) {
    super.placeNewPlayer(connection, player, cookie);
    getServer().onPlayerListChanged();
  }
  
  public void remove(ServerPlayer player) {
    super.remove(player);
    getServer().onPlayerListChanged();
  }
  
  public IntegratedServer getServer() {
    return (IntegratedServer)super.getServer();
  }
}
