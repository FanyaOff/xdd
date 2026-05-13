package net.minecraft.util.profiling;

import java.nio.file.Path;
import java.util.List;

public interface ProfileResults {
  public static final char PATH_SEPARATOR = '\036';
  
  List<ResultField> getTimes(String paramString);
  
  boolean saveResults(Path paramPath);
  
  long getStartTimeNano();
  
  int getStartTimeTicks();
  
  long getEndTimeNano();
  
  int getEndTimeTicks();
  
  default long getNanoDuration() {
    return getEndTimeNano() - getStartTimeNano();
  }
  
  default int getTickDuration() {
    return getEndTimeTicks() - getStartTimeTicks();
  }
  
  String getProfilerResults();
  
  static String demanglePath(String path) {
    return path.replace('\036', '.');
  }
}
