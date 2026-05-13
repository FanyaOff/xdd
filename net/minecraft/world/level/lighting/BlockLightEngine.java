package net.minecraft.world.level.lighting;

import com.google.common.annotations.VisibleForTesting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LightChunk;
import net.minecraft.world.level.chunk.LightChunkGetter;

public final class BlockLightEngine extends LightEngine<BlockLightSectionStorage.BlockDataLayerStorageMap, BlockLightSectionStorage> {
  private final BlockPos.MutableBlockPos mutablePos = new BlockPos.MutableBlockPos();
  
  public BlockLightEngine(LightChunkGetter chunkSource) {
    this(chunkSource, new BlockLightSectionStorage(chunkSource));
  }
  
  @VisibleForTesting
  public BlockLightEngine(LightChunkGetter chunkSource, BlockLightSectionStorage storage) {
    super(chunkSource, storage);
  }
  
  protected void checkNode(long blockNode) {
    long sectionNode = SectionPos.blockToSection(blockNode);
    if (!this.storage.storingLightForSection(sectionNode))
      return; 
    BlockState state = getState(this.mutablePos.set(blockNode));
    int lightEmission = getEmission(blockNode, state);
    int oldLevel = this.storage.getStoredLevel(blockNode);
    if (lightEmission < oldLevel) {
      this.storage.setStoredLevel(blockNode, 0);
      enqueueDecrease(blockNode, LightEngine.QueueEntry.decreaseAllDirections(oldLevel));
    } else {
      enqueueDecrease(blockNode, PULL_LIGHT_IN_ENTRY);
    } 
    if (lightEmission > 0)
      enqueueIncrease(blockNode, LightEngine.QueueEntry.increaseLightFromEmission(lightEmission, isEmptyShape(state))); 
  }
  
  protected void propagateIncrease(long fromNode, long increaseData, int fromLevel) {
    BlockState fromState = null;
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
              } 
            } 
          } 
        } 
      } 
    } 
  }
  
  protected void propagateDecrease(long fromNode, long decreaseData) {
    int oldFromLevel = LightEngine.QueueEntry.getFromLevel(decreaseData);
    for (Direction propagationDirection : PROPAGATION_DIRECTIONS) {
      if (LightEngine.QueueEntry.shouldPropagateInDirection(decreaseData, propagationDirection)) {
        long toNode = BlockPos.offset(fromNode, propagationDirection);
        if (this.storage.storingLightForSection(SectionPos.blockToSection(toNode))) {
          int toLevel = this.storage.getStoredLevel(toNode);
          if (toLevel != 0)
            if (toLevel <= oldFromLevel - 1) {
              BlockState toState = getState(this.mutablePos.set(toNode));
              int toEmission = getEmission(toNode, toState);
              this.storage.setStoredLevel(toNode, 0);
              if (toEmission < toLevel)
                enqueueDecrease(toNode, LightEngine.QueueEntry.decreaseSkipOneDirection(toLevel, propagationDirection.getOpposite())); 
              if (toEmission > 0)
                enqueueIncrease(toNode, LightEngine.QueueEntry.increaseLightFromEmission(toEmission, isEmptyShape(toState))); 
            } else {
              enqueueIncrease(toNode, LightEngine.QueueEntry.increaseOnlyOneDirection(toLevel, false, propagationDirection.getOpposite()));
            }  
        } 
      } 
    } 
  }
  
  private int getEmission(long blockNode, BlockState state) {
    int emission = state.getLightEmission();
    if (emission > 0 && this.storage.lightOnInSection(SectionPos.blockToSection(blockNode)))
      return emission; 
    return 0;
  }
  
  public void propagateLightSources(ChunkPos pos) {
    setLightEnabled(pos, true);
    LightChunk chunk = this.chunkSource.getChunkForLighting(pos.x(), pos.z());
    if (chunk != null)
      chunk.findBlockLightSources((lightPos, state) -> {
            int lightEmission = state.getLightEmission();
            enqueueIncrease(lightPos.asLong(), LightEngine.QueueEntry.increaseLightFromEmission(lightEmission, isEmptyShape(state)));
          }); 
  }
}
