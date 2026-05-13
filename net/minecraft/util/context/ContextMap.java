package net.minecraft.util.context;

import com.google.common.collect.Sets;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.NoSuchElementException;
import org.jetbrains.annotations.Contract;

public class ContextMap {
  private final Map<ContextKey<?>, Object> params;
  
  private ContextMap(Map<ContextKey<?>, Object> params) {
    this.params = params;
  }
  
  public boolean has(ContextKey<?> key) {
    return this.params.containsKey(key);
  }
  
  public <T> T getOrThrow(ContextKey<T> key) {
    T value = (T)this.params.get(key);
    if (value == null)
      throw new NoSuchElementException(key.name().toString()); 
    return value;
  }
  
  public <T> T getOptional(ContextKey<T> key) {
    return (T)this.params.get(key);
  }
  
  @Contract("_,!null->!null; _,_->_")
  public <T> T getOrDefault(ContextKey<T> param, T _default) {
    return (T)this.params.getOrDefault(param, _default);
  }
  
  public static class Builder {
    private final Map<ContextKey<?>, Object> params = new IdentityHashMap<>();
    
    public <T> Builder withParameter(ContextKey<T> param, T value) {
      this.params.put(param, value);
      return this;
    }
    
    public <T> Builder withOptionalParameter(ContextKey<T> param, T value) {
      if (value == null) {
        this.params.remove(param);
      } else {
        this.params.put(param, value);
      } 
      return this;
    }
    
    public <T> T getParameter(ContextKey<T> param) {
      T value = (T)this.params.get(param);
      if (value == null)
        throw new NoSuchElementException(param.name().toString()); 
      return value;
    }
    
    public <T> T getOptionalParameter(ContextKey<T> param) {
      return (T)this.params.get(param);
    }
    
    public ContextMap create(ContextKeySet paramSet) {
      Sets.SetView setView1 = Sets.difference(this.params.keySet(), paramSet.allowed());
      if (!setView1.isEmpty())
        throw new IllegalArgumentException("Parameters not allowed in this parameter set: " + String.valueOf(setView1)); 
      Sets.SetView setView2 = Sets.difference(paramSet.required(), this.params.keySet());
      if (!setView2.isEmpty())
        throw new IllegalArgumentException("Missing required parameters: " + String.valueOf(setView2)); 
      return new ContextMap(this.params);
    }
  }
}
