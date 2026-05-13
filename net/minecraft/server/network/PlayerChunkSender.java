package net.minecraft.server.network;

import com.google.common.collect.Comparators;
import com.mojang.logging.LogUtils;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import net.minecraft.SharedConstants;
import net.minecraft.network.protocol.game.ClientboundChunkBatchFinishedPacket;
import net.minecraft.network.protocol.game.ClientboundChunkBatchStartPacket;
import net.minecraft.network.protocol.game.ClientboundForgetLevelChunkPacket;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import org.slf4j.Logger;

public class PlayerChunkSender {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  public static final float MIN_CHUNKS_PER_TICK = 0.01F;
  
  public static final float MAX_CHUNKS_PER_TICK = 64.0F;
  
  private static final float START_CHUNKS_PER_TICK = 9.0F;
  
  private static final int MAX_UNACKNOWLEDGED_BATCHES = 10;
  
  private final LongSet pendingChunks = new LongOpenHashSet();
  
  private final boolean memoryConnection;
  
  private float desiredChunksPerTick = 9.0F;
  
  private float batchQuota;
  
  private int unacknowledgedBatches;
  
  private int maxUnacknowledgedBatches = 1;
  
  public PlayerChunkSender(boolean memoryConnection) {
    this.memoryConnection = memoryConnection;
  }
  
  public void markChunkPendingToSend(LevelChunk chunk) {
    this.pendingChunks.add(chunk.getPos().pack());
  }
  
  public void dropChunk(ServerPlayer player, ChunkPos pos) {
    if (!this.pendingChunks.remove(pos.pack()))
      if (player.isAlive())
        player.connection.send(new ClientboundForgetLevelChunkPacket(pos));  
  }
  
  public void sendNextChunks(ServerPlayer player) {
    if (this.unacknowledgedBatches >= this.maxUnacknowledgedBatches)
      return; 
    float maxBatchSize = Math.max(1.0F, this.desiredChunksPerTick);
    this.batchQuota = Math.min(this.batchQuota + this.desiredChunksPerTick, maxBatchSize);
    if (this.batchQuota < 1.0F)
      return; 
    if (this.pendingChunks.isEmpty())
      return; 
    ServerLevel level = player.level();
    ChunkMap chunkMap = (level.getChunkSource()).chunkMap;
    List<LevelChunk> chunksToSend = collectChunksToSend(chunkMap, player.chunkPosition());
    if (chunksToSend.isEmpty())
      return; 
    ServerGamePacketListenerImpl connection = player.connection;
    this.unacknowledgedBatches++;
    connection.send(ClientboundChunkBatchStartPacket.INSTANCE);
    for (LevelChunk chunk : chunksToSend)
      sendChunk(connection, level, chunk); 
    connection.send(new ClientboundChunkBatchFinishedPacket(chunksToSend.size()));
    this.batchQuota -= (float)chunksToSend.size();
  }
  
  private static void sendChunk(ServerGamePacketListenerImpl connection, ServerLevel level, LevelChunk chunk) {
    connection.send(new ClientboundLevelChunkWithLightPacket(chunk, level.getLightEngine(), null, null));
    ChunkPos pos = chunk.getPos();
    if (SharedConstants.DEBUG_VERBOSE_SERVER_EVENTS)
      LOGGER.debug("SEN {}", pos); 
    level.debugSynchronizers().startTrackingChunk(connection.player, chunk.getPos());
  }
  
  private List<LevelChunk> collectChunksToSend(ChunkMap chunkMap, ChunkPos playerPos) {
    List<LevelChunk> chunks;
    int maxBatchSize = Mth.floor(this.batchQuota);
    if (this.memoryConnection || this.pendingChunks.size() <= maxBatchSize) {
      Objects.requireNonNull(chunkMap);
      chunks = this.pendingChunks.longStream().<LevelChunk>mapToObj(chunkMap::getChunkToSend).filter(Objects::nonNull).sorted(Comparator.comparingInt(chunk -> playerPos.distanceSquared(chunk.getPos()))).toList();
    } else {
      Objects.requireNonNull(playerPos);
      Objects.requireNonNull(chunkMap);
      chunks = ((List)this.pendingChunks.stream().collect(Comparators.least(maxBatchSize, Comparator.comparingInt(playerPos::distanceSquared)))).stream().mapToLong(Long::longValue).<LevelChunk>mapToObj(chunkMap::getChunkToSend).filter(Objects::nonNull).toList();
    } 
    for (LevelChunk chunk : chunks)
      this.pendingChunks.remove(chunk.getPos().pack()); 
    return chunks;
  }
  
  public void onChunkBatchReceivedByClient(float desiredChunksPerTick) {
    this.unacknowledgedBatches--;
    this.desiredChunksPerTick = Double.isNaN((double)desiredChunksPerTick) ? 0.01F : Mth.clamp(desiredChunksPerTick, 0.01F, 64.0F);
    if (this.unacknowledgedBatches == 0)
      this.batchQuota = 1.0F; 
    this.maxUnacknowledgedBatches = 10;
  }
  
  public boolean isPending(long pos) {
    return this.pendingChunks.contains(pos);
  }
}
