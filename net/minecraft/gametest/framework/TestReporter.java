package net.minecraft.gametest.framework;

public interface TestReporter {
  void onTestFailed(GameTestInfo paramGameTestInfo);
  
  void onTestSuccess(GameTestInfo paramGameTestInfo);
  
  default void finish() {}
}
