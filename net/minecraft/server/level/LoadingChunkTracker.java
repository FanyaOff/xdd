package net.minecraft.server.level;

import net.minecraft.world.level.TicketStorage;

public class LoadingChunkTracker extends ChunkTracker {
  private static final int MAX_LEVEL = ChunkLevel.MAX_LEVEL + 1;
  
  private final DistanceManager distanceManager;
  
  private final TicketStorage ticketStorage;
  
  public LoadingChunkTracker(DistanceManager distanceManager, TicketStorage ticketStorage) {
    super(MAX_LEVEL + 1, 16, 256);
    this.distanceManager = distanceManager;
    this.ticketStorage = ticketStorage;
    ticketStorage.setLoadingChunkUpdatedListener(this::update);
  }
  
  protected int getLevelFromSource(long to) {
    return this.ticketStorage.getTicketLevelAt(to, false);
  }
  
  protected int getLevel(long node) {
    if (!this.distanceManager.isChunkToRemove(node)) {
      ChunkHolder chunk = this.distanceManager.getChunk(node);
      if (chunk != null)
        return chunk.getTicketLevel(); 
    } 
    return MAX_LEVEL;
  }
  
  protected void setLevel(long node, int level) {
    ChunkHolder chunk = this.distanceManager.getChunk(node);
    int oldLevel = (chunk == null) ? MAX_LEVEL : chunk.getTicketLevel();
    if (oldLevel == level)
      return; 
    chunk = this.distanceManager.updateChunkScheduling(node, level, chunk, oldLevel);
    if (chunk != null)
      this.distanceManager.chunksToUpdateFutures.add(chunk); 
  }
  
  public int runDistanceUpdates(int count) {
    return runUpdates(count);
  }
}
