package net.minecraft.util.profiling;

import com.google.common.base.Splitter;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.mojang.logging.LogUtils;
import it.unimi.dsi.fastutil.objects.Object2LongMap;
import it.unimi.dsi.fastutil.objects.Object2LongMaps;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.ReportType;
import net.minecraft.SharedConstants;
import org.apache.commons.io.IOUtils;
import org.apache.commons.lang3.ObjectUtils;
import org.slf4j.Logger;

public class FilledProfileResults implements ProfileResults {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  private static final ProfilerPathEntry EMPTY = new ProfilerPathEntry() {
      public long getDuration() {
        return 0L;
      }
      
      public long getMaxDuration() {
        return 0L;
      }
      
      public long getCount() {
        return 0L;
      }
      
      public Object2LongMap<String> getCounters() {
        return Object2LongMaps.emptyMap();
      }
    };
  
  private static final Splitter SPLITTER = Splitter.on('\036');
  
  private static final Comparator<Map.Entry<String, CounterCollector>> COUNTER_ENTRY_COMPARATOR = Map.Entry.<String, CounterCollector>comparingByValue(Comparator.comparingLong(c -> c.totalValue)).reversed();
  
  private final Map<String, ? extends ProfilerPathEntry> entries;
  
  private final long startTimeNano;
  
  private final int startTimeTicks;
  
  private final long endTimeNano;
  
  private final int endTimeTicks;
  
  private final int tickDuration;
  
  public FilledProfileResults(Map<String, ? extends ProfilerPathEntry> entries, long startTimeNano, int startTimeTicks, long endTimeNano, int endTimeTicks) {
    this.entries = entries;
    this.startTimeNano = startTimeNano;
    this.startTimeTicks = startTimeTicks;
    this.endTimeNano = endTimeNano;
    this.endTimeTicks = endTimeTicks;
    this.tickDuration = endTimeTicks - startTimeTicks;
  }
  
  private ProfilerPathEntry getEntry(String path) {
    ProfilerPathEntry result = this.entries.get(path);
    return (result != null) ? result : EMPTY;
  }
  
  public List<ResultField> getTimes(String path) {
    String rawPath = path;
    ProfilerPathEntry rootEntry = getEntry("root");
    long globalTime = rootEntry.getDuration();
    ProfilerPathEntry currentEntry = getEntry(path);
    long selfTime = currentEntry.getDuration();
    long selfCount = currentEntry.getCount();
    List<ResultField> result = Lists.newArrayList();
    if (!path.isEmpty())
      path = path + "\036"; 
    long totalTime = 0L;
    for (String key : this.entries.keySet()) {
      if (isDirectChild(path, key))
        totalTime += getEntry(key).getDuration(); 
    } 
    float oldTime = (float)totalTime;
    if (totalTime < selfTime)
      totalTime = selfTime; 
    if (globalTime < totalTime)
      globalTime = totalTime; 
    for (String key : this.entries.keySet()) {
      if (isDirectChild(path, key)) {
        ProfilerPathEntry entry = getEntry(key);
        long time = entry.getDuration();
        double timePercentage = (double)time * 100.0D / (double)totalTime;
        double globalPercentage = (double)time * 100.0D / (double)globalTime;
        String name = key.substring(path.length());
        result.add(new ResultField(name, timePercentage, globalPercentage, entry.getCount()));
      } 
    } 
    if ((float)totalTime > oldTime)
      result.add(new ResultField("unspecified", (double)((float)totalTime - oldTime) * 100.0D / (double)totalTime, (double)((float)totalTime - oldTime) * 100.0D / (double)globalTime, selfCount)); 
    Collections.sort(result);
    result.add(0, new ResultField(rawPath, 100.0D, (double)totalTime * 100.0D / (double)globalTime, selfCount));
    return result;
  }
  
  private static boolean isDirectChild(String path, String test) {
    return (test.length() > path.length() && test.startsWith(path) && test.indexOf('\036', path.length() + 1) < 0);
  }
  
  private Map<String, CounterCollector> getCounterValues() {
    Map<String, CounterCollector> result = Maps.newTreeMap();
    this.entries.forEach((path, entry) -> {
          Object2LongMap<String> counters = entry.getCounters();
          if (!counters.isEmpty()) {
            List<String> pathSegments = SPLITTER.splitToList(path);
            counters.forEach((counter, value) -> 
                result.computeIfAbsent(counter, k -> new CounterCollector()).addValue(pathSegments.iterator(), value));
          } 
        });
    return result;
  }
  
  public long getStartTimeNano() {
    return this.startTimeNano;
  }
  
  public int getStartTimeTicks() {
    return this.startTimeTicks;
  }
  
  public long getEndTimeNano() {
    return this.endTimeNano;
  }
  
  public int getEndTimeTicks() {
    return this.endTimeTicks;
  }
  
  public boolean saveResults(Path file) {
    Writer writer = null;
    try {
      Files.createDirectories(file.getParent());
      writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8);
      writer.write(getProfilerResults(getNanoDuration(), getTickDuration()));
      return true;
    } catch (Throwable t) {
      LOGGER.error("Could not save profiler results to {}", file, t);
      return false;
    } finally {
      IOUtils.closeQuietly(writer);
    } 
  }
  
  protected String getProfilerResults(long timespan, int tickspan) {
    StringBuilder builder = new StringBuilder();
    ReportType.PROFILE.appendHeader(builder, List.of());
    builder.append("Version: ").append(SharedConstants.getCurrentVersion().id()).append('\n');
    builder.append("Time span: ").append(timespan / 1000000L).append(" ms\n");
    builder.append("Tick span: ").append(tickspan).append(" ticks\n");
    builder.append("// This is approximately ").append(String.format(Locale.ROOT, "%.2f", (float)tickspan / ((float)timespan / 1.0E9F))).append(" ticks per second. It should be ").append(20).append(" ticks per second\n\n");
    builder.append("--- BEGIN PROFILE DUMP ---\n\n");
    appendProfilerResults(0, "root", builder);
    builder.append("--- END PROFILE DUMP ---\n\n");
    Map<String, CounterCollector> counters = getCounterValues();
    if (!counters.isEmpty()) {
      builder.append("--- BEGIN COUNTER DUMP ---\n\n");
      appendCounters(counters, builder, tickspan);
      builder.append("--- END COUNTER DUMP ---\n\n");
    } 
    return builder.toString();
  }
  
  public String getProfilerResults() {
    StringBuilder builder = new StringBuilder();
    appendProfilerResults(0, "root", builder);
    return builder.toString();
  }
  
  private static StringBuilder indentLine(StringBuilder builder, int depth) {
    builder.append(String.format(Locale.ROOT, "[%02d] ", depth));
    for (int j = 0; j < depth; j++)
      builder.append("|   "); 
    return builder;
  }
  
  private void appendProfilerResults(int depth, String path, StringBuilder builder) {
    List<ResultField> results = getTimes(path);
    Object2LongMap<String> counters = ObjectUtils.<ProfilerPathEntry>firstNonNull(this.entries.get(path), EMPTY).getCounters();
    counters.forEach((id, value) -> 
        indentLine(builder, depth)
        .append('#')
        .append(id)
        .append(' ')
        .append(value)
        .append('/')
        .append(value / (long)this.tickDuration)
        .append('\n'));
    if (results.size() < 3)
      return; 
    for (int i = 1; i < results.size(); i++) {
      ResultField result = results.get(i);
      indentLine(builder, depth)
        .append(result.name)
        .append('(')
        .append(result.count)
        .append('/')
        .append(String.format(Locale.ROOT, "%.0f", (float)result.count / (float)this.tickDuration))
        .append(')')
        .append(" - ")
        .append(String.format(Locale.ROOT, "%.2f", result.percentage)).append("%/")
        .append(String.format(Locale.ROOT, "%.2f", result.globalPercentage)).append("%\n");
      if (!"unspecified".equals(result.name))
        try {
          appendProfilerResults(depth + 1, path + "\036" + path, builder);
        } catch (Exception e) {
          builder.append("[[ EXCEPTION ").append(e).append(" ]]");
        }  
    } 
  }
  
  private void appendCounterResults(int depth, String name, CounterCollector result, int tickspan, StringBuilder builder) {
    indentLine(builder, depth)
      .append(name).append(" total:")
      .append(result.selfValue).append('/')
      .append(result.totalValue).append(" average: ")
      .append(result.selfValue / (long)tickspan)
      .append('/')
      .append(result.totalValue / (long)tickspan)
      .append('\n');
    result.children.entrySet().stream().sorted(COUNTER_ENTRY_COMPARATOR).forEach(e -> appendCounterResults(depth + 1, (String)e.getKey(), (CounterCollector)e.getValue(), tickspan, builder));
  }
  
  private void appendCounters(Map<String, CounterCollector> counters, StringBuilder builder, int tickspan) {
    counters.forEach((counter, counterRoot) -> {
          builder.append("-- Counter: ").append(counter).append(" --\n");
          appendCounterResults(0, "root", counterRoot.children.get("root"), tickspan, builder);
          builder.append("\n\n");
        });
  }
  
  public int getTickDuration() {
    return this.tickDuration;
  }
  
  private static class CounterCollector {
    private long selfValue;
    
    private long totalValue;
    
    private final Map<String, CounterCollector> children = Maps.newHashMap();
    
    public void addValue(Iterator<String> path, long value) {
      this.totalValue += value;
      if (!path.hasNext()) {
        this.selfValue += value;
      } else {
        this.children.computeIfAbsent(path.next(), k -> new CounterCollector()).addValue(path, value);
      } 
    }
  }
}
