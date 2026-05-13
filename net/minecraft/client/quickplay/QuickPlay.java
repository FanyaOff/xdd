package net.minecraft.client.quickplay;

import com.mojang.logging.LogUtils;
import com.mojang.realmsclient.RealmsMainScreen;
import com.mojang.realmsclient.client.RealmsClient;
import com.mojang.realmsclient.dto.RealmsServer;
import com.mojang.realmsclient.dto.RealmsServerList;
import com.mojang.realmsclient.exception.RealmsServiceException;
import com.mojang.realmsclient.gui.screens.RealmsLongRunningMcoTaskScreen;
import com.mojang.realmsclient.util.task.GetServerDetailsTask;
import com.mojang.realmsclient.util.task.LongRunningTask;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.main.GameConfig;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerList;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringUtil;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.storage.LevelSummary;
import org.slf4j.Logger;

public class QuickPlay {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  public static final Component ERROR_TITLE = Component.translatable("quickplay.error.title");
  
  private static final Component INVALID_IDENTIFIER = Component.translatable("quickplay.error.invalid_identifier");
  
  private static final Component REALM_CONNECT = Component.translatable("quickplay.error.realm_connect");
  
  private static final Component REALM_PERMISSION = Component.translatable("quickplay.error.realm_permission");
  
  private static final Component TO_TITLE = Component.translatable("gui.toTitle");
  
  private static final Component TO_WORLD_LIST = Component.translatable("gui.toWorld");
  
  private static final Component TO_REALMS_LIST = Component.translatable("gui.toRealms");
  
  public static void connect(Minecraft minecraft, GameConfig.QuickPlayVariant quickPlayVariant, RealmsClient realmsClient) {
    assert false : "Decompilation failed at line #46 -> offsets [0]";
    assert false : "Decompilation failed at line #47 -> offsets [9]";
    assert false : "Decompilation failed at line #48 -> offsets [19]";
    assert false : "Decompilation failed at line #49 -> offsets [33]";
    assert false : "Decompilation failed at line #52 -> offsets [34]";
    assert false : "Decompilation failed at line #53 -> offsets [94]";
    assert false : "Decompilation failed at line #54 -> offsets [112]";
    assert false : "Decompilation failed at line #55 -> offsets [131]";
    assert false : "Decompilation failed at line #56 -> offsets [137]";
    assert false : "Decompilation failed at line #57 -> offsets [144]";
    assert false : "Decompilation failed at line #58 -> offsets [152]";
    assert false : "Decompilation failed at line #60 -> offsets [161]";
    assert false : "Decompilation failed at line #61 -> offsets [167]";
    assert false : "Decompilation failed at line #62 -> offsets [170]";
    assert false : "Decompilation failed at line #63 -> offsets [176]";
    assert false : "Decompilation failed at line #64 -> offsets [186]";
    assert false : "Decompilation failed at line #67 -> offsets [200]";
  }
  
  private static String getLatestSingleplayerWorld(LevelStorageSource levelSource) {
    try {
      List<LevelSummary> levels = levelSource.loadLevelSummaries(levelSource.findLevelCandidates()).get();
      if (levels.isEmpty()) {
        LOGGER.warn("no latest singleplayer world found");
        return null;
      } 
      return levels.getFirst().getLevelId();
    } catch (InterruptedException|java.util.concurrent.ExecutionException e) {
      LOGGER.error("failed to load singleplayer world summaries", (Throwable)e);
      return null;
    } 
  }
  
  private static void joinSingleplayerWorld(Minecraft minecraft, String identifier) {
    if (StringUtil.isBlank(identifier) || !minecraft.getLevelSource().levelExists(identifier)) {
      Screen parent = new SelectWorldScreen(new TitleScreen());
      minecraft.gui.setScreen(new DisconnectedScreen(parent, ERROR_TITLE, INVALID_IDENTIFIER, TO_WORLD_LIST));
      return;
    } 
    minecraft.createWorldOpenFlows().openWorld(identifier, () -> minecraft.gui.setScreen(new TitleScreen()));
  }
  
  private static void joinMultiplayerWorld(Minecraft minecraft, String serverAddressString) {
    ServerList servers = new ServerList(minecraft);
    servers.load();
    ServerData serverData = servers.get(serverAddressString);
    if (serverData == null) {
      serverData = new ServerData(I18n.get("selectServer.defaultName"), serverAddressString, ServerData.Type.OTHER);
      servers.add(serverData, true);
      servers.save();
    } 
    ServerAddress serverAddress = ServerAddress.parseString(serverAddressString);
    ConnectScreen.startConnecting(new JoinMultiplayerScreen(new TitleScreen()), minecraft, serverAddress, serverData, true, null);
  }
  
  private static void joinRealmsWorld(Minecraft minecraft, RealmsClient realmsClient, String identifier) {
    long realmId;
    RealmsServerList realmsServerList;
    try {
      realmId = Long.parseLong(identifier);
      realmsServerList = realmsClient.listRealms();
    } catch (NumberFormatException e) {
      Screen parent = new RealmsMainScreen(new TitleScreen());
      minecraft.gui.setScreen(new DisconnectedScreen(parent, ERROR_TITLE, INVALID_IDENTIFIER, TO_REALMS_LIST));
      return;
    } catch (RealmsServiceException e) {
      Screen parent = new TitleScreen();
      minecraft.gui.setScreen(new DisconnectedScreen(parent, ERROR_TITLE, REALM_CONNECT, TO_TITLE));
      return;
    } 
    RealmsServer server = realmsServerList.servers().stream().filter(realmsServer -> (realmsServer.id == realmId)).findFirst().orElse(null);
    if (server == null) {
      Screen parent = new RealmsMainScreen(new TitleScreen());
      minecraft.gui.setScreen(new DisconnectedScreen(parent, ERROR_TITLE, REALM_PERMISSION, TO_REALMS_LIST));
      return;
    } 
    TitleScreen titleScreen = new TitleScreen();
    minecraft.gui.setScreen(new RealmsLongRunningMcoTaskScreen(titleScreen, new LongRunningTask[] { new GetServerDetailsTask(titleScreen, server) }));
  }
}
