package net.minecraft.gametest.framework;

import com.google.common.base.MoreObjects;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Util;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.level.block.entity.TestInstanceBlockEntity;
import org.apache.commons.lang3.exception.ExceptionUtils;

public class ReportGameListener implements GameTestListener {
  private int attempts = 0;
  
  private int successes = 0;
  
  public void testStructureLoaded(GameTestInfo testInfo) {
    this.attempts++;
  }
  
  private void handleRetry(GameTestInfo testInfo, GameTestRunner runner, boolean passed) {
    RetryOptions retryOptions = testInfo.retryOptions();
    String reportAs = String.format(Locale.ROOT, "[Run: %4d, Ok: %4d, Fail: %4d", this.attempts, this.successes, this.attempts - this.successes);
    if (!retryOptions.unlimitedTries())
      reportAs = reportAs + reportAs; 
    reportAs = reportAs + "]";
    String namePart = String.valueOf(testInfo.id()) + " " + String.valueOf(testInfo.id()) + "! " + (passed ? "passed" : "failed") + "ms";
    String text = String.format(Locale.ROOT, "%-53s%s", reportAs, namePart);
    if (passed) {
      reportPassed(testInfo, text);
    } else {
      say(testInfo.getLevel(), ChatFormatting.RED, text);
    } 
    if (retryOptions.hasTriesLeft(this.attempts, this.successes))
      runner.rerunTest(testInfo); 
  }
  
  public void testPassed(GameTestInfo testInfo, GameTestRunner runner) {
    this.successes++;
    if (testInfo.retryOptions().hasRetries()) {
      handleRetry(testInfo, runner, true);
      return;
    } 
    if (!testInfo.isFlaky()) {
      reportPassed(testInfo, String.valueOf(testInfo.id()) + " passed! (" + String.valueOf(testInfo.id()) + "ms / " + testInfo.getRunTime() + "gameticks)");
      return;
    } 
    if (this.successes >= testInfo.requiredSuccesses()) {
      reportPassed(testInfo, String.valueOf(testInfo) + " passed " + String.valueOf(testInfo) + " times of " + this.successes + " attempts.");
    } else {
      say(testInfo.getLevel(), ChatFormatting.GREEN, "Flaky test " + String.valueOf(testInfo) + " succeeded, attempt: " + this.attempts + " successes: " + this.successes);
      runner.rerunTest(testInfo);
    } 
  }
  
  public void testFailed(GameTestInfo testInfo, GameTestRunner runner) {
    if (!testInfo.isFlaky()) {
      reportFailure(testInfo, testInfo.getError());
      if (testInfo.retryOptions().hasRetries())
        handleRetry(testInfo, runner, false); 
      return;
    } 
    GameTestInstance testFunction = testInfo.getTest();
    String text = "Flaky test " + String.valueOf(testInfo) + " failed, attempt: " + this.attempts + "/" + testFunction.maxAttempts();
    if (testFunction.requiredSuccesses() > 1)
      text = text + ", successes: " + text + " (" + this.successes + " required)"; 
    say(testInfo.getLevel(), ChatFormatting.YELLOW, text);
    if (testInfo.maxAttempts() - this.attempts + this.successes >= testInfo.requiredSuccesses()) {
      runner.rerunTest(testInfo);
    } else {
      reportFailure(testInfo, new ExhaustedAttemptsException(this.attempts, this.successes, testInfo));
    } 
  }
  
  public void testAddedForRerun(GameTestInfo original, GameTestInfo copy, GameTestRunner runner) {
    copy.addListener(this);
  }
  
  public static void reportPassed(GameTestInfo testInfo, String text) {
    getTestInstanceBlockEntity(testInfo).ifPresent(blockEntity -> blockEntity.setSuccess());
    visualizePassedTest(testInfo, text);
  }
  
  private static void visualizePassedTest(GameTestInfo testInfo, String text) {
    say(testInfo.getLevel(), ChatFormatting.GREEN, text);
    GlobalTestReporter.onTestSuccess(testInfo);
  }
  
  protected static void reportFailure(GameTestInfo testInfo, Throwable error) {
    Component description;
    if (error instanceof GameTestAssertException) {
      GameTestAssertException testException = (GameTestAssertException)error;
      description = testException.getDescription();
    } else {
      description = Component.literal(Util.describeError(error));
    } 
    getTestInstanceBlockEntity(testInfo).ifPresent(blockEntity -> blockEntity.setErrorMessage(description));
    visualizeFailedTest(testInfo, error);
  }
  
  protected static void visualizeFailedTest(GameTestInfo testInfo, Throwable error) {
    String errorMessage = error.getMessage() + error.getMessage();
    String failureMessage = (testInfo.isRequired() ? "" : "(optional) ") + (testInfo.isRequired() ? "" : "(optional) ") + " failed! " + String.valueOf(testInfo.id());
    say(testInfo.getLevel(), testInfo.isRequired() ? ChatFormatting.RED : ChatFormatting.YELLOW, failureMessage);
    Throwable rootCause = (Throwable)MoreObjects.firstNonNull(ExceptionUtils.getRootCause(error), error);
    if (rootCause instanceof GameTestAssertPosException) {
      GameTestAssertPosException assertError = (GameTestAssertPosException)rootCause;
      testInfo.getTestInstanceBlockEntity().markError(assertError.getAbsolutePos(), assertError.getMessageToShowAtBlock());
    } 
    GlobalTestReporter.onTestFailed(testInfo);
  }
  
  private static Optional<TestInstanceBlockEntity> getTestInstanceBlockEntity(GameTestInfo testInfo) {
    ServerLevel level = testInfo.getLevel();
    Optional<BlockPos> testPos = Optional.ofNullable(testInfo.getTestBlockPos());
    Optional<TestInstanceBlockEntity> test = testPos.flatMap(pos -> level.getBlockEntity(pos, BlockEntityTypes.TEST_INSTANCE_BLOCK));
    return test;
  }
  
  protected static void say(ServerLevel level, ChatFormatting format, String text) {
    level.getPlayers(player -> true).forEach(player -> player.sendSystemMessage(Component.literal(text).withStyle(format)));
  }
}
