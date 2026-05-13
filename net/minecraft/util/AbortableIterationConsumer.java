package net.minecraft.util;

import java.util.function.Consumer;

@FunctionalInterface
public interface AbortableIterationConsumer<T> {
  Continuation accept(T paramT);
  
  public enum Continuation {
    CONTINUE, ABORT;
    
    public boolean shouldAbort() {
      return (this == ABORT);
    }
  }
  
  static <T> AbortableIterationConsumer<T> forConsumer(Consumer<T> consumer) {
    return e -> {
        consumer.accept(e);
        return Continuation.CONTINUE;
      };
  }
}
