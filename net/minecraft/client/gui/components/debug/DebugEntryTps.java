package net.minecraft.client.gui.components.debug;

import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.Connection;
import net.minecraft.server.ServerTickRateManager;
import net.minecraft.world.TickRateManager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

public class DebugEntryTps implements DebugScreenEntry {
  public void display(DebugScreenDisplayer displayer, Level serverOrClientLevel, LevelChunk clientChunk, LevelChunk serverChunk) {
    String str1, tps;
    Minecraft minecraft = Minecraft.getInstance();
    IntegratedServer server = minecraft.getSingleplayerServer();
    ClientPacketListener connectionListener = minecraft.getConnection();
    if (connectionListener == null || serverOrClientLevel == null)
      return; 
    Connection connection = connectionListener.getConnection();
    float averageSentPackets = connection.getAverageSentPackets();
    float averageReceivedPackets = connection.getAverageReceivedPackets();
    TickRateManager tickRateManager = serverOrClientLevel.tickRateManager();
    if (tickRateManager.isSteppingForward()) {
      str1 = " (frozen - stepping)";
    } else if (tickRateManager.isFrozen()) {
      str1 = " (frozen)";
    } else {
      str1 = "";
    } 
    if (server != null) {
      ServerTickRateManager serverTickRateManager = server.tickRateManager();
      boolean isSpriting = serverTickRateManager.isSprinting();
      if (isSpriting)
        str1 = " (sprinting)"; 
      String tpsTarget = isSpriting ? "-" : String.format(Locale.ROOT, "%.1f", tickRateManager.millisecondsPerTick());
      tps = String.format(Locale.ROOT, "Integrated server @ %.1f/%s ms%s, %.0f tx, %.0f rx", server.getCurrentSmoothedTickTime(), tpsTarget, str1, averageSentPackets, averageReceivedPackets);
    } else {
      tps = String.format(Locale.ROOT, "\"%s\" server%s, %.0f tx, %.0f rx", connectionListener.serverBrand(), str1, averageSentPackets, averageReceivedPackets);
    } 
    displayer.addLine(tps);
  }
  
  public boolean isAllowed(boolean reducedDebugInfo) {
    return true;
  }
}
