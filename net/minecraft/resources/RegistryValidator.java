package net.minecraft.resources;

import java.util.Map;
import net.minecraft.core.Registry;

@FunctionalInterface
public interface RegistryValidator<T> {
  public static final RegistryValidator<?> NONE = (paramRegistry, paramMap) -> {
    
    };
  
  public static final RegistryValidator<?> NON_EMPTY = (registry, loadingErrors) -> {
      if (registry.size() == 0)
        loadingErrors.put(registry.key(), new IllegalStateException("Registry must be non-empty: " + String.valueOf(registry.key().identifier()))); 
    };
  
  static <T> RegistryValidator<T> none() {
    return (RegistryValidator<T>)NONE;
  }
  
  static <T> RegistryValidator<T> nonEmpty() {
    return (RegistryValidator<T>)NON_EMPTY;
  }
  
  void validate(Registry<T> paramRegistry, Map<ResourceKey<?>, Exception> paramMap);
}
