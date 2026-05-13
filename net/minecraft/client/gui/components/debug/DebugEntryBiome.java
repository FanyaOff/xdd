package net.minecraft.client.gui.components.debug;

import java.util.List;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.LevelChunk;

public class DebugEntryBiome implements DebugScreenEntry {
  private static final Identifier GROUP = Identifier.withDefaultNamespace("biome");
  
  public void display(DebugScreenDisplayer displayer, Level serverOrClientLevel, LevelChunk clientChunk, LevelChunk serverChunk) {
    Minecraft minecraft = Minecraft.getInstance();
    Entity entity = minecraft.getCameraEntity();
    if (entity == null || minecraft.level == null)
      return; 
    BlockPos feetPos = entity.blockPosition();
    if (minecraft.level.isInsideBuildHeight(feetPos.getY()))
      if (SharedConstants.DEBUG_SHOW_SERVER_DEBUG_VALUES && serverOrClientLevel instanceof net.minecraft.server.level.ServerLevel) {
        displayer.addToGroup(GROUP, List.of("Biome: " + 
              printBiome(minecraft.level.getBiome(feetPos)), "Server Biome: " + 
              printBiome(serverOrClientLevel.getBiome(feetPos))));
      } else {
        displayer.addLine("Biome: " + printBiome(minecraft.level.getBiome(feetPos)));
      }  
  }
  
  private static String printBiome(Holder<Biome> biome) {
    return (String)biome.unwrap().map(key -> key.identifier().toString(), l -> "[unregistered " + String.valueOf(l) + "]");
  }
}
