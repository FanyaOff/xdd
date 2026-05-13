package net.minecraft.client.multiplayer;

import com.mojang.logging.LogUtils;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReferenceArray;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundLevelChunkPacketData;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkSource;
import net.minecraft.world.level.chunk.EmptyLevelChunk;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.lighting.LevelLightEngine;
import org.slf4j.Logger;

public class ClientChunkCache extends ChunkSource {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  private final LevelChunk emptyChunk;
  
  private final LevelLightEngine lightEngine;
  
  private volatile Storage storage;
  
  private final ClientLevel level;
  
  public ClientChunkCache(ClientLevel level, int serverChunkRadius) {
    this.level = level;
    this.emptyChunk = new EmptyLevelChunk(level, new ChunkPos(0, 0), level.registryAccess().<Biome>lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS));
    this.lightEngine = new LevelLightEngine(this, true, level.dimensionType().hasSkyLight());
    this.storage = new Storage(calculateStorageRange(serverChunkRadius));
  }
  
  public LevelLightEngine getLightEngine() {
    return this.lightEngine;
  }
  
  private static boolean isValidChunk(LevelChunk chunk, int x, int z) {
    if (chunk == null)
      return false; 
    ChunkPos pos = chunk.getPos();
    return (pos.x() == x && pos.z() == z);
  }
  
  public void drop(ChunkPos pos) {
    if (!this.storage.inRange(pos.x(), pos.z()))
      return; 
    int index = this.storage.getIndex(pos.x(), pos.z());
    LevelChunk currentChunk = this.storage.getChunk(index);
    if (isValidChunk(currentChunk, pos.x(), pos.z()))
      this.storage.drop(index, currentChunk); 
  }
  
  public LevelChunk getChunk(int x, int z, ChunkStatus targetStatus, boolean loadOrGenerate) {
    if (this.storage.inRange(x, z)) {
      LevelChunk chunk = this.storage.getChunk(this.storage.getIndex(x, z));
      if (isValidChunk(chunk, x, z))
        return chunk; 
    } 
    if (loadOrGenerate)
      return this.emptyChunk; 
    return null;
  }
  
  public BlockGetter getLevel() {
    return this.level;
  }
  
  public void replaceBiomes(int chunkX, int chunkZ, FriendlyByteBuf readBuffer) {
    if (!this.storage.inRange(chunkX, chunkZ)) {
      LOGGER.warn("Ignoring chunk since it's not in the view range: {}, {}", Integer.valueOf(chunkX), Integer.valueOf(chunkZ));
      return;
    } 
    int index = this.storage.getIndex(chunkX, chunkZ);
    LevelChunk chunk = this.storage.chunks.get(index);
    if (!isValidChunk(chunk, chunkX, chunkZ)) {
      LOGGER.warn("Ignoring chunk since it's not present: {}, {}", Integer.valueOf(chunkX), Integer.valueOf(chunkZ));
    } else {
      chunk.replaceBiomes(readBuffer);
    } 
  }
  
  public LevelChunk replaceWithPacketData(int chunkX, int chunkZ, FriendlyByteBuf readBuffer, Map<Heightmap.Types, long[]> heightmaps, Consumer<ClientboundLevelChunkPacketData.BlockEntityTagOutput> blockEntities) {
    if (!this.storage.inRange(chunkX, chunkZ)) {
      LOGGER.warn("Ignoring chunk since it's not in the view range: {}, {}", Integer.valueOf(chunkX), Integer.valueOf(chunkZ));
      return null;
    } 
    int index = this.storage.getIndex(chunkX, chunkZ);
    LevelChunk chunk = this.storage.chunks.get(index);
    ChunkPos pos = new ChunkPos(chunkX, chunkZ);
    if (!isValidChunk(chunk, chunkX, chunkZ)) {
      chunk = new LevelChunk(this.level, pos);
      chunk.replaceWithPacketData(readBuffer, heightmaps, blockEntities);
      this.storage.replace(index, chunk);
    } else {
      chunk.replaceWithPacketData(readBuffer, heightmaps, blockEntities);
      this.storage.refreshEmptySections(chunk);
    } 
    this.level.onChunkLoaded(pos);
    return chunk;
  }
  
  public void tick(BooleanSupplier haveTime, boolean tickChunks) {}
  
  public void updateViewCenter(int x, int z) {
    this.storage.viewCenterX = x;
    this.storage.viewCenterZ = z;
  }
  
  public void updateViewRadius(int viewRange) {
    int chunkRadius = this.storage.chunkRadius;
    int newChunkRadius = calculateStorageRange(viewRange);
    if (chunkRadius != newChunkRadius) {
      Storage newStorage = new Storage(newChunkRadius);
      newStorage.viewCenterX = this.storage.viewCenterX;
      newStorage.viewCenterZ = this.storage.viewCenterZ;
      for (int i = 0; i < this.storage.chunks.length(); i++) {
        LevelChunk chunk = this.storage.chunks.get(i);
        if (chunk != null) {
          ChunkPos pos = chunk.getPos();
          if (newStorage.inRange(pos.x(), pos.z()))
            newStorage.replace(newStorage.getIndex(pos.x(), pos.z()), chunk); 
        } 
      } 
      this.storage = newStorage;
    } 
  }
  
  private static int calculateStorageRange(int viewRange) {
    return Math.max(2, viewRange) + 3;
  }
  
  public String gatherStats() {
    return "" + this.storage.chunks.length() + ", " + this.storage.chunks.length();
  }
  
  public int getLoadedChunksCount() {
    return this.storage.chunkCount;
  }
  
  public void onLightUpdate(LightLayer layer, SectionPos pos) {
    (Minecraft.getInstance()).levelExtractor.setSectionDirty(pos.x(), pos.y(), pos.z());
  }
  
  public LongOpenHashSet addedEmptySections() {
    return this.storage.addedEmptySections[this.storage.updatingEmptySectionsIndex];
  }
  
  public LongOpenHashSet removedEmptySections() {
    return this.storage.removedEmptySections[this.storage.updatingEmptySectionsIndex];
  }
  
  public void flipEmptySectionUpdates() {
    this.storage.updatingEmptySectionsIndex = (this.storage.updatingEmptySectionsIndex + 1) % 2;
    this.storage.addedEmptySections[this.storage.updatingEmptySectionsIndex].clear();
    this.storage.removedEmptySections[this.storage.updatingEmptySectionsIndex].clear();
  }
  
  public void onSectionEmptinessChanged(int sectionX, int sectionY, int sectionZ, boolean empty) {
    this.storage.onSectionEmptinessChanged(sectionX, sectionY, sectionZ, empty);
  }
  
  private final class Storage {
    private static final int EMPTY_SECTION_UPDATE_BUFFERS = 2;
    
    private final AtomicReferenceArray<LevelChunk> chunks;
    
    private final LongOpenHashSet[] addedEmptySections = new LongOpenHashSet[2];
    
    private final LongOpenHashSet[] removedEmptySections = new LongOpenHashSet[2];
    
    private int updatingEmptySectionsIndex;
    
    private final int chunkRadius;
    
    private final int viewRange;
    
    private volatile int viewCenterX;
    
    private volatile int viewCenterZ;
    
    private int chunkCount;
    
    private Storage(int chunkRadius) {
      this.chunkRadius = chunkRadius;
      this.viewRange = chunkRadius * 2 + 1;
      this.chunks = new AtomicReferenceArray<>(this.viewRange * this.viewRange);
      for (int i = 0; i < 2; i++) {
        this.addedEmptySections[i] = new LongOpenHashSet();
        this.removedEmptySections[i] = new LongOpenHashSet();
      } 
    }
    
    private int getIndex(int chunkX, int chunkZ) {
      return Math.floorMod(chunkZ, this.viewRange) * this.viewRange + Math.floorMod(chunkX, this.viewRange);
    }
    
    private void replace(int index, LevelChunk newChunk) {
      LevelChunk removedChunk = this.chunks.getAndSet(index, newChunk);
      if (removedChunk != null) {
        this.chunkCount--;
        dropEmptySections(removedChunk);
        ClientChunkCache.this.level.unload(removedChunk);
      } 
      if (newChunk != null) {
        this.chunkCount++;
        addEmptySections(newChunk);
      } 
    }
    
    private void drop(int index, LevelChunk oldChunk) {
      if (this.chunks.compareAndSet(index, oldChunk, null)) {
        this.chunkCount--;
        dropEmptySections(oldChunk);
      } 
      ClientChunkCache.this.level.unload(oldChunk);
    }
    
    public void onSectionEmptinessChanged(int sectionX, int sectionY, int sectionZ, boolean empty) {
      if (!inRange(sectionX, sectionZ))
        return; 
      long sectionNode = SectionPos.asLong(sectionX, sectionY, sectionZ);
      if (empty) {
        this.addedEmptySections[this.updatingEmptySectionsIndex].add(sectionNode);
      } else {
        this.removedEmptySections[this.updatingEmptySectionsIndex].add(sectionNode);
      } 
    }
    
    private void dropEmptySections(LevelChunk chunk) {
      LevelChunkSection[] sections = chunk.getSections();
      for (int sectionIndex = 0; sectionIndex < sections.length; sectionIndex++) {
        ChunkPos chunkPos = chunk.getPos();
        this.removedEmptySections[this.updatingEmptySectionsIndex].add(SectionPos.asLong(chunkPos.x(), chunk.getSectionYFromSectionIndex(sectionIndex), chunkPos.z()));
      } 
    }
    
    private void addEmptySections(LevelChunk chunk) {
      LevelChunkSection[] sections = chunk.getSections();
      for (int sectionIndex = 0; sectionIndex < sections.length; sectionIndex++) {
        LevelChunkSection section = sections[sectionIndex];
        if (section.hasOnlyAir()) {
          ChunkPos chunkPos = chunk.getPos();
          this.addedEmptySections[this.updatingEmptySectionsIndex].add(SectionPos.asLong(chunkPos.x(), chunk.getSectionYFromSectionIndex(sectionIndex), chunkPos.z()));
        } 
      } 
    }
    
    private void refreshEmptySections(LevelChunk chunk) {
      ChunkPos chunkPos = chunk.getPos();
      LevelChunkSection[] sections = chunk.getSections();
      for (int sectionIndex = 0; sectionIndex < sections.length; sectionIndex++) {
        LevelChunkSection section = sections[sectionIndex];
        long sectionNode = SectionPos.asLong(chunkPos.x(), chunk.getSectionYFromSectionIndex(sectionIndex), chunkPos.z());
        if (section.hasOnlyAir()) {
          this.addedEmptySections[this.updatingEmptySectionsIndex].add(sectionNode);
        } else {
          this.removedEmptySections[this.updatingEmptySectionsIndex].add(sectionNode);
        } 
      } 
    }
    
    private boolean inRange(int chunkX, int chunkZ) {
      return (Math.abs(chunkX - this.viewCenterX) <= this.chunkRadius && Math.abs(chunkZ - this.viewCenterZ) <= this.chunkRadius);
    }
    
    public LevelChunk getChunk(int index) {
      return this.chunks.get(index);
    }
    
    private void dumpChunks(String file) {
      try (FileOutputStream stream = new FileOutputStream(file)) {
        int chunkRadius = ClientChunkCache.this.storage.chunkRadius;
        for (int z = this.viewCenterZ - chunkRadius; z <= this.viewCenterZ + chunkRadius; z++) {
          for (int x = this.viewCenterX - chunkRadius; x <= this.viewCenterX + chunkRadius; x++) {
            LevelChunk chunk = ClientChunkCache.this.storage.chunks.get(ClientChunkCache.this.storage.getIndex(x, z));
            if (chunk != null) {
              ChunkPos pos = chunk.getPos();
              stream.write(("" + pos.x() + "\t" + pos.x() + "\t" + pos.z() + "\n").getBytes(StandardCharsets.UTF_8));
            } 
          } 
        } 
      } catch (IOException e) {
        ClientChunkCache.LOGGER.error("Failed to dump chunks to file {}", file, e);
      } 
    }
  }
}
