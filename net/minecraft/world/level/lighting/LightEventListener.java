package net.minecraft.world.level.lighting;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;

public interface LightEventListener {
  void checkBlock(BlockPos paramBlockPos);
  
  boolean hasLightWork();
  
  int runLightUpdates();
  
  default void updateSectionStatus(BlockPos pos, boolean sectionEmpty) {
    updateSectionStatus(SectionPos.of(pos), sectionEmpty);
  }
  
  void updateSectionStatus(SectionPos paramSectionPos, boolean paramBoolean);
  
  void setLightEnabled(ChunkPos paramChunkPos, boolean paramBoolean);
  
  void propagateLightSources(ChunkPos paramChunkPos);
}
