package net.minecraft.world.ticks;

import it.unimi.dsi.fastutil.longs.Long2LongMap;
import it.unimi.dsi.fastutil.longs.Long2LongMaps;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import it.unimi.dsi.fastutil.objects.ObjectOpenCustomHashSet;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.LongSummaryStatistics;
import java.util.Objects;
import java.util.PriorityQueue;
import java.util.Queue;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.LongPredicate;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.Vec3i;
import net.minecraft.util.Util;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

public class LevelTicks<T> implements LevelTickAccess<T> {
  private static final Comparator<LevelChunkTicks<?>> CONTAINER_DRAIN_ORDER = (o1, o2) -> ScheduledTick.INTRA_TICK_DRAIN_ORDER.compare(o1.peek(), o2.peek());
  
  private final LongPredicate tickCheck;
  
  private final Long2ObjectMap<LevelChunkTicks<T>> allContainers = new Long2ObjectOpenHashMap();
  
  private final Long2LongMap nextTickForContainer;
  
  private final Queue<LevelChunkTicks<T>> containersToTick;
  
  private final Queue<ScheduledTick<T>> toRunThisTick;
  
  private final List<ScheduledTick<T>> alreadyRunThisTick;
  
  private final Set<ScheduledTick<?>> toRunThisTickSet;
  
  private final BiConsumer<LevelChunkTicks<T>, ScheduledTick<T>> chunkScheduleUpdater;
  
  public LevelTicks(LongPredicate tickCheck) {
    this.nextTickForContainer = (Long2LongMap)Util.make(new Long2LongOpenHashMap(), m -> m.defaultReturnValue(Long.MAX_VALUE));
    this.containersToTick = new PriorityQueue<>(CONTAINER_DRAIN_ORDER);
    this.toRunThisTick = new ArrayDeque<>();
    this.alreadyRunThisTick = new ArrayList<>();
    this.toRunThisTickSet = new ObjectOpenCustomHashSet(ScheduledTick.UNIQUE_TICK_HASH);
    this.chunkScheduleUpdater = ((container, newTick) -> {
        if (newTick.equals(container.peek()))
          updateContainerScheduling(newTick); 
      });
    this.tickCheck = tickCheck;
  }
  
  public void addContainer(ChunkPos pos, LevelChunkTicks<T> container) {
    long posKey = pos.pack();
    this.allContainers.put(posKey, container);
    ScheduledTick<T> nextTick = container.peek();
    if (nextTick != null)
      this.nextTickForContainer.put(posKey, nextTick.triggerTick()); 
    container.setOnTickAdded(this.chunkScheduleUpdater);
  }
  
  public void removeContainer(ChunkPos pos) {
    long chunkKey = pos.pack();
    LevelChunkTicks<T> removedContainer = (LevelChunkTicks<T>)this.allContainers.remove(chunkKey);
    this.nextTickForContainer.remove(chunkKey);
    if (removedContainer != null)
      removedContainer.setOnTickAdded(null); 
  }
  
  public void schedule(ScheduledTick<T> tick) {
    long chunkKey = ChunkPos.pack(tick.pos());
    LevelChunkTicks<T> tickContainer = (LevelChunkTicks<T>)this.allContainers.get(chunkKey);
    if (tickContainer == null) {
      Util.logAndPauseIfInIde("Trying to schedule tick in not loaded position " + String.valueOf(tick.pos()));
      return;
    } 
    tickContainer.schedule(tick);
  }
  
  public void tick(long currentTick, int maxTicksToProcess, BiConsumer<BlockPos, T> output) {
    ProfilerFiller profiler = Profiler.get();
    profiler.push("collect");
    collectTicks(currentTick, maxTicksToProcess, profiler);
    profiler.popPush("run");
    profiler.incrementCounter("ticksToRun", this.toRunThisTick.size());
    runCollectedTicks(output);
    profiler.popPush("cleanup");
    cleanupAfterTick();
    profiler.pop();
  }
  
  private void collectTicks(long currentTick, int maxTicksToProcess, ProfilerFiller profiler) {
    sortContainersToTick(currentTick);
    profiler.incrementCounter("containersToTick", this.containersToTick.size());
    drainContainers(currentTick, maxTicksToProcess);
    rescheduleLeftoverContainers();
  }
  
  private void sortContainersToTick(long currentTick) {
    ObjectIterator<Long2LongMap.Entry> it = Long2LongMaps.fastIterator(this.nextTickForContainer);
    while (it.hasNext()) {
      Long2LongMap.Entry entry = (Long2LongMap.Entry)it.next();
      long chunkPos = entry.getLongKey();
      long nextTick = entry.getLongValue();
      if (nextTick <= currentTick) {
        LevelChunkTicks<T> candidateContainer = (LevelChunkTicks<T>)this.allContainers.get(chunkPos);
        if (candidateContainer == null) {
          it.remove();
          continue;
        } 
        ScheduledTick<T> scheduledTick = candidateContainer.peek();
        if (scheduledTick == null) {
          it.remove();
          continue;
        } 
        if (scheduledTick.triggerTick() > currentTick) {
          entry.setValue(scheduledTick.triggerTick());
          continue;
        } 
        if (this.tickCheck.test(chunkPos)) {
          it.remove();
          this.containersToTick.add(candidateContainer);
        } 
      } 
    } 
  }
  
  private void drainContainers(long currentTick, int maxTicksToProcess) {
    LevelChunkTicks<T> topContainer;
    while (canScheduleMoreTicks(maxTicksToProcess) && (topContainer = this.containersToTick.poll()) != null) {
      ScheduledTick<T> tick = topContainer.poll();
      scheduleForThisTick(tick);
      drainFromCurrentContainer(this.containersToTick, topContainer, currentTick, maxTicksToProcess);
      ScheduledTick<T> nextTick = topContainer.peek();
      if (nextTick != null) {
        if (nextTick.triggerTick() <= currentTick && canScheduleMoreTicks(maxTicksToProcess)) {
          this.containersToTick.add(topContainer);
          continue;
        } 
        updateContainerScheduling(nextTick);
      } 
    } 
  }
  
  private void rescheduleLeftoverContainers() {
    for (LevelChunkTicks<T> container : this.containersToTick)
      updateContainerScheduling(container.peek()); 
  }
  
  private void updateContainerScheduling(ScheduledTick<T> nextTick) {
    this.nextTickForContainer.put(ChunkPos.pack(nextTick.pos()), nextTick.triggerTick());
  }
  
  private void drainFromCurrentContainer(Queue<LevelChunkTicks<T>> containersToTick, LevelChunkTicks<T> currentContainer, long currentTick, int maxTicksToProcess) {
    if (!canScheduleMoreTicks(maxTicksToProcess))
      return; 
    LevelChunkTicks<T> nextBestContainer = containersToTick.peek();
    ScheduledTick<T> nextFromNextContainer = (nextBestContainer != null) ? nextBestContainer.peek() : null;
    while (canScheduleMoreTicks(maxTicksToProcess)) {
      ScheduledTick<T> nextFromCurrentContainer = currentContainer.peek();
      if (nextFromCurrentContainer == null || nextFromCurrentContainer.triggerTick() > currentTick)
        break; 
      if (nextFromNextContainer != null && ScheduledTick.INTRA_TICK_DRAIN_ORDER.compare(nextFromCurrentContainer, nextFromNextContainer) > 0)
        break; 
      currentContainer.poll();
      scheduleForThisTick(nextFromCurrentContainer);
    } 
  }
  
  private void scheduleForThisTick(ScheduledTick<T> tick) {
    this.toRunThisTick.add(tick);
  }
  
  private boolean canScheduleMoreTicks(int maxTicksToProcess) {
    return (this.toRunThisTick.size() < maxTicksToProcess);
  }
  
  private void runCollectedTicks(BiConsumer<BlockPos, T> output) {
    while (!this.toRunThisTick.isEmpty()) {
      ScheduledTick<T> entry = this.toRunThisTick.poll();
      if (!this.toRunThisTickSet.isEmpty())
        this.toRunThisTickSet.remove(entry); 
      this.alreadyRunThisTick.add(entry);
      output.accept(entry.pos(), entry.type());
    } 
  }
  
  private void cleanupAfterTick() {
    this.toRunThisTick.clear();
    this.containersToTick.clear();
    this.alreadyRunThisTick.clear();
    this.toRunThisTickSet.clear();
  }
  
  public boolean hasScheduledTick(BlockPos pos, T block) {
    LevelChunkTicks<T> tickContainer = (LevelChunkTicks<T>)this.allContainers.get(ChunkPos.pack(pos));
    return (tickContainer != null && tickContainer.hasScheduledTick(pos, block));
  }
  
  public boolean willTickThisTick(BlockPos pos, T type) {
    calculateTickSetIfNeeded();
    return this.toRunThisTickSet.contains(ScheduledTick.probe(type, pos));
  }
  
  private void calculateTickSetIfNeeded() {
    if (this.toRunThisTickSet.isEmpty() && !this.toRunThisTick.isEmpty())
      this.toRunThisTickSet.addAll(this.toRunThisTick); 
  }
  
  private void forContainersInArea(BoundingBox bb, PosAndContainerConsumer<T> ouput) {
    int xMin = SectionPos.posToSectionCoord((double)bb.minX());
    int zMin = SectionPos.posToSectionCoord((double)bb.minZ());
    int xMax = SectionPos.posToSectionCoord((double)bb.maxX());
    int zMax = SectionPos.posToSectionCoord((double)bb.maxZ());
    for (int x = xMin; x <= xMax; x++) {
      for (int z = zMin; z <= zMax; z++) {
        long containerPos = ChunkPos.pack(x, z);
        LevelChunkTicks<T> container = (LevelChunkTicks<T>)this.allContainers.get(containerPos);
        if (container != null)
          ouput.accept(containerPos, container); 
      } 
    } 
  }
  
  public void clearArea(BoundingBox area) {
    Predicate<ScheduledTick<T>> tickInsideBB = t -> area.isInside(t.pos());
    forContainersInArea(area, (pos, container) -> {
          ScheduledTick<T> previousTop = container.peek();
          container.removeIf(tickInsideBB);
          ScheduledTick<T> newTop = container.peek();
          if (newTop != previousTop)
            if (newTop != null) {
              updateContainerScheduling(newTop);
            } else {
              this.nextTickForContainer.remove(pos);
            }  
        });
    this.alreadyRunThisTick.removeIf(tickInsideBB);
    this.toRunThisTick.removeIf(tickInsideBB);
  }
  
  public void copyArea(BoundingBox area, Vec3i offset) {
    copyAreaFrom(this, area, offset);
  }
  
  public void copyAreaFrom(LevelTicks<T> source, BoundingBox area, Vec3i offset) {
    List<ScheduledTick<T>> ticksToAdd = new ArrayList<>();
    Predicate<ScheduledTick<T>> tickInsideBB = t -> area.isInside(t.pos());
    Objects.requireNonNull(ticksToAdd);
    source.alreadyRunThisTick.stream().filter(tickInsideBB).forEach(ticksToAdd::add);
    Objects.requireNonNull(ticksToAdd);
    source.toRunThisTick.stream().filter(tickInsideBB).forEach(ticksToAdd::add);
    source.forContainersInArea(area, (pos, container) -> {
          Objects.requireNonNull(ticksToAdd);
          container.getAll().filter(tickInsideBB).forEach(ticksToAdd::add);
        });
    LongSummaryStatistics info = ticksToAdd.stream().mapToLong(ScheduledTick::subTickOrder).summaryStatistics();
    long minSubTick = info.getMin();
    long maxSubTick = info.getMax();
    ticksToAdd.forEach(tick -> schedule(new ScheduledTick<>(tick.type(), tick.pos().offset(offset), tick.triggerTick(), tick.priority(), tick.subTickOrder() - minSubTick + maxSubTick + 1L)));
  }
  
  public int count() {
    return this.allContainers.values().stream().mapToInt(TickAccess::count).sum();
  }
  
  @FunctionalInterface
  private static interface PosAndContainerConsumer<T> {
    void accept(long param1Long, LevelChunkTicks<T> param1LevelChunkTicks);
  }
}
