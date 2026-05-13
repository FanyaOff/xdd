package net.minecraft.server.level.progress;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

public interface LevelLoadListener {
  static LevelLoadListener compose(final LevelLoadListener first, final LevelLoadListener second) {
    return new LevelLoadListener() {
        public void start(LevelLoadListener.Stage stage, int totalChunks) {
          first.start(stage, totalChunks);
          second.start(stage, totalChunks);
        }
        
        public void update(LevelLoadListener.Stage stage, int currentChunks, int totalChunks) {
          first.update(stage, currentChunks, totalChunks);
          second.update(stage, currentChunks, totalChunks);
        }
        
        public void finish(LevelLoadListener.Stage stage) {
          first.finish(stage);
          second.finish(stage);
        }
        
        public void updateFocus(ResourceKey<Level> dimension, ChunkPos chunkPos) {
          first.updateFocus(dimension, chunkPos);
          second.updateFocus(dimension, chunkPos);
        }
      };
  }
  
  void start(Stage paramStage, int paramInt);
  
  void update(Stage paramStage, int paramInt1, int paramInt2);
  
  void finish(Stage paramStage);
  
  void updateFocus(ResourceKey<Level> paramResourceKey, ChunkPos paramChunkPos);
  
  public enum Stage {
    START_SERVER, PREPARE_GLOBAL_SPAWN, LOAD_INITIAL_CHUNKS, LOAD_PLAYER_CHUNKS;
  }
}
