package net.minecraft.world.level.chunk;

import it.unimi.dsi.fastutil.longs.LongSet;
import java.io.IOException;
import java.util.function.BooleanSupplier;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.lighting.LevelLightEngine;

public abstract class ChunkSource implements AutoCloseable, LightChunkGetter {
  public LevelChunk getChunk(int x, int z, boolean loadOrGenerate) {
    return (LevelChunk)getChunk(x, z, ChunkStatus.FULL, loadOrGenerate);
  }
  
  public LevelChunk getChunkNow(int x, int z) {
    return getChunk(x, z, false);
  }
  
  public LightChunk getChunkForLighting(int x, int z) {
    return getChunk(x, z, ChunkStatus.EMPTY, false);
  }
  
  public boolean hasChunk(int x, int z) {
    return (getChunk(x, z, ChunkStatus.FULL, false) != null);
  }
  
  public abstract ChunkAccess getChunk(int paramInt1, int paramInt2, ChunkStatus paramChunkStatus, boolean paramBoolean);
  
  public abstract void tick(BooleanSupplier paramBooleanSupplier, boolean paramBoolean);
  
  public void onSectionEmptinessChanged(int sectionX, int sectionY, int sectionZ, boolean empty) {}
  
  public abstract String gatherStats();
  
  public abstract int getLoadedChunksCount();
  
  public void close() throws IOException {}
  
  public abstract LevelLightEngine getLightEngine();
  
  public void setSpawnSettings(boolean spawnEnemies) {}
  
  public boolean updateChunkForced(ChunkPos pos, boolean forced) {
    return false;
  }
  
  public LongSet getForceLoadedChunks() {
    return LongSet.of();
  }
}
