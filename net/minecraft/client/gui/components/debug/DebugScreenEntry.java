package net.minecraft.client.gui.components.debug;

import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

public interface DebugScreenEntry {
  void display(DebugScreenDisplayer paramDebugScreenDisplayer, Level paramLevel, LevelChunk paramLevelChunk1, LevelChunk paramLevelChunk2);
  
  default boolean isAllowed(boolean reducedDebugInfo) {
    return !reducedDebugInfo;
  }
  
  default DebugEntryCategory category() {
    return DebugEntryCategory.SCREEN_TEXT;
  }
}
