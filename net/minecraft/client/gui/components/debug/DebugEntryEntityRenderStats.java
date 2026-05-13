package net.minecraft.client.gui.components.debug;

import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

public class DebugEntryEntityRenderStats implements DebugScreenEntry {
  public void display(DebugScreenDisplayer displayer, Level serverOrClientLevel, LevelChunk clientChunk, LevelChunk serverChunk) {
    String stats = (Minecraft.getInstance()).levelExtractor.entityStatistics();
    if (stats != null)
      displayer.addLine(stats); 
  }
  
  public boolean isAllowed(boolean reducedDebugInfo) {
    return true;
  }
}
