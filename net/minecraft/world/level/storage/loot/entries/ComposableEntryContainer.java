package net.minecraft.world.level.storage.loot.entries;

import java.util.Objects;
import java.util.function.Consumer;
import net.minecraft.world.level.storage.loot.LootContext;

@FunctionalInterface
public interface ComposableEntryContainer {
  public static final ComposableEntryContainer ALWAYS_FALSE = (context, output) -> false;
  
  public static final ComposableEntryContainer ALWAYS_TRUE = (context, output) -> true;
  
  default ComposableEntryContainer and(ComposableEntryContainer other) {
    Objects.requireNonNull(other);
    return (context, output) -> (expand(context, output) && other.expand(context, output));
  }
  
  default ComposableEntryContainer or(ComposableEntryContainer other) {
    Objects.requireNonNull(other);
    return (context, output) -> (expand(context, output) || other.expand(context, output));
  }
  
  boolean expand(LootContext paramLootContext, Consumer<LootPoolEntry> paramConsumer);
}
