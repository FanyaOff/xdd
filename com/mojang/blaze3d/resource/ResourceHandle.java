package com.mojang.blaze3d.resource;

public interface ResourceHandle<T> {
  public static final ResourceHandle<?> INVALID_HANDLE = () -> {
      throw new IllegalStateException("Cannot dereference handle with no underlying resource");
    };
  
  T get();
  
  static <T> ResourceHandle<T> invalid() {
    return (ResourceHandle<T>)INVALID_HANDLE;
  }
}
