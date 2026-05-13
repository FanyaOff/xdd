package net.minecraft.util.profiling.metrics;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.WeakHashMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class MetricsRegistry {
  public static final MetricsRegistry INSTANCE = new MetricsRegistry();
  
  private final WeakHashMap<ProfilerMeasured, Void> measuredInstances = new WeakHashMap<>();
  
  public void add(ProfilerMeasured profilerMeasured) {
    this.measuredInstances.put(profilerMeasured, null);
  }
  
  public List<MetricSampler> getRegisteredSamplers() {
    Map<String, List<MetricSampler>> samplersByName = (Map<String, List<MetricSampler>>)this.measuredInstances.keySet().stream()
      .flatMap(measuredInstance -> measuredInstance.profiledMetrics().stream())
      .collect(Collectors.groupingBy(MetricSampler::getName));
    return aggregateDuplicates(samplersByName);
  }
  
  private static List<MetricSampler> aggregateDuplicates(Map<String, List<MetricSampler>> potentialDuplicates) {
    return (List<MetricSampler>)potentialDuplicates.entrySet().stream()
      .map(entry -> {
          String samplerName = (String)entry.getKey();
          List<MetricSampler> duplicateSamplers = (List<MetricSampler>)entry.getValue();
          return (duplicateSamplers.size() > 1) ? new AggregatedMetricSampler(samplerName, duplicateSamplers) : duplicateSamplers.get(0);
        }).collect(Collectors.toList());
  }
  
  private static class AggregatedMetricSampler extends MetricSampler {
    private final List<MetricSampler> delegates;
    
    private AggregatedMetricSampler(String name, List<MetricSampler> delegates) {
      super(name, MetricSampler.SamplingPhase.END_TICK, delegates.get(0).getCategory(), () -> averageValueFromDelegates(delegates), () -> beforeTick(delegates), thresholdTest(delegates));
      this.delegates = delegates;
    }
    
    private static MetricSampler.ThresholdTest thresholdTest(List<MetricSampler> delegates) {
      return value -> delegates.stream().anyMatch(delegate -> {
            if (delegate.thresholdTest != null)
              return delegate.thresholdTest.test(value); 
            return false;
          });
    }
    
    private static void beforeTick(List<MetricSampler> delegates) {
      for (MetricSampler delegate : delegates)
        delegate.onStartTick(); 
    }
    
    private static double averageValueFromDelegates(List<MetricSampler> delegates) {
      double aggregatedValue = 0.0D;
      for (MetricSampler delegate : delegates)
        aggregatedValue += delegate.getSampler().getAsDouble(); 
      return aggregatedValue / (double)delegates.size();
    }
    
    public boolean equals(Object o) {
      if (this == o)
        return true; 
      if (o == null || getClass() != o.getClass())
        return false; 
      if (!super.equals(o))
        return false; 
      AggregatedMetricSampler that = (AggregatedMetricSampler)o;
      return this.delegates.equals(that.delegates);
    }
    
    public int hashCode() {
      return Objects.hash(super.hashCode(), this.delegates);
    }
  }
}
