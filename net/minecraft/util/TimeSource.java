package net.minecraft.util;

import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;

@FunctionalInterface
public interface TimeSource {
  long get(TimeUnit paramTimeUnit);
  
  public static interface NanoTimeSource extends LongSupplier, TimeSource {
    default long get(TimeUnit timeUnit) {
      return timeUnit.convert(getAsLong(), TimeUnit.NANOSECONDS);
    }
  }
}
