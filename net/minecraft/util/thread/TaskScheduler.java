package net.minecraft.util.thread;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Consumer;

public interface TaskScheduler<R extends Runnable> extends AutoCloseable {
  default void close() {}
  
  default <Source> CompletableFuture<Source> scheduleWithResult(Consumer<CompletableFuture<Source>> futureConsumer) {
    CompletableFuture<Source> future = new CompletableFuture<>();
    schedule(wrapRunnable(() -> futureConsumer.accept(future)));
    return future;
  }
  
  static TaskScheduler<Runnable> wrapExecutor(final String name, final Executor executor) {
    return new TaskScheduler<>() {
        public String name() {
          return name;
        }
        
        public void schedule(Runnable runnable) {
          executor.execute(runnable);
        }
        
        public Runnable wrapRunnable(Runnable runnable) {
          return runnable;
        }
        
        public String toString() {
          return name;
        }
      };
  }
  
  String name();
  
  void schedule(R paramR);
  
  R wrapRunnable(Runnable paramRunnable);
}
