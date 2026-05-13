package net.minecraft.client.gui.components.debug;

import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.sounds.SoundBufferLibrary;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

public class DebugEntrySoundCache implements DebugScreenEntry {
  public boolean isAllowed(boolean reducedDebugInfo) {
    return true;
  }
  
  public void display(DebugScreenDisplayer displayer, Level serverOrClientLevel, LevelChunk clientChunk, LevelChunk serverChunk) {
    SoundBufferLibrary.DebugOutput.Counter counter = new SoundBufferLibrary.DebugOutput.Counter();
    Minecraft.getInstance().getSoundManager().getSoundCacheDebugStats(counter);
    displayer.addLine(String.format(Locale.ROOT, "Sound cache: %d buffers, %d MiB", counter.totalCount(), bytesToMegabytes(counter.totalSize())));
  }
  
  private static long bytesToMegabytes(long used) {
    return Mth.ceilLong((double)used / 1024.0D / 1024.0D);
  }
}
