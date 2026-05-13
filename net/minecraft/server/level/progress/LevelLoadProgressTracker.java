package net.minecraft.server.level.progress;

import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

public class LevelLoadProgressTracker implements LevelLoadListener {
  private static final int PREPARE_SERVER_WEIGHT = 10;
  
  private static final int EXPECTED_PLAYER_CHUNKS = Mth.square(7);
  
  private final boolean includePlayerChunks;
  
  private int totalWeight;
  
  private int finalizedWeight;
  
  private int segmentWeight;
  
  private float segmentFraction;
  
  private volatile float progress;
  
  public LevelLoadProgressTracker(boolean includePlayerChunks) {
    this.includePlayerChunks = includePlayerChunks;
  }
  
  public void start(LevelLoadListener.Stage stage, int totalChunks) {
    int playerChunksWeight;
    if (!tracksStage(stage))
      return; 
    switch (stage) {
      case LOAD_INITIAL_CHUNKS:
        playerChunksWeight = this.includePlayerChunks ? EXPECTED_PLAYER_CHUNKS : 0;
        this.totalWeight = 10 + totalChunks + playerChunksWeight;
        beginSegment(10);
        finishSegment();
        beginSegment(totalChunks);
        break;
      case LOAD_PLAYER_CHUNKS:
        beginSegment(EXPECTED_PLAYER_CHUNKS);
        break;
    } 
  }
  
  private void beginSegment(int weight) {
    this.segmentWeight = weight;
    this.segmentFraction = 0.0F;
    updateProgress();
  }
  
  public void update(LevelLoadListener.Stage stage, int currentChunks, int totalChunks) {
    if (tracksStage(stage)) {
      this.segmentFraction = (totalChunks == 0) ? 0.0F : ((float)currentChunks / (float)totalChunks);
      updateProgress();
    } 
  }
  
  public void finish(LevelLoadListener.Stage stage) {
    if (tracksStage(stage))
      finishSegment(); 
  }
  
  private void finishSegment() {
    this.finalizedWeight += this.segmentWeight;
    this.segmentWeight = 0;
    updateProgress();
  }
  
  private boolean tracksStage(LevelLoadListener.Stage stage) {
    switch (stage) {
      case LOAD_INITIAL_CHUNKS:
      
      case LOAD_PLAYER_CHUNKS:
      
      default:
        break;
    } 
    return 

      
      false;
  }
  
  private void updateProgress() {
    if (this.totalWeight == 0) {
      this.progress = 0.0F;
    } else {
      float currentWeight = (float)this.finalizedWeight + this.segmentFraction * (float)this.segmentWeight;
      this.progress = currentWeight / (float)this.totalWeight;
    } 
  }
  
  public float get() {
    return this.progress;
  }
  
  public void updateFocus(ResourceKey<Level> dimension, ChunkPos chunkPos) {}
}
