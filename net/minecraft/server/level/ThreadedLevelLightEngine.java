package net.minecraft.server.level;

import com.mojang.datafixers.util.Pair;
import com.mojang.logging.LogUtils;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectList;
import it.unimi.dsi.fastutil.objects.ObjectListIterator;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.IntSupplier;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Util;
import net.minecraft.util.thread.ConsecutiveExecutor;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.DataLayer;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.LightChunkGetter;
import net.minecraft.world.level.lighting.LevelLightEngine;
import org.slf4j.Logger;

public class ThreadedLevelLightEngine extends LevelLightEngine implements AutoCloseable {
  public static final int DEFAULT_BATCH_SIZE = 1000;
  
  private static final Logger LOGGER = LogUtils.getLogger();
  
  private final ConsecutiveExecutor consecutiveExecutor;
  
  private final ObjectList<Pair<TaskType, Runnable>> lightTasks = new ObjectArrayList();
  
  private final ChunkMap chunkMap;
  
  private final ChunkTaskDispatcher taskDispatcher;
  
  private final int taskPerBatch = 1000;
  
  private final AtomicBoolean scheduled = new AtomicBoolean();
  
  public ThreadedLevelLightEngine(LightChunkGetter lightChunkGetter, ChunkMap chunkMap, boolean hasSkyLight, ConsecutiveExecutor consecutiveExecutor, ChunkTaskDispatcher taskDispatcher) {
    super(lightChunkGetter, true, hasSkyLight);
    this.chunkMap = chunkMap;
    this.taskDispatcher = taskDispatcher;
    this.consecutiveExecutor = consecutiveExecutor;
  }
  
  public void close() {}
  
  public int runLightUpdates() {
    throw (UnsupportedOperationException)Util.pauseInIde(new UnsupportedOperationException("Ran automatically on a different thread!"));
  }
  
  public void checkBlock(BlockPos pos) {
    BlockPos immutable = pos.immutable();
    addTask(SectionPos.blockToSectionCoord(pos.getX()), SectionPos.blockToSectionCoord(pos.getZ()), TaskType.PRE_UPDATE, Util.name(() -> super.checkBlock(immutable), () -> "checkBlock " + String.valueOf(immutable)));
  }
  
  protected void updateChunkStatus(ChunkPos pos) {
    addTask(pos.x(), pos.z(), () -> 0, TaskType.PRE_UPDATE, Util.name(() -> {
            super.retainData(pos, false);
            super.setLightEnabled(pos, false);
            for (int i = getMinLightSection(); i < getMaxLightSection(); i++) {
              super.queueSectionData(LightLayer.BLOCK, SectionPos.of(pos, i), null);
              super.queueSectionData(LightLayer.SKY, SectionPos.of(pos, i), null);
            } 
            for (int sectionY = this.levelHeightAccessor.getMinSectionY(); sectionY <= this.levelHeightAccessor.getMaxSectionY(); sectionY++)
              super.updateSectionStatus(SectionPos.of(pos, sectionY), true); 
          }, () -> "updateChunkStatus " + String.valueOf(pos) + " true"));
  }
  
  public void updateSectionStatus(SectionPos pos, boolean sectionEmpty) {
    addTask(pos.x(), pos.z(), () -> 0, TaskType.PRE_UPDATE, Util.name(() -> super.updateSectionStatus(pos, sectionEmpty), () -> "updateSectionStatus " + String.valueOf(pos) + " " + sectionEmpty));
  }
  
  public void propagateLightSources(ChunkPos pos) {
    addTask(pos.x(), pos.z(), TaskType.PRE_UPDATE, Util.name(() -> super.propagateLightSources(pos), () -> "propagateLight " + String.valueOf(pos)));
  }
  
  public void setLightEnabled(ChunkPos pos, boolean enable) {
    addTask(pos.x(), pos.z(), TaskType.PRE_UPDATE, Util.name(() -> super.setLightEnabled(pos, enable), () -> "enableLight " + String.valueOf(pos) + " " + enable));
  }
  
  public void queueSectionData(LightLayer layer, SectionPos pos, DataLayer data) {
    addTask(pos.x(), pos.z(), () -> 0, TaskType.PRE_UPDATE, Util.name(() -> super.queueSectionData(layer, pos, data), () -> "queueData " + String.valueOf(pos)));
  }
  
  private void addTask(int chunkX, int chunkZ, TaskType type, Runnable runnable) {
    addTask(chunkX, chunkZ, this.chunkMap.getChunkQueueLevel(ChunkPos.pack(chunkX, chunkZ)), type, runnable);
  }
  
  private void addTask(int chunkX, int chunkZ, IntSupplier level, TaskType type, Runnable runnable) {
    this.taskDispatcher.submit(() -> {
          this.lightTasks.add(Pair.of(type, runnable));
          if (this.lightTasks.size() >= 1000)
            runUpdate(); 
        }, ChunkPos.pack(chunkX, chunkZ), level);
  }
  
  public void retainData(ChunkPos pos, boolean retain) {
    addTask(pos.x(), pos.z(), () -> 0, TaskType.PRE_UPDATE, Util.name(() -> super.retainData(pos, retain), () -> "retainData " + String.valueOf(pos)));
  }
  
  public CompletableFuture<ChunkAccess> initializeLight(ChunkAccess chunk, boolean lighted) {
    ChunkPos pos = chunk.getPos();
    addTask(pos.x(), pos.z(), TaskType.PRE_UPDATE, Util.name(() -> {
            LevelChunkSection[] sections = chunk.getSections();
            for (int sectionIndex = 0; sectionIndex < chunk.getSectionsCount(); sectionIndex++) {
              LevelChunkSection section = sections[sectionIndex];
              if (!section.hasOnlyAir()) {
                int sectionY = this.levelHeightAccessor.getSectionYFromSectionIndex(sectionIndex);
                super.updateSectionStatus(SectionPos.of(pos, sectionY), false);
              } 
            } 
          }, () -> "initializeLight: " + String.valueOf(pos)));
    return CompletableFuture.supplyAsync(() -> {
          super.setLightEnabled(pos, lighted);
          super.retainData(pos, false);
          return chunk;
        }, r -> addTask(pos.x(), pos.z(), TaskType.POST_UPDATE, r));
  }
  
  public CompletableFuture<ChunkAccess> lightChunk(ChunkAccess centerChunk, boolean lighted) {
    ChunkPos pos = centerChunk.getPos();
    centerChunk.setLightCorrect(false);
    addTask(pos.x(), pos.z(), TaskType.PRE_UPDATE, Util.name(() -> {
            if (!lighted)
              super.propagateLightSources(pos); 
            if (SharedConstants.DEBUG_VERBOSE_SERVER_EVENTS)
              LOGGER.debug("LIT {}", pos); 
          }, () -> "lightChunk " + String.valueOf(pos) + " " + lighted));
    return CompletableFuture.supplyAsync(() -> {
          centerChunk.setLightCorrect(true);
          return centerChunk;
        }, r -> addTask(pos.x(), pos.z(), TaskType.POST_UPDATE, r));
  }
  
  public void tryScheduleUpdate() {
    if ((!this.lightTasks.isEmpty() || hasLightWork()) && this.scheduled.compareAndSet(false, true))
      this.consecutiveExecutor.schedule(() -> {
            runUpdate();
            this.scheduled.set(false);
          }); 
  }
  
  private void runUpdate() {
    int totalSize = Math.min(this.lightTasks.size(), 1000);
    ObjectListIterator<Pair<TaskType, Runnable>> iterator = this.lightTasks.iterator();
    int count = 0;
    while (iterator.hasNext() && count < totalSize) {
      Pair<TaskType, Runnable> task = (Pair<TaskType, Runnable>)iterator.next();
      if (task.getFirst() == TaskType.PRE_UPDATE)
        ((Runnable)task.getSecond()).run(); 
      count++;
    } 
    iterator.back(count);
    super.runLightUpdates();
    count = 0;
    while (iterator.hasNext() && count < totalSize) {
      Pair<TaskType, Runnable> task = (Pair<TaskType, Runnable>)iterator.next();
      if (task.getFirst() == TaskType.POST_UPDATE)
        ((Runnable)task.getSecond()).run(); 
      iterator.remove();
      count++;
    } 
  }
  
  public CompletableFuture<?> waitForPendingTasks(int chunkX, int chunkZ) {
    return CompletableFuture.runAsync(() -> {
        
        }, r -> addTask(chunkX, chunkZ, TaskType.POST_UPDATE, r));
  }
  
  private enum TaskType {
    PRE_UPDATE, POST_UPDATE;
  }
}
