package net.minecraft.client.gui.components.debug;

import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

public class DebugEntrySoundMood implements DebugScreenEntry {
  public void display(DebugScreenDisplayer displayer, Level serverOrClientLevel, LevelChunk clientChunk, LevelChunk serverChunk) {
    Minecraft minecraft = Minecraft.getInstance();
    if (minecraft.player == null)
      return; 
    displayer.addLine(minecraft.getSoundManager().getChannelDebugString() + minecraft.getSoundManager().getChannelDebugString());
  }
}
