package net.minecraft.client.gui.components.debug;

import net.minecraft.core.Holder;
import net.minecraft.world.clock.ClockManager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.timeline.Timeline;
import net.minecraft.world.timeline.Timelines;

public class DebugEntryDayCount implements DebugScreenEntry {
  public void display(DebugScreenDisplayer displayer, Level serverOrClientLevel, LevelChunk clientChunk, LevelChunk serverChunk) {
    if (serverOrClientLevel != null) {
      ClockManager clockManager = serverOrClientLevel.clockManager();
      serverOrClientLevel.registryAccess().<Timeline>get(Timelines.OVERWORLD_DAY).ifPresent(timeline -> 
          displayer.addLine("Day #" + timeline.value().getPeriodCount(clockManager)));
    } 
  }
}
