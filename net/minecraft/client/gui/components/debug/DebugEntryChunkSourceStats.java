package net.minecraft.client.gui.components.debug;

import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

public class DebugEntryChunkSourceStats implements DebugScreenEntry {
  public void display(DebugScreenDisplayer displayer, Level serverOrClientLevel, LevelChunk clientChunk, LevelChunk serverChunk) {
    Minecraft minecraft = Minecraft.getInstance();
    if (minecraft.level != null)
      displayer.addLine(minecraft.level.gatherChunkSourceStats()); 
    if (serverOrClientLevel != null && serverOrClientLevel != minecraft.level)
      displayer.addLine(serverOrClientLevel.gatherChunkSourceStats()); 
  }
  
  public boolean isAllowed(boolean reducedDebugInfo) {
    return true;
  }
}
