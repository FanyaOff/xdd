package net.minecraft.client.gui.components.debug;

import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

public class DebugEntryNoop implements DebugScreenEntry {
  private final boolean isAllowedWithReducedDebugInfo;
  
  public DebugEntryNoop() {
    this(false);
  }
  
  public DebugEntryNoop(boolean isAllowedWithReducedDebugInfo) {
    this.isAllowedWithReducedDebugInfo = isAllowedWithReducedDebugInfo;
  }
  
  public void display(DebugScreenDisplayer displayer, Level serverOrClientLevel, LevelChunk clientChunk, LevelChunk serverChunk) {}
  
  public boolean isAllowed(boolean reducedDebugInfo) {
    return (this.isAllowedWithReducedDebugInfo || !reducedDebugInfo);
  }
  
  public DebugEntryCategory category() {
    return DebugEntryCategory.RENDERER;
  }
}
