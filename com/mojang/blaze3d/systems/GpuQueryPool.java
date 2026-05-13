package com.mojang.blaze3d.systems;

import java.util.OptionalLong;

public interface GpuQueryPool extends AutoCloseable {
  int size();
  
  OptionalLong getValue(int paramInt);
  
  OptionalLong[] getValues(int paramInt1, int paramInt2);
  
  void close();
}
