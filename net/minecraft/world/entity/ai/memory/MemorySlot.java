package net.minecraft.world.entity.ai.memory;

import net.minecraft.world.entity.ai.Brain;

public class MemorySlot<T> {
  private static final long NEVER_EXPIRE = 9223372036854775807L;
  
  private T value;
  
  private long timeToLive;
  
  private MemorySlot(T value, long timeToLive) {
    this.value = value;
    this.timeToLive = timeToLive;
  }
  
  public void tick() {
    if (hasValue() && canExpire())
      if (hasExpired()) {
        clear();
      } else {
        this.timeToLive--;
      }  
  }
  
  public static <T> MemorySlot<T> create() {
    return new MemorySlot<>(null, Long.MAX_VALUE);
  }
  
  public void set(T value, long timeToLive) {
    this.value = value;
    this.timeToLive = timeToLive;
  }
  
  public void set(T value) {
    set(value, Long.MAX_VALUE);
  }
  
  public void clear() {
    this.value = null;
    this.timeToLive = Long.MAX_VALUE;
  }
  
  public boolean hasValue() {
    return (this.value != null);
  }
  
  public T value() {
    return this.value;
  }
  
  public boolean canExpire() {
    return (this.timeToLive != Long.MAX_VALUE);
  }
  
  public boolean hasExpired() {
    return (this.timeToLive <= 0L);
  }
  
  public long timeToLive() {
    return this.timeToLive;
  }
  
  public String toString() {
    if (this.value == null)
      return "<empty>"; 
    return String.valueOf(this.value) + String.valueOf(this.value);
  }
  
  public void visit(MemoryModuleType<T> type, Brain.Visitor visitor) {
    if (this.value != null) {
      if (canExpire()) {
        visitor.accept(type, this.value, this.timeToLive);
      } else {
        visitor.accept(type, this.value);
      } 
    } else {
      visitor.acceptEmpty(type);
    } 
  }
}
