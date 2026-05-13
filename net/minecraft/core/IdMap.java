package net.minecraft.core;

public interface IdMap<T> extends Iterable<T> {
  public static final int DEFAULT = -1;
  
  int getId(T paramT);
  
  T byId(int paramInt);
  
  default T byIdOrThrow(int id) {
    T result = byId(id);
    if (result == null)
      throw new IllegalArgumentException("No value with id " + id); 
    return result;
  }
  
  default int getIdOrThrow(T value) {
    int id = getId(value);
    if (id == -1)
      throw new IllegalArgumentException("Can't find id for '" + String.valueOf(value) + "' in map " + String.valueOf(this)); 
    return id;
  }
  
  int size();
}
