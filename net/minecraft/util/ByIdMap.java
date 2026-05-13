package net.minecraft.util;

import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.util.Arrays;
import java.util.Objects;
import java.util.function.IntFunction;
import java.util.function.ToIntFunction;

public class ByIdMap {
  public enum OutOfBoundsStrategy {
    ZERO, WRAP, CLAMP;
  }
  
  private static <T> IntFunction<T> createMap(ToIntFunction<T> idGetter, T[] values) {
    if (values.length == 0)
      throw new IllegalArgumentException("Empty value list"); 
    Int2ObjectOpenHashMap int2ObjectOpenHashMap = new Int2ObjectOpenHashMap();
    for (T value : values) {
      int id = idGetter.applyAsInt(value);
      T previous = (T)int2ObjectOpenHashMap.put(id, value);
      if (previous != null)
        throw new IllegalArgumentException("Duplicate entry on id " + id + ": current=" + String.valueOf(value) + ", previous=" + String.valueOf(previous)); 
    } 
    return (IntFunction<T>)int2ObjectOpenHashMap;
  }
  
  public static <T> IntFunction<T> sparse(ToIntFunction<T> idGetter, T[] values, T _default) {
    IntFunction<T> idToObject = createMap(idGetter, values);
    return id -> Objects.requireNonNullElse(idToObject.apply(id), _default);
  }
  
  private static <T> T[] createSortedArray(ToIntFunction<T> idGetter, T[] values) {
    int length = values.length;
    if (length == 0)
      throw new IllegalArgumentException("Empty value list"); 
    T[] result = (T[])values.clone();
    Arrays.fill(result, null);
    for (T value : values) {
      int id = idGetter.applyAsInt(value);
      if (id < 0 || id >= length)
        throw new IllegalArgumentException("Values are not continous, found index " + id + " for value " + String.valueOf(value)); 
      T previous = result[id];
      if (previous != null)
        throw new IllegalArgumentException("Duplicate entry on id " + id + ": current=" + String.valueOf(value) + ", previous=" + String.valueOf(previous)); 
      result[id] = value;
    } 
    for (int i = 0; i < length; i++) {
      if (result[i] == null)
        throw new IllegalArgumentException("Missing value at index: " + i); 
    } 
    return result;
  }
  
  public static <T> IntFunction<T> continuous(ToIntFunction<T> idGetter, T[] values, OutOfBoundsStrategy strategy) {
    T zeroValue;
    T[] sortedValues = createSortedArray(idGetter, values);
    int length = sortedValues.length;
    switch (strategy.ordinal()) {
      default:
        throw new MatchException(null, null);
      case 0:
        zeroValue = sortedValues[0];
      case 1:
      
      case 2:
        break;
    } 
    return id -> sortedValues[Mth.clamp(id, 0, length - 1)];
  }
}
