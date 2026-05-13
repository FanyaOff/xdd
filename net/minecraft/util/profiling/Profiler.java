package net.minecraft.util.profiling;

import com.mojang.jtracy.TracyClient;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

public final class Profiler {
  private static final ThreadLocal<TracyZoneFiller> TRACY_FILLER = ThreadLocal.withInitial(TracyZoneFiller::new);
  
  private static final ThreadLocal<ProfilerFiller> ACTIVE = new ThreadLocal<>();
  
  private static final AtomicInteger ACTIVE_COUNT = new AtomicInteger();
  
  public static Scope use(ProfilerFiller filler) {
    startUsing(filler);
    return Profiler::stopUsing;
  }
  
  private static void startUsing(ProfilerFiller filler) {
    if (ACTIVE.get() != null)
      throw new IllegalStateException("Profiler is already active"); 
    ProfilerFiller active = decorateFiller(filler);
    ACTIVE.set(active);
    ACTIVE_COUNT.incrementAndGet();
    active.startTick();
  }
  
  private static void stopUsing() {
    ProfilerFiller active = ACTIVE.get();
    if (active == null)
      throw new IllegalStateException("Profiler was not active"); 
    ACTIVE.remove();
    ACTIVE_COUNT.decrementAndGet();
    active.endTick();
  }
  
  private static ProfilerFiller decorateFiller(ProfilerFiller filler) {
    return ProfilerFiller.combine(getDefaultFiller(), filler);
  }
  
  public static ProfilerFiller get() {
    if (ACTIVE_COUNT.get() == 0)
      return getDefaultFiller(); 
    return Objects.<ProfilerFiller>requireNonNullElseGet(ACTIVE.get(), Profiler::getDefaultFiller);
  }
  
  private static ProfilerFiller getDefaultFiller() {
    if (TracyClient.isAvailable())
      return TRACY_FILLER.get(); 
    return InactiveProfiler.INSTANCE;
  }
  
  public static interface Scope extends AutoCloseable {
    void close();
  }
}
