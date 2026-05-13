package net.minecraft.gametest.framework;

public interface GameTestBatchListener {
  void testBatchStarting(GameTestBatch paramGameTestBatch);
  
  void testBatchFinished(GameTestBatch paramGameTestBatch);
}
