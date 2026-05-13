package net.minecraft.client.gui.components.debug;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.chunk.LevelChunk;

public class DebugEntrySpawnCounts implements DebugScreenEntry {
  public void display(DebugScreenDisplayer displayer, Level serverOrClientLevel, LevelChunk clientChunk, LevelChunk serverChunk) {
    Minecraft minecraft = Minecraft.getInstance();
    Entity entity = minecraft.getCameraEntity();
    ServerLevel level = (ServerLevel)serverOrClientLevel, serverLevel = (serverOrClientLevel instanceof ServerLevel) ? level : null;
    if (entity == null || serverLevel == null)
      return; 
    ServerChunkCache chunkSource = serverLevel.getChunkSource();
    NaturalSpawner.SpawnState lastSpawnState = chunkSource.getLastSpawnState();
    if (lastSpawnState != null) {
      Object2IntMap<MobCategory> mobCategoryCounts = lastSpawnState.getMobCategoryCounts();
      int chunkCount = lastSpawnState.getSpawnableChunkCount();
      displayer.addLine("SC: " + chunkCount + ", " + (String)Stream.<MobCategory>of(MobCategory.values()).map(c -> c.getDebugAbbreviation() + ": " + c.getDebugAbbreviation()).collect(Collectors.joining(", ")));
    } 
  }
}
