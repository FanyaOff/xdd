package net.minecraft.util;

import java.util.function.IntConsumer;

public interface BitStorage {
  int getAndSet(int paramInt1, int paramInt2);
  
  void set(int paramInt1, int paramInt2);
  
  int get(int paramInt);
  
  long[] getRaw();
  
  int getSize();
  
  int getBits();
  
  void getAll(IntConsumer paramIntConsumer);
  
  void unpack(int[] paramArrayOfint);
  
  BitStorage copy();
}
