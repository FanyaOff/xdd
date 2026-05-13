package net.minecraft.server.level;

import it.unimi.dsi.fastutil.longs.Long2ByteMap;
import it.unimi.dsi.fastutil.longs.Long2ByteOpenHashMap;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.TicketStorage;

public class SimulationChunkTracker extends ChunkTracker {
  public static final int MAX_LEVEL = 33;
  
  protected final Long2ByteMap chunks = new Long2ByteOpenHashMap();
  
  private final TicketStorage ticketStorage;
  
  public SimulationChunkTracker(TicketStorage ticketStorage) {
    super(34, 16, 256);
    this.ticketStorage = ticketStorage;
    ticketStorage.setSimulationChunkUpdatedListener(this::update);
    this.chunks.defaultReturnValue((byte)33);
  }
  
  protected int getLevelFromSource(long to) {
    return this.ticketStorage.getTicketLevelAt(to, true);
  }
  
  public int getLevel(ChunkPos node) {
    return getLevel(node.pack());
  }
  
  protected int getLevel(long node) {
    return this.chunks.get(node);
  }
  
  protected void setLevel(long node, int level) {
    if (level >= 33) {
      this.chunks.remove(node);
    } else {
      this.chunks.put(node, (byte)level);
    } 
  }
  
  public void runAllUpdates() {
    runUpdates(Integer.MAX_VALUE);
  }
}
