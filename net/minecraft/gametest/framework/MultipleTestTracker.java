package net.minecraft.gametest.framework;

import com.google.common.collect.Lists;
import java.util.Collection;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.stream.Collectors;

public class MultipleTestTracker {
  private static final char NOT_STARTED_TEST_CHAR = ' ';
  
  private static final char ONGOING_TEST_CHAR = '_';
  
  private static final char SUCCESSFUL_TEST_CHAR = '+';
  
  private static final char FAILED_OPTIONAL_TEST_CHAR = 'x';
  
  private static final char FAILED_REQUIRED_TEST_CHAR = 'X';
  
  private final Collection<GameTestInfo> tests = Lists.newArrayList();
  
  private final Collection<GameTestListener> listeners = Lists.newArrayList();
  
  public MultipleTestTracker(Collection<GameTestInfo> tests) {
    this.tests.addAll(tests);
  }
  
  public void addTestToTrack(GameTestInfo testInfo) {
    this.tests.add(testInfo);
    Objects.requireNonNull(testInfo);
    this.listeners.forEach(testInfo::addListener);
  }
  
  public void addListener(GameTestListener listener) {
    this.listeners.add(listener);
    this.tests.forEach(testInfo -> testInfo.addListener(listener));
  }
  
  public void addFailureListener(final Consumer<GameTestInfo> listener) {
    addListener(new GameTestListener(this) {
          public void testStructureLoaded(GameTestInfo testInfo) {}
          
          public void testPassed(GameTestInfo testInfo, GameTestRunner runner) {}
          
          public void testFailed(GameTestInfo testInfo, GameTestRunner runner) {
            listener.accept(testInfo);
          }
          
          public void testAddedForRerun(GameTestInfo original, GameTestInfo copy, GameTestRunner runner) {}
        });
  }
  
  public int getFailedRequiredCount() {
    return (int)this.tests.stream().filter(GameTestInfo::hasFailed).filter(GameTestInfo::isRequired).count();
  }
  
  public int getFailedOptionalCount() {
    return (int)this.tests.stream().filter(GameTestInfo::hasFailed).filter(GameTestInfo::isOptional).count();
  }
  
  public int getDoneCount() {
    return (int)this.tests.stream().filter(GameTestInfo::isDone).count();
  }
  
  public boolean hasFailedRequired() {
    return (getFailedRequiredCount() > 0);
  }
  
  public boolean hasFailedOptional() {
    return (getFailedOptionalCount() > 0);
  }
  
  public Collection<GameTestInfo> getFailedRequired() {
    return (Collection<GameTestInfo>)this.tests.stream().filter(GameTestInfo::hasFailed).filter(GameTestInfo::isRequired).collect(Collectors.toList());
  }
  
  public Collection<GameTestInfo> getFailedOptional() {
    return (Collection<GameTestInfo>)this.tests.stream().filter(GameTestInfo::hasFailed).filter(GameTestInfo::isOptional).collect(Collectors.toList());
  }
  
  public int getTotalCount() {
    return this.tests.size();
  }
  
  public boolean isDone() {
    return (getDoneCount() == getTotalCount());
  }
  
  public String getProgressBar() {
    StringBuffer buf = new StringBuffer();
    buf.append('[');
    this.tests.forEach(test -> {
          if (!test.hasStarted()) {
            buf.append(' ');
          } else if (test.hasSucceeded()) {
            buf.append('+');
          } else if (test.hasFailed()) {
            buf.append(test.isRequired() ? 'X' : 'x');
          } else {
            buf.append('_');
          } 
        });
    buf.append(']');
    return buf.toString();
  }
  
  public String toString() {
    return getProgressBar();
  }
  
  public void remove(GameTestInfo testInfo) {
    this.tests.remove(testInfo);
  }
  
  public MultipleTestTracker() {}
}
