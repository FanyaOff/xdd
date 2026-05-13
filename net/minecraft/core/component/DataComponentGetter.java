package net.minecraft.core.component;

public interface DataComponentGetter {
  <T> T get(DataComponentType<? extends T> paramDataComponentType);
  
  default <T> T getOrDefault(DataComponentType<? extends T> type, T defaultValue) {
    T value = get(type);
    return (value != null) ? value : defaultValue;
  }
  
  default <T> TypedDataComponent<T> getTyped(DataComponentType<T> type) {
    T value = get(type);
    return (value != null) ? new TypedDataComponent<>(type, value) : null;
  }
}
