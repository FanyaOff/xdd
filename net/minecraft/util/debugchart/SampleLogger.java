package net.minecraft.util.debugchart;

public interface SampleLogger {
  void logFullSample(long[] paramArrayOflong);
  
  void logSample(long paramLong);
  
  void logPartialSample(long paramLong, int paramInt);
}
