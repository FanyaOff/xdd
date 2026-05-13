package com.mojang.blaze3d.vulkan;

import it.unimi.dsi.fastutil.objects.ReferenceArrayList;
import it.unimi.dsi.fastutil.objects.ReferenceList;
import java.util.Objects;

public class DestructionQueue<T> implements AutoCloseable {
  private final Destroyer<T> destroyCallback;
  
  private final ReferenceList<ReferenceArrayList<T>> destructionQueues;
  
  private int currentDestructionQueueIndex = 0;
  
  public DestructionQueue(int internalQueueCount, Destroyer<T> destroyCallback) {
    this.destroyCallback = destroyCallback;
    this.destructionQueues = new ReferenceArrayList(internalQueueCount);
    for (int i = 0; i < internalQueueCount; i++)
      this.destructionQueues.add(new ReferenceArrayList()); 
  }
  
  public void close() {
    for (int i = 0; i < this.destructionQueues.size(); i++) {
      if (rotate())
        i = 0; 
    } 
  }
  
  public boolean rotate() {
    this.currentDestructionQueueIndex++;
    this.currentDestructionQueueIndex %= this.destructionQueues.size();
    ReferenceArrayList<T> currentQueue = (ReferenceArrayList<T>)this.destructionQueues.set(this.currentDestructionQueueIndex, new ReferenceArrayList());
    if (currentQueue.isEmpty())
      return false; 
    this.destroyCallback.begin(currentQueue.size());
    Objects.requireNonNull(this.destroyCallback);
    currentQueue.forEach(this.destroyCallback::destroy);
    this.destroyCallback.end();
    return true;
  }
  
  public void add(T t) {
    ReferenceArrayList<T> currentQueue = (ReferenceArrayList<T>)this.destructionQueues.get(this.currentDestructionQueueIndex);
    currentQueue.add(t);
  }
  
  public static interface Destroyer<T> {
    default void begin(int count) {}
    
    void destroy(T param1T);
    
    default void end() {}
  }
}
