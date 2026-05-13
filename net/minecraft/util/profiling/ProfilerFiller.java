package net.minecraft.util.profiling;

import java.util.function.Supplier;
import net.minecraft.util.profiling.metrics.MetricCategory;

public interface ProfilerFiller {
  public static final String ROOT = "root";
  
  void startTick();
  
  void endTick();
  
  void push(String paramString);
  
  void push(Supplier<String> paramSupplier);
  
  void pop();
  
  void popPush(String paramString);
  
  void popPush(Supplier<String> paramSupplier);
  
  default void addZoneText(String text) {}
  
  default void addZoneValue(long value) {}
  
  default void setZoneColor(int color) {}
  
  default Zone zone(String name) {
    push(name);
    return new Zone(this);
  }
  
  default Zone zone(Supplier<String> name) {
    push(name);
    return new Zone(this);
  }
  
  void markForCharting(MetricCategory paramMetricCategory);
  
  default void incrementCounter(String name) {
    incrementCounter(name, 1);
  }
  
  void incrementCounter(String paramString, int paramInt);
  
  default void incrementCounter(Supplier<String> name) {
    incrementCounter(name, 1);
  }
  
  void incrementCounter(Supplier<String> paramSupplier, int paramInt);
  
  static ProfilerFiller combine(ProfilerFiller first, ProfilerFiller second) {
    if (first == InactiveProfiler.INSTANCE)
      return second; 
    if (second == InactiveProfiler.INSTANCE)
      return first; 
    return new CombinedProfileFiller(first, second);
  }
  
  public static class CombinedProfileFiller implements ProfilerFiller {
    private final ProfilerFiller first;
    
    private final ProfilerFiller second;
    
    public CombinedProfileFiller(ProfilerFiller first, ProfilerFiller second) {
      this.first = first;
      this.second = second;
    }
    
    public void startTick() {
      this.first.startTick();
      this.second.startTick();
    }
    
    public void endTick() {
      this.first.endTick();
      this.second.endTick();
    }
    
    public void push(String name) {
      this.first.push(name);
      this.second.push(name);
    }
    
    public void push(Supplier<String> name) {
      this.first.push(name);
      this.second.push(name);
    }
    
    public void markForCharting(MetricCategory category) {
      this.first.markForCharting(category);
      this.second.markForCharting(category);
    }
    
    public void pop() {
      this.first.pop();
      this.second.pop();
    }
    
    public void popPush(String name) {
      this.first.popPush(name);
      this.second.popPush(name);
    }
    
    public void popPush(Supplier<String> name) {
      this.first.popPush(name);
      this.second.popPush(name);
    }
    
    public void incrementCounter(String name, int amount) {
      this.first.incrementCounter(name, amount);
      this.second.incrementCounter(name, amount);
    }
    
    public void incrementCounter(Supplier<String> name, int amount) {
      this.first.incrementCounter(name, amount);
      this.second.incrementCounter(name, amount);
    }
    
    public void addZoneText(String text) {
      this.first.addZoneText(text);
      this.second.addZoneText(text);
    }
    
    public void addZoneValue(long value) {
      this.first.addZoneValue(value);
      this.second.addZoneValue(value);
    }
    
    public void setZoneColor(int color) {
      this.first.setZoneColor(color);
      this.second.setZoneColor(color);
    }
  }
}
