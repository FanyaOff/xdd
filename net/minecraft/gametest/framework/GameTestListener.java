package net.minecraft.gametest.framework;

public interface GameTestListener {
  void testStructureLoaded(GameTestInfo paramGameTestInfo);
  
  void testPassed(GameTestInfo paramGameTestInfo, GameTestRunner paramGameTestRunner);
  
  void testFailed(GameTestInfo paramGameTestInfo, GameTestRunner paramGameTestRunner);
  
  void testAddedForRerun(GameTestInfo paramGameTestInfo1, GameTestInfo paramGameTestInfo2, GameTestRunner paramGameTestRunner);
}
