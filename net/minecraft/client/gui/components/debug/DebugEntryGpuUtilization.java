package net.minecraft.client.gui.components.debug;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

public class DebugEntryGpuUtilization implements DebugScreenEntry {
  public void display(DebugScreenDisplayer displayer, Level serverOrClientLevel, LevelChunk clientChunk, LevelChunk serverChunk) {
    Minecraft minecraft = Minecraft.getInstance();
    String gpuUtilizationString = "GPU: " + ((minecraft.getGpuUtilization() > 100.0D) ? (String.valueOf(ChatFormatting.RED) + "100%") : ("" + Math.round(minecraft.getGpuUtilization()) + "%"));
    displayer.addLine(gpuUtilizationString);
  }
  
  public boolean isAllowed(boolean reducedDebugInfo) {
    return true;
  }
}
