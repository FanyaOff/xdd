package net.minecraft.client.multiplayer;

import java.util.function.Function;

public class CacheSlot<C extends CacheSlot.Cleaner<C>, D> {
  private final Function<C, D> operation;
  
  private C context;
  
  private D value;
  
  public CacheSlot(Function<C, D> operation) {
    this.operation = operation;
  }
  
  public D compute(C context) {
    if (context == this.context && this.value != null)
      return this.value; 
    D newValue = this.operation.apply(context);
    this.value = newValue;
    this.context = context;
    context.registerForCleaning(this);
    return newValue;
  }
  
  public void clear() {
    this.value = null;
    this.context = null;
  }
  
  @FunctionalInterface
  public static interface Cleaner<C extends Cleaner<C>> {
    void registerForCleaning(CacheSlot<C, ?> param1CacheSlot);
  }
}
