package net.minecraft.world.scores;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.numbers.NumberFormat;

public interface ScoreAccess {
  int get();
  
  void set(int paramInt);
  
  default int add(int count) {
    int newValue = get() + count;
    set(newValue);
    return newValue;
  }
  
  default int increment() {
    return add(1);
  }
  
  default void reset() {
    set(0);
  }
  
  boolean locked();
  
  void unlock();
  
  void lock();
  
  Component display();
  
  void display(Component paramComponent);
  
  void numberFormatOverride(NumberFormat paramNumberFormat);
}
