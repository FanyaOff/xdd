package net.minecraft.world.level.storage.loot.functions;

import java.util.Arrays;
import java.util.function.Function;

public interface FunctionUserBuilder<T extends FunctionUserBuilder<T>> {
  T apply(LootItemFunction.Builder paramBuilder);
  
  default <E> T apply(Iterable<E> collection, Function<E, LootItemFunction.Builder> functionProvider) {
    T result = unwrap();
    for (E value : (Iterable<E>)collection)
      result = result.apply(functionProvider.apply(value)); 
    return result;
  }
  
  default <E> T apply(E[] collection, Function<E, LootItemFunction.Builder> functionProvider) {
    return apply(Arrays.asList(collection), functionProvider);
  }
  
  T unwrap();
}
