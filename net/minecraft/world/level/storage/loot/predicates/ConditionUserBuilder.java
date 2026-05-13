package net.minecraft.world.level.storage.loot.predicates;

import java.util.function.Function;

public interface ConditionUserBuilder<T extends ConditionUserBuilder<T>> {
  T when(LootItemCondition.Builder paramBuilder);
  
  default <E> T when(Iterable<E> collection, Function<E, LootItemCondition.Builder> conditionProvider) {
    T result = unwrap();
    for (E value : (Iterable<E>)collection)
      result = result.when(conditionProvider.apply(value)); 
    return result;
  }
  
  T unwrap();
}
