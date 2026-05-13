package net.minecraft.util;

import com.mojang.logging.LogUtils;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.Executor;
import java.util.function.Consumer;
import org.slf4j.Logger;

public class FutureChain implements TaskChainer, AutoCloseable {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  private CompletableFuture<?> head = CompletableFuture.completedFuture(null);
  
  private final Executor executor;
  
  private volatile boolean closed;
  
  public FutureChain(Executor executor) {
    this.executor = executor;
  }
  
  public <T> void append(CompletableFuture<T> preparation, Consumer<T> chainedTask) {
    this





      
      .head = this.head.thenCombine(preparation, (ignored, value) -> value).thenAcceptAsync(value -> {
          if (!this.closed)
            chainedTask.accept(value); 
        }, this.executor).exceptionally(t -> {
          if (t instanceof CompletionException) {
            CompletionException c = (CompletionException)t;
            t = c.getCause();
          } 
          if (t instanceof CancellationException) {
            CancellationException c = (CancellationException)t;
            throw c;
          } 
          LOGGER.error("Chain link failed, continuing to next one", t);
          return null;
        });
  }
  
  public void close() {
    this.closed = true;
  }
}
