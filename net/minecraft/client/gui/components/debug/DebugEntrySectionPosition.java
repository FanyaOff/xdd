package net.minecraft.client.gui.components.debug;

import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

public class DebugEntrySectionPosition implements DebugScreenEntry {
  public void display(DebugScreenDisplayer displayer, Level serverOrClientLevel, LevelChunk clientChunk, LevelChunk serverChunk) {
    Minecraft minecraft = Minecraft.getInstance();
    Entity entity = minecraft.getCameraEntity();
    if (entity == null)
      return; 
    BlockPos feetPos = minecraft.getCameraEntity().blockPosition();
    displayer.addToGroup(DebugEntryPosition.GROUP, String.format(Locale.ROOT, "Section-relative: %02d %02d %02d", Integer.valueOf(feetPos.getX() & 0xF), Integer.valueOf(feetPos.getY() & 0xF), Integer.valueOf(feetPos.getZ() & 0xF)));
  }
  
  public boolean isAllowed(boolean reducedDebugInfo) {
    return true;
  }
}
