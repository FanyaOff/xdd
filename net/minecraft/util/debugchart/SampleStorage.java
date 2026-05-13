package net.minecraft.util.debugchart;

public interface SampleStorage {
  int capacity();
  
  int size();
  
  long get(int paramInt);
  
  long get(int paramInt1, int paramInt2);
  
  void reset();
}
