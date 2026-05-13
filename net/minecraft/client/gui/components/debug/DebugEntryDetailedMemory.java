package net.minecraft.client.gui.components.debug;

import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.lang.management.MemoryUsage;
import java.util.List;
import java.util.Locale;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

public class DebugEntryDetailedMemory implements DebugScreenEntry {
  private static final Identifier GROUP = Identifier.withDefaultNamespace("memory");
  
  private final MemoryMXBean memoryBean = ManagementFactory.getMemoryMXBean();
  
  public void display(DebugScreenDisplayer displayer, Level serverOrClientLevel, LevelChunk clientChunk, LevelChunk serverChunk) {
    displayer.addToGroup(GROUP, List.of(
          printMemoryUsage(this.memoryBean.getHeapMemoryUsage(), "heap"), 
          printMemoryUsage(this.memoryBean.getNonHeapMemoryUsage(), "non-heap")));
  }
  
  private static long bytesToMebibytes(long used) {
    return used / 1024L / 1024L;
  }
  
  private static String printMemoryUsage(MemoryUsage memoryUsage, String type) {
    return String.format(Locale.ROOT, "Memory (%s): i=%03dMiB u=%03dMiB c=%03dMiB m=%03dMiB", type, 
        
        bytesToMebibytes(memoryUsage.getInit()), 
        bytesToMebibytes(memoryUsage.getUsed()), 
        bytesToMebibytes(memoryUsage.getCommitted()), 
        bytesToMebibytes(memoryUsage.getMax()));
  }
  
  public boolean isAllowed(boolean reducedDebugInfo) {
    return true;
  }
}
