package net.minecraft.util.profiling;

import com.google.common.collect.ImmutableSet;
import com.mojang.datafixers.util.Pair;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.util.profiling.metrics.MetricCategory;

public class InactiveProfiler implements ProfileCollector {
  public static final InactiveProfiler INSTANCE = new InactiveProfiler();
  
  public void startTick() {}
  
  public void endTick() {}
  
  public void push(String name) {}
  
  public void push(Supplier<String> name) {}
  
  public void markForCharting(MetricCategory category) {}
  
  public void pop() {}
  
  public void popPush(String name) {}
  
  public void popPush(Supplier<String> name) {}
  
  public Zone zone(String name) {
    return Zone.INACTIVE;
  }
  
  public Zone zone(Supplier<String> name) {
    return Zone.INACTIVE;
  }
  
  public void incrementCounter(String name, int amount) {}
  
  public void incrementCounter(Supplier<String> name, int amount) {}
  
  public ProfileResults getResults() {
    return EmptyProfileResults.EMPTY;
  }
  
  public ActiveProfiler.PathEntry getEntry(String path) {
    return null;
  }
  
  public Set<Pair<String, MetricCategory>> getChartedPaths() {
    return (Set<Pair<String, MetricCategory>>)ImmutableSet.of();
  }
}
