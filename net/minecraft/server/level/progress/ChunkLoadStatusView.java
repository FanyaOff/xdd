package net.minecraft.server.level.progress;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.status.ChunkStatus;

public interface ChunkLoadStatusView {
  void moveTo(ResourceKey<Level> paramResourceKey, ChunkPos paramChunkPos);
  
  ChunkStatus get(int paramInt1, int paramInt2);
  
  int radius();
}
