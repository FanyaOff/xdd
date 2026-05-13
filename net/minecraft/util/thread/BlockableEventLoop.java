package net.minecraft.util.thread;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.Queues;
import com.mojang.jtracy.TracyClient;
import com.mojang.jtracy.Zone;
import com.mojang.logging.LogUtils;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.locks.LockSupport;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import javax.annotation.CheckReturnValue;
import net.minecraft.CrashReport;
import net.minecraft.ReportedException;
import net.minecraft.SharedConstants;
import net.minecraft.util.profiling.metrics.MetricCategory;
import net.minecraft.util.profiling.metrics.MetricSampler;
import net.minecraft.util.profiling.metrics.MetricsRegistry;
import net.minecraft.util.profiling.metrics.ProfilerMeasured;
import org.slf4j.Logger;

public abstract class BlockableEventLoop<R extends Runnable> implements Executor, TaskScheduler<R>, ProfilerMeasured {
  public static final long BLOCK_TIME_NANOS = 100000L;
  
  private static volatile Supplier<CrashReport> delayedCrash;
  
  private final boolean propagatesCrashes;
  
  private final String name;
  
  private static final Logger LOGGER = LogUtils.getLogger();
  
  private final Queue<R> pendingRunnables = Queues.newConcurrentLinkedQueue();
  
  private int blockingCount;
  
  protected BlockableEventLoop(String name, boolean propagatesCrashes) {
    this.propagatesCrashes = propagatesCrashes;
    this.name = name;
    MetricsRegistry.INSTANCE.add(this);
  }
  
  public boolean isSameThread() {
    return (Thread.currentThread() == getRunningThread());
  }
  
  protected boolean scheduleExecutables() {
    return !isSameThread();
  }
  
  public int getPendingTasksCount() {
    return this.pendingRunnables.size();
  }
  
  public String name() {
    return this.name;
  }
  
  public <V> CompletableFuture<V> submit(Supplier<V> supplier) {
    if (scheduleExecutables())
      return CompletableFuture.supplyAsync(supplier, this); 
    return CompletableFuture.completedFuture(supplier.get());
  }
  
  private CompletableFuture<Void> submitAsync(Runnable runnable) {
    return CompletableFuture.supplyAsync(() -> {
          runnable.run();
          return null;
        }, this);
  }
  
  @CheckReturnValue
  public CompletableFuture<Void> submit(Runnable runnable) {
    if (scheduleExecutables())
      return submitAsync(runnable); 
    runnable.run();
    return CompletableFuture.completedFuture(null);
  }
  
  public void executeBlocking(Runnable runnable) {
    if (!isSameThread()) {
      submitAsync(runnable).join();
    } else {
      runnable.run();
    } 
  }
  
  public void schedule(R r) {
    this.pendingRunnables.add(r);
    LockSupport.unpark(getRunningThread());
  }
  
  public void execute(Runnable command) {
    R task = wrapRunnable(command);
    if (scheduleExecutables()) {
      schedule(task);
    } else {
      doRunTask(task);
    } 
  }
  
  public void executeIfPossible(Runnable command) {
    execute(command);
  }
  
  protected void dropAllTasks() {
    this.pendingRunnables.clear();
  }
  
  protected void runAllTasks() {
    while (pollTask());
  }
  
  protected boolean shouldRunAllTasks() {
    return (this.blockingCount > 0);
  }
  
  protected boolean pollTask() {
    throwDelayedException();
    R task = this.pendingRunnables.peek();
    if (task == null)
      return false; 
    if (!shouldRunAllTasks() && !shouldRun(task))
      return false; 
    doRunTask(this.pendingRunnables.remove());
    return true;
  }
  
  public void managedBlock(BooleanSupplier condition) {
    this.blockingCount++;
    try {
      while (!condition.getAsBoolean()) {
        if (!pollTask())
          waitForTasks(); 
      } 
    } finally {
      this.blockingCount--;
    } 
  }
  
  protected void waitForTasks() {
    Thread.yield();
    LockSupport.parkNanos("waiting for tasks", 100000L);
  }
  
  protected void doRunTask(R task) {
    try (Zone ignored = TracyClient.beginZone("Task", SharedConstants.IS_RUNNING_IN_IDE)) {
      task.run();
    } catch (Exception e) {
      LOGGER.error(LogUtils.FATAL_MARKER, "Error executing task on {}", name(), e);
      throw e;
    } 
  }
  
  public List<MetricSampler> profiledMetrics() {
    return (List<MetricSampler>)ImmutableList.of(
        MetricSampler.create(this.name + "-pending-tasks", MetricCategory.EVENT_LOOPS, this::getPendingTasksCount));
  }
  
  public static boolean isNonRecoverable(Throwable t) {
    if (t instanceof ReportedException) {
      ReportedException r = (ReportedException)t;
      return isNonRecoverable(r.getCause());
    } 
    return (t instanceof OutOfMemoryError || t instanceof StackOverflowError);
  }
  
  private void throwDelayedException() {
    if (this.propagatesCrashes) {
      Supplier<CrashReport> delayedCrash = BlockableEventLoop.delayedCrash;
      if (delayedCrash != null)
        throw new ReportedException((CrashReport)delayedCrash.get()); 
    } 
  }
  
  public void delayCrash(CrashReport crashReport) {
    delayedCrash = (() -> crashReport);
  }
  
  public static synchronized void relayDelayCrash(CrashReport crashReport) {
    Supplier<CrashReport> delayedCrash = BlockableEventLoop.delayedCrash;
    if (delayedCrash == null) {
      BlockableEventLoop.delayedCrash = (() -> crashReport);
    } else {
      delayedCrash.get().getException().addSuppressed(crashReport.getException());
    } 
  }
  
  protected abstract boolean shouldRun(R paramR);
  
  protected abstract Thread getRunningThread();
}
