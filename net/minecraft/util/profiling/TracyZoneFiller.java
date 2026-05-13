package net.minecraft.util.profiling;

import com.mojang.jtracy.Plot;
import com.mojang.jtracy.TracyClient;
import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.minecraft.SharedConstants;
import net.minecraft.util.profiling.metrics.MetricCategory;
import org.slf4j.Logger;

public class TracyZoneFiller implements ProfilerFiller {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  private static final StackWalker STACK_WALKER = StackWalker.getInstance(Set.of(StackWalker.Option.RETAIN_CLASS_REFERENCE), 5);
  
  private final List<com.mojang.jtracy.Zone> activeZones = new ArrayList<>();
  
  private final Map<String, PlotAndValue> plots = new HashMap<>();
  
  private final String name;
  
  public TracyZoneFiller() {
    this.name = Thread.currentThread().getName();
  }
  
  public void startTick() {}
  
  public void endTick() {
    for (PlotAndValue plotAndValue : this.plots.values())
      plotAndValue.set(0); 
  }
  
  public void push(String name) {
    String function = "";
    String file = "";
    int line = 0;
    if (SharedConstants.IS_RUNNING_IN_IDE) {
      Optional<StackWalker.StackFrame> result = STACK_WALKER.walk(s -> s.filter(frame -> (frame.getDeclaringClass() != TracyZoneFiller.class && frame.getDeclaringClass() != ProfilerFiller.CombinedProfileFiller.class)).findFirst());
      if (result.isPresent()) {
        StackWalker.StackFrame frame = result.get();
        function = frame.getMethodName();
        file = frame.getFileName();
        line = frame.getLineNumber();
      } 
    } 
    com.mojang.jtracy.Zone zone = TracyClient.beginZone(name, function, file, line);
    this.activeZones.add(zone);
  }
  
  public void push(Supplier<String> name) {
    push(name.get());
  }
  
  public void pop() {
    if (this.activeZones.isEmpty()) {
      LOGGER.error("Tried to pop one too many times! Mismatched push() and pop()?");
      return;
    } 
    com.mojang.jtracy.Zone zone = this.activeZones.removeLast();
    zone.close();
  }
  
  public void popPush(String name) {
    pop();
    push(name);
  }
  
  public void popPush(Supplier<String> name) {
    pop();
    push(name.get());
  }
  
  public void markForCharting(MetricCategory category) {}
  
  public void incrementCounter(String name, int amount) {
    this.plots.computeIfAbsent(name, s -> new PlotAndValue(this.name + " " + this.name)).add(amount);
  }
  
  public void incrementCounter(Supplier<String> name, int amount) {
    incrementCounter(name.get(), amount);
  }
  
  private com.mojang.jtracy.Zone activeZone() {
    return this.activeZones.getLast();
  }
  
  public void addZoneText(String text) {
    activeZone().addText(text);
  }
  
  public void addZoneValue(long value) {
    activeZone().addValue(value);
  }
  
  public void setZoneColor(int color) {
    activeZone().setColor(color);
  }
  
  private static final class PlotAndValue {
    private final Plot plot;
    
    private int value;
    
    private PlotAndValue(String name) {
      this.plot = TracyClient.createPlot(name);
      this.value = 0;
    }
    
    public void set(int value) {
      this.value = value;
      this.plot.setValue((double)value);
    }
    
    public void add(int amount) {
      set(this.value + amount);
    }
  }
}
