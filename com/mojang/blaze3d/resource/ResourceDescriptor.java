package com.mojang.blaze3d.resource;

public interface ResourceDescriptor<T> {
  T allocate();
  
  default void prepare(T resource) {}
  
  void free(T paramT);
  
  default boolean canUsePhysicalResource(ResourceDescriptor<?> other) {
    return equals(other);
  }
}
