package net.minecraft.world.level.lighting;

import it.unimi.dsi.fastutil.longs.Long2ByteMap;
import it.unimi.dsi.fastutil.longs.Long2ByteOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongList;
import java.util.function.LongPredicate;
import net.minecraft.util.Mth;

public abstract class DynamicGraphMinFixedPoint {
  public static final long SOURCE = 9223372036854775807L;
  
  private static final int NO_COMPUTED_LEVEL = 255;
  
  protected final int levelCount;
  
  private final LeveledPriorityQueue priorityQueue;
  
  private final Long2ByteMap computedLevels;
  
  private volatile boolean hasWork;
  
  protected DynamicGraphMinFixedPoint(int levelCount, int minQueueSize, final int minMapSize) {
    if (levelCount >= 254)
      throw new IllegalArgumentException("Level count must be < 254."); 
    this.levelCount = levelCount;
    this.priorityQueue = new LeveledPriorityQueue(levelCount, minQueueSize);
    this.computedLevels = new Long2ByteOpenHashMap(minMapSize, 0.5F) {
        protected void rehash(int newN) {
          if (newN > minMapSize)
            super.rehash(newN); 
        }
      };
    this.computedLevels.defaultReturnValue((byte)-1);
  }
  
  protected void removeFromQueue(long node) {
    int computedLevel = this.computedLevels.remove(node) & 0xFF;
    if (computedLevel == 255)
      return; 
    int level = getLevel(node);
    int priority = calculatePriority(level, computedLevel);
    this.priorityQueue.dequeue(node, priority, this.levelCount);
    this.hasWork = !this.priorityQueue.isEmpty();
  }
  
  public void removeIf(LongPredicate pred) {
    LongArrayList longArrayList = new LongArrayList();
    this.computedLevels.keySet().forEach(node -> {
          if (pred.test(node))
            nodesToRemove.add(node); 
        });
    longArrayList.forEach(this::removeFromQueue);
  }
  
  private int calculatePriority(int level, int computedLevel) {
    return Math.min(Math.min(level, computedLevel), this.levelCount - 1);
  }
  
  protected void checkNode(long node) {
    checkEdge(node, node, this.levelCount - 1, false);
  }
  
  protected void checkEdge(long from, long to, int newLevelFrom, boolean onlyDecreased) {
    checkEdge(from, to, newLevelFrom, getLevel(to), this.computedLevels.get(to) & 0xFF, onlyDecreased);
    this.hasWork = !this.priorityQueue.isEmpty();
  }
  
  private void checkEdge(long from, long to, int newLevelFrom, int levelTo, int oldComputedLevel, boolean onlyDecreased) {
    int newComputedLevel;
    if (isSource(to))
      return; 
    newLevelFrom = Mth.clamp(newLevelFrom, 0, this.levelCount - 1);
    levelTo = Mth.clamp(levelTo, 0, this.levelCount - 1);
    boolean wasConsistent = (oldComputedLevel == 255);
    if (wasConsistent)
      oldComputedLevel = levelTo; 
    if (onlyDecreased) {
      newComputedLevel = Math.min(oldComputedLevel, newLevelFrom);
    } else {
      newComputedLevel = Mth.clamp(getComputedLevel(to, from, newLevelFrom), 0, this.levelCount - 1);
    } 
    int oldPriority = calculatePriority(levelTo, oldComputedLevel);
    if (levelTo != newComputedLevel) {
      int newPriority = calculatePriority(levelTo, newComputedLevel);
      if (oldPriority != newPriority && !wasConsistent)
        this.priorityQueue.dequeue(to, oldPriority, newPriority); 
      this.priorityQueue.enqueue(to, newPriority);
      this.computedLevels.put(to, (byte)newComputedLevel);
    } else if (!wasConsistent) {
      this.priorityQueue.dequeue(to, oldPriority, this.levelCount);
      this.computedLevels.remove(to);
    } 
  }
  
  protected final void checkNeighbor(long from, long to, int level, boolean onlyDecreased) {
    int storedOldComputedLevel = this.computedLevels.get(to) & 0xFF;
    int levelFrom = Mth.clamp(computeLevelFromNeighbor(from, to, level), 0, this.levelCount - 1);
    if (onlyDecreased) {
      checkEdge(from, to, levelFrom, getLevel(to), storedOldComputedLevel, onlyDecreased);
    } else {
      int oldComputedLevel;
      boolean wasConsistent = (storedOldComputedLevel == 255);
      if (wasConsistent) {
        oldComputedLevel = Mth.clamp(getLevel(to), 0, this.levelCount - 1);
      } else {
        oldComputedLevel = storedOldComputedLevel;
      } 
      if (levelFrom == oldComputedLevel)
        checkEdge(from, to, this.levelCount - 1, wasConsistent ? oldComputedLevel : getLevel(to), storedOldComputedLevel, onlyDecreased); 
    } 
  }
  
  protected final boolean hasWork() {
    return this.hasWork;
  }
  
  protected final int runUpdates(int count) {
    if (this.priorityQueue.isEmpty())
      return count; 
    while (!this.priorityQueue.isEmpty() && count > 0) {
      count--;
      long node = this.priorityQueue.removeFirstLong();
      int level = Mth.clamp(getLevel(node), 0, this.levelCount - 1);
      int computedLevel = this.computedLevels.remove(node) & 0xFF;
      if (computedLevel < level) {
        setLevel(node, computedLevel);
        checkNeighborsAfterUpdate(node, computedLevel, true);
        continue;
      } 
      if (computedLevel > level) {
        setLevel(node, this.levelCount - 1);
        if (computedLevel != this.levelCount - 1) {
          this.priorityQueue.enqueue(node, calculatePriority(this.levelCount - 1, computedLevel));
          this.computedLevels.put(node, (byte)computedLevel);
        } 
        checkNeighborsAfterUpdate(node, level, false);
      } 
    } 
    this.hasWork = !this.priorityQueue.isEmpty();
    return count;
  }
  
  public int getQueueSize() {
    return this.computedLevels.size();
  }
  
  protected boolean isSource(long node) {
    return (node == Long.MAX_VALUE);
  }
  
  protected abstract int getComputedLevel(long paramLong1, long paramLong2, int paramInt);
  
  protected abstract void checkNeighborsAfterUpdate(long paramLong, int paramInt, boolean paramBoolean);
  
  protected abstract int getLevel(long paramLong);
  
  protected abstract void setLevel(long paramLong, int paramInt);
  
  protected abstract int computeLevelFromNeighbor(long paramLong1, long paramLong2, int paramInt);
}
