package net.minecraft.server.dedicated;

import com.mojang.logging.LogUtils;
import java.io.IOException;
import net.minecraft.core.LayeredRegistryAccess;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.RegistryLayer;
import net.minecraft.server.players.NameAndId;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.level.storage.PlayerDataStorage;
import org.slf4j.Logger;

public class DedicatedPlayerList extends PlayerList {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  public DedicatedPlayerList(DedicatedServer server, LayeredRegistryAccess<RegistryLayer> registries, PlayerDataStorage playerDataStorage) {
    super(server, registries, playerDataStorage, server.notificationManager());
    setViewDistance(server.viewDistance());
    setSimulationDistance(server.simulationDistance());
    loadUserBanList();
    saveUserBanList();
    loadIpBanList();
    saveIpBanList();
    loadOps();
    loadWhiteList();
    saveOps();
    if (!getWhiteList().getFile().exists())
      saveWhiteList(); 
  }
  
  public void reloadWhiteList() {
    loadWhiteList();
  }
  
  private void saveIpBanList() {
    try {
      getIpBans().save();
    } catch (IOException e) {
      LOGGER.warn("Failed to save ip banlist: ", (Throwable)e);
    } 
  }
  
  private void saveUserBanList() {
    try {
      getBans().save();
    } catch (IOException e) {
      LOGGER.warn("Failed to save user banlist: ", (Throwable)e);
    } 
  }
  
  private void loadIpBanList() {
    try {
      getIpBans().load();
    } catch (IOException e) {
      LOGGER.warn("Failed to load ip banlist: ", (Throwable)e);
    } 
  }
  
  private void loadUserBanList() {
    try {
      getBans().load();
    } catch (IOException e) {
      LOGGER.warn("Failed to load user banlist: ", (Throwable)e);
    } 
  }
  
  private void loadOps() {
    try {
      getOps().load();
    } catch (Exception e) {
      LOGGER.warn("Failed to load operators list: ", (Throwable)e);
    } 
  }
  
  private void saveOps() {
    try {
      getOps().save();
    } catch (Exception e) {
      LOGGER.warn("Failed to save operators list: ", (Throwable)e);
    } 
  }
  
  private void loadWhiteList() {
    try {
      getWhiteList().load();
    } catch (Exception e) {
      LOGGER.warn("Failed to load white-list: ", (Throwable)e);
    } 
  }
  
  private void saveWhiteList() {
    try {
      getWhiteList().save();
    } catch (Exception e) {
      LOGGER.warn("Failed to save white-list: ", (Throwable)e);
    } 
  }
  
  public boolean isWhiteListed(NameAndId nameAndId) {
    return (!isUsingWhitelist() || isOp(nameAndId) || getWhiteList().isWhiteListed(nameAndId));
  }
  
  public DedicatedServer getServer() {
    return (DedicatedServer)super.getServer();
  }
  
  public boolean canBypassPlayerLimit(NameAndId nameAndId) {
    return getOps().canBypassPlayerLimit(nameAndId);
  }
}
