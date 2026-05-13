package net.minecraft.resources;

@FunctionalInterface
public interface DependantName<T, V> {
  V get(ResourceKey<T> paramResourceKey);
  
  static <T, V> DependantName<T, V> fixed(V value) {
    return id -> value;
  }
}
