package net.minecraft.core.component;

import java.util.stream.Stream;

public interface DataComponentHolder extends DataComponentGetter {
  default <T> T get(DataComponentType<? extends T> type) {
    return getComponents().get(type);
  }
  
  default <T> Stream<T> getAllOfType(Class<? extends T> valueClass) {
    return getComponents().stream().map(TypedDataComponent::value).filter(value -> valueClass.isAssignableFrom(value.getClass())).map(value -> value);
  }
  
  default <T> T getOrDefault(DataComponentType<? extends T> type, T defaultValue) {
    return getComponents().getOrDefault(type, defaultValue);
  }
  
  default boolean has(DataComponentType<?> type) {
    return getComponents().has(type);
  }
  
  DataComponentMap getComponents();
}
