package net.minecraft.client.gui.components.debug;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

public class DebugEntryPostEffect implements DebugScreenEntry {
  public void display(DebugScreenDisplayer displayer, Level serverOrClientLevel, LevelChunk clientChunk, LevelChunk serverChunk) {
    Minecraft minecraft = Minecraft.getInstance();
    Identifier effectId = minecraft.gameRenderer.currentPostEffect();
    if (effectId != null)
      displayer.addLine("Post: " + String.valueOf(effectId)); 
  }
}
