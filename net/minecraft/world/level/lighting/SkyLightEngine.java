package net.minecraft.world.level.lighting;

import com.google.common.annotations.VisibleForTesting;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.DataLayer;
import net.minecraft.world.level.chunk.LightChunk;
import net.minecraft.world.level.chunk.LightChunkGetter;

public final class SkyLightEngine extends LightEngine<SkyLightSectionStorage.SkyDataLayerStorageMap, SkyLightSectionStorage> {
  private static final long REMOVE_TOP_SKY_SOURCE_ENTRY = LightEngine.QueueEntry.decreaseAllDirections(15);
  
  private static final long REMOVE_SKY_SOURCE_ENTRY = LightEngine.QueueEntry.decreaseSkipOneDirection(15, Direction.UP);
  
  private static final long ADD_SKY_SOURCE_ENTRY = LightEngine.QueueEntry.increaseSkipOneDirection(15, false, Direction.UP);
  
  private final BlockPos.MutableBlockPos mutablePos = new BlockPos.MutableBlockPos();
  
  private final ChunkSkyLightSources emptyChunkSources;
  
  public SkyLightEngine(LightChunkGetter chunkSource) {
    this(chunkSource, new SkyLightSectionStorage(chunkSource));
  }
  
  @VisibleForTesting
  SkyLightEngine(LightChunkGetter chunkSource, SkyLightSectionStorage storage) {
    super(chunkSource, storage);
    this.emptyChunkSources = new ChunkSkyLightSources(chunkSource.getLevel());
  }
  
  private static boolean isSourceLevel(int value) {
    return (value == 15);
  }
  
  private int getLowestSourceY(int x, int z, int defaultValue) {
    ChunkSkyLightSources sources = getChunkSources(SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z));
    if (sources == null)
      return defaultValue; 
    return sources.getLowestSourceY(SectionPos.sectionRelative(x), SectionPos.sectionRelative(z));
  }
  
  private ChunkSkyLightSources getChunkSources(int chunkX, int chunkZ) {
    LightChunk chunk = this.chunkSource.getChunkForLighting(chunkX, chunkZ);
    return (chunk != null) ? chunk.getSkyLightSources() : null;
  }
  
  protected void checkNode(long blockNode) {
    int x = BlockPos.getX(blockNode);
    int y = BlockPos.getY(blockNode);
    int z = BlockPos.getZ(blockNode);
    long sectionNode = SectionPos.blockToSection(blockNode);
    int lowestSourceY = this.storage.lightOnInSection(sectionNode) ? getLowestSourceY(x, z, Integer.MAX_VALUE) : Integer.MAX_VALUE;
    if (lowestSourceY != Integer.MAX_VALUE)
      updateSourcesInColumn(x, z, lowestSourceY); 
    if (!this.storage.storingLightForSection(sectionNode))
      return; 
    boolean isSource = (y >= lowestSourceY);
    if (isSource) {
      enqueueDecrease(blockNode, REMOVE_SKY_SOURCE_ENTRY);
      enqueueIncrease(blockNode, ADD_SKY_SOURCE_ENTRY);
    } else {
      int oldLevel = this.storage.getStoredLevel(blockNode);
      if (oldLevel > 0) {
        this.storage.setStoredLevel(blockNode, 0);
        enqueueDecrease(blockNode, LightEngine.QueueEntry.decreaseAllDirections(oldLevel));
      } else {
        enqueueDecrease(blockNode, PULL_LIGHT_IN_ENTRY);
      } 
    } 
  }
  
  private void updateSourcesInColumn(int x, int z, int lowestSourceY) {
    int worldBottomY = SectionPos.sectionToBlockCoord(this.storage.getBottomSectionY());
    removeSourcesBelow(x, z, lowestSourceY, worldBottomY);
    addSourcesAbove(x, z, lowestSourceY, worldBottomY);
  }
  
  private void removeSourcesBelow(int x, int z, int lowestSourceY, int worldBottomY) {
    if (lowestSourceY <= worldBottomY)
      return; 
    int sectionX = SectionPos.blockToSectionCoord(x);
    int sectionZ = SectionPos.blockToSectionCoord(z);
    int startY = lowestSourceY - 1;
    int sectionY = SectionPos.blockToSectionCoord(startY);
    while (this.storage.hasLightDataAtOrBelow(sectionY)) {
      if (this.storage.storingLightForSection(SectionPos.asLong(sectionX, sectionY, sectionZ))) {
        int sectionBottomY = SectionPos.sectionToBlockCoord(sectionY);
        int sectionTopY = sectionBottomY + 15;
        for (int y = Math.min(sectionTopY, startY); y >= sectionBottomY; y--) {
          long blockNode = BlockPos.asLong(x, y, z);
          if (!isSourceLevel(this.storage.getStoredLevel(blockNode)))
            return; 
          this.storage.setStoredLevel(blockNode, 0);
          enqueueDecrease(blockNode, (y == lowestSourceY - 1) ? REMOVE_TOP_SKY_SOURCE_ENTRY : REMOVE_SKY_SOURCE_ENTRY);
        } 
      } 
      sectionY--;
    } 
  }
  
  private void addSourcesAbove(int x, int z, int lowestSourceY, int worldBottomY) {
    int sectionX = SectionPos.blockToSectionCoord(x);
    int sectionZ = SectionPos.blockToSectionCoord(z);
    int neighborLowestSourceY = Math.max(
        Math.max(getLowestSourceY(x - 1, z, Integer.MIN_VALUE), getLowestSourceY(x + 1, z, Integer.MIN_VALUE)), 
        Math.max(getLowestSourceY(x, z - 1, Integer.MIN_VALUE), getLowestSourceY(x, z + 1, Integer.MIN_VALUE)));
    int startY = Math.max(lowestSourceY, worldBottomY);
    long sectionNode = SectionPos.asLong(sectionX, SectionPos.blockToSectionCoord(startY), sectionZ);
    while (!this.storage.isAboveData(sectionNode)) {
      if (this.storage.storingLightForSection(sectionNode)) {
        int sectionBottomY = SectionPos.sectionToBlockCoord(SectionPos.y(sectionNode));
        int sectionTopY = sectionBottomY + 15;
        for (int y = Math.max(sectionBottomY, startY); y <= sectionTopY; y++) {
          long blockNode = BlockPos.asLong(x, y, z);
          if (isSourceLevel(this.storage.getStoredLevel(blockNode)))
            return; 
          this.storage.setStoredLevel(blockNode, 15);
          if (y < neighborLowestSourceY || y == lowestSourceY)
            enqueueIncrease(blockNode, ADD_SKY_SOURCE_ENTRY); 
        } 
      } 
      sectionNode = SectionPos.offset(sectionNode, Direction.UP);
    } 
  }
  
  protected void propagateIncrease(long fromNode, long increaseData, int fromLevel) {
    BlockState fromState = null;
    int emptySectionsBelow = countEmptySectionsBelowIfAtBorder(fromNode);
    for (Direction propagationDirection : PROPAGATION_DIRECTIONS) {
      if (LightEngine.QueueEntry.shouldPropagateInDirection(increaseData, propagationDirection)) {
        long toNode = BlockPos.offset(fromNode, propagationDirection);
        if (this.storage.storingLightForSection(SectionPos.blockToSection(toNode))) {
          int toLevel = this.storage.getStoredLevel(toNode);
          int maxPossibleNewToLevel = fromLevel - 1;
          if (maxPossibleNewToLevel > toLevel) {
            this.mutablePos.set(toNode);
            BlockState toState = getState(this.mutablePos);
            int newToLevel = fromLevel - getOpacity(toState);
            if (newToLevel > toLevel) {
              if (fromState == null)
                fromState = LightEngine.QueueEntry.isFromEmptyShape(increaseData) ? Blocks.AIR.defaultBlockState() : getState(this.mutablePos.set(fromNode)); 
              if (!shapeOccludes(fromState, toState, propagationDirection)) {
                this.storage.setStoredLevel(toNode, newToLevel);
                if (newToLevel > 1)
                  enqueueIncrease(toNode, LightEngine.QueueEntry.increaseSkipOneDirection(newToLevel, isEmptyShape(toState), propagationDirection.getOpposite())); 
                propagateFromEmptySections(toNode, propagationDirection, newToLevel, true, emptySectionsBelow);
              } 
            } 
          } 
        } 
      } 
    } 
  }
  
  protected void propagateDecrease(long fromNode, long decreaseData) {
    int emptySectionsBelow = countEmptySectionsBelowIfAtBorder(fromNode);
    int oldFromLevel = LightEngine.QueueEntry.getFromLevel(decreaseData);
    for (Direction propagationDirection : PROPAGATION_DIRECTIONS) {
      if (LightEngine.QueueEntry.shouldPropagateInDirection(decreaseData, propagationDirection)) {
        long toNode = BlockPos.offset(fromNode, propagationDirection);
        if (this.storage.storingLightForSection(SectionPos.blockToSection(toNode))) {
          int toLevel = this.storage.getStoredLevel(toNode);
          if (toLevel != 0)
            if (toLevel <= oldFromLevel - 1) {
              this.storage.setStoredLevel(toNode, 0);
              enqueueDecrease(toNode, LightEngine.QueueEntry.decreaseSkipOneDirection(toLevel, propagationDirection.getOpposite()));
              propagateFromEmptySections(toNode, propagationDirection, toLevel, false, emptySectionsBelow);
            } else {
              enqueueIncrease(toNode, LightEngine.QueueEntry.increaseOnlyOneDirection(toLevel, false, propagationDirection.getOpposite()));
            }  
        } 
      } 
    } 
  }
  
  private int countEmptySectionsBelowIfAtBorder(long blockNode) {
    int y = BlockPos.getY(blockNode);
    int localY = SectionPos.sectionRelative(y);
    if (localY != 0)
      return 0; 
    int x = BlockPos.getX(blockNode);
    int z = BlockPos.getZ(blockNode);
    int localX = SectionPos.sectionRelative(x);
    int localZ = SectionPos.sectionRelative(z);
    if (localX == 0 || localX == 15 || localZ == 0 || localZ == 15) {
      int sectionX = SectionPos.blockToSectionCoord(x);
      int sectionY = SectionPos.blockToSectionCoord(y);
      int sectionZ = SectionPos.blockToSectionCoord(z);
      int emptySectionsBelow = 0;
      while (!this.storage.storingLightForSection(SectionPos.asLong(sectionX, sectionY - emptySectionsBelow - 1, sectionZ)) && this.storage.hasLightDataAtOrBelow(sectionY - emptySectionsBelow - 1))
        emptySectionsBelow++; 
      return emptySectionsBelow;
    } 
    return 0;
  }
  
  private void propagateFromEmptySections(long toNode, Direction propagationDirection, int toLevel, boolean increase, int emptySectionsBelow) {
    if (emptySectionsBelow == 0)
      return; 
    int x = BlockPos.getX(toNode);
    int z = BlockPos.getZ(toNode);
    if (!crossedSectionEdge(propagationDirection, SectionPos.sectionRelative(x), SectionPos.sectionRelative(z)))
      return; 
    int y = BlockPos.getY(toNode);
    int sectionX = SectionPos.blockToSectionCoord(x);
    int sectionZ = SectionPos.blockToSectionCoord(z);
    int sectionY = SectionPos.blockToSectionCoord(y) - 1;
    int bottomSectionY = sectionY - emptySectionsBelow + 1;
    while (sectionY >= bottomSectionY) {
      if (!this.storage.storingLightForSection(SectionPos.asLong(sectionX, sectionY, sectionZ))) {
        sectionY--;
        continue;
      } 
      int sectionMinY = SectionPos.sectionToBlockCoord(sectionY);
      for (int localY = 15; localY >= 0; localY--) {
        long blockNode = BlockPos.asLong(x, sectionMinY + localY, z);
        if (increase) {
          this.storage.setStoredLevel(blockNode, toLevel);
          if (toLevel > 1)
            enqueueIncrease(blockNode, LightEngine.QueueEntry.increaseSkipOneDirection(toLevel, true, propagationDirection.getOpposite())); 
        } else {
          this.storage.setStoredLevel(blockNode, 0);
          enqueueDecrease(blockNode, LightEngine.QueueEntry.decreaseSkipOneDirection(toLevel, propagationDirection.getOpposite()));
        } 
      } 
      sectionY--;
    } 
  }
  
  private static boolean crossedSectionEdge(Direction propagationDirection, int x, int z) {
    switch (propagationDirection) {
      case NORTH:
        return (z == 15);
      case SOUTH:
        return (z == 0);
      case WEST:
        return (x == 15);
      case EAST:
        return (x == 0);
      default:
        break;
    } 
    return false;
  }
  
  public void setLightEnabled(ChunkPos pos, boolean enable) {
    super.setLightEnabled(pos, enable);
    if (enable) {
      ChunkSkyLightSources sources = Objects.<ChunkSkyLightSources>requireNonNullElse(getChunkSources(pos.x(), pos.z()), this.emptyChunkSources);
      int highestNonSourceY = sources.getHighestLowestSourceY() - 1;
      int lowestFullySourceSectionY = SectionPos.blockToSectionCoord(highestNonSourceY) + 1;
      long zeroNode = SectionPos.getZeroNode(pos.x(), pos.z());
      int topSectionY = this.storage.getTopSectionY(zeroNode);
      int bottomSectionY = Math.max(this.storage.getBottomSectionY(), lowestFullySourceSectionY);
      for (int sectionY = topSectionY - 1; sectionY >= bottomSectionY; sectionY--) {
        DataLayer dataLayer = this.storage.getDataLayerToWrite(SectionPos.asLong(pos.x(), sectionY, pos.z()));
        if (dataLayer != null && dataLayer.isEmpty())
          dataLayer.fill(15); 
      } 
    } 
  }
  
  public void propagateLightSources(ChunkPos pos) {
    long zeroNode = SectionPos.getZeroNode(pos.x(), pos.z());
    this.storage.setLightEnabled(zeroNode, true);
    ChunkSkyLightSources sources = Objects.<ChunkSkyLightSources>requireNonNullElse(getChunkSources(pos.x(), pos.z()), this.emptyChunkSources);
    ChunkSkyLightSources northSources = Objects.<ChunkSkyLightSources>requireNonNullElse(getChunkSources(pos.x(), pos.z() - 1), this.emptyChunkSources);
    ChunkSkyLightSources southSources = Objects.<ChunkSkyLightSources>requireNonNullElse(getChunkSources(pos.x(), pos.z() + 1), this.emptyChunkSources);
    ChunkSkyLightSources westSources = Objects.<ChunkSkyLightSources>requireNonNullElse(getChunkSources(pos.x() - 1, pos.z()), this.emptyChunkSources);
    ChunkSkyLightSources eastSources = Objects.<ChunkSkyLightSources>requireNonNullElse(getChunkSources(pos.x() + 1, pos.z()), this.emptyChunkSources);
    int topSectionY = this.storage.getTopSectionY(zeroNode);
    int bottomSectionY = this.storage.getBottomSectionY();
    int sectionMinX = SectionPos.sectionToBlockCoord(pos.x());
    int sectionMinZ = SectionPos.sectionToBlockCoord(pos.z());
    for (int sectionY = topSectionY - 1; sectionY >= bottomSectionY; sectionY--) {
      long sectionNode = SectionPos.asLong(pos.x(), sectionY, pos.z());
      DataLayer dataLayer = this.storage.getDataLayerToWrite(sectionNode);
      if (dataLayer != null) {
        int sectionMinY = SectionPos.sectionToBlockCoord(sectionY);
        int sectionMaxY = sectionMinY + 15;
        boolean sourcesBelow = false;
        for (int z = 0; z < 16; z++) {
          for (int x = 0; x < 16; x++) {
            int lowestSourceY = sources.getLowestSourceY(x, z);
            if (lowestSourceY <= sectionMaxY) {
              int northLowestSourceY = (z == 0) ? northSources.getLowestSourceY(x, 15) : sources.getLowestSourceY(x, z - 1);
              int southLowestSourceY = (z == 15) ? southSources.getLowestSourceY(x, 0) : sources.getLowestSourceY(x, z + 1);
              int westLowestSourceY = (x == 0) ? westSources.getLowestSourceY(15, z) : sources.getLowestSourceY(x - 1, z);
              int eastLowestSourceY = (x == 15) ? eastSources.getLowestSourceY(0, z) : sources.getLowestSourceY(x + 1, z);
              int neighborLowestSourceY = Math.max(
                  Math.max(northLowestSourceY, southLowestSourceY), 
                  Math.max(westLowestSourceY, eastLowestSourceY));
              for (int y = sectionMaxY; y >= Math.max(sectionMinY, lowestSourceY); y--) {
                dataLayer.set(x, SectionPos.sectionRelative(y), z, 15);
                if (y == lowestSourceY || y < neighborLowestSourceY) {
                  long blockNode = BlockPos.asLong(sectionMinX + x, y, sectionMinZ + z);
                  enqueueIncrease(blockNode, LightEngine.QueueEntry.increaseSkySourceInDirections((y == lowestSourceY), (y < northLowestSourceY), (y < southLowestSourceY), (y < westLowestSourceY), (y < eastLowestSourceY)));
                } 
              } 
              if (lowestSourceY < sectionMinY)
                sourcesBelow = true; 
            } 
          } 
        } 
        if (!sourcesBelow)
          break; 
      } 
    } 
  }
}
