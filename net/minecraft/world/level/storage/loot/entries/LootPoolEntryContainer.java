package net.minecraft.world.level.storage.loot.entries;

import com.google.common.collect.ImmutableList;
import com.mojang.datafixers.Products;
import com.mojang.datafixers.kinds.App;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.util.Util;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.Validatable;
import net.minecraft.world.level.storage.loot.ValidationContext;
import net.minecraft.world.level.storage.loot.predicates.ConditionUserBuilder;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

public abstract class LootPoolEntryContainer implements ComposableEntryContainer, Validatable {
  protected final List<LootItemCondition> conditions;
  
  private final Predicate<LootContext> compositeCondition;
  
  protected LootPoolEntryContainer(List<LootItemCondition> conditions) {
    this.conditions = conditions;
    this.compositeCondition = Util.allOf(conditions);
  }
  
  protected static <T extends LootPoolEntryContainer> Products.P1<RecordCodecBuilder.Mu<T>, List<LootItemCondition>> commonFields(RecordCodecBuilder.Instance<T> i) {
    return i.group((App)
        LootItemCondition.DIRECT_CODEC.listOf().optionalFieldOf("conditions", List.of()).forGetter(e -> e.conditions));
  }
  
  public void validate(ValidationContext output) {
    Validatable.validate(output, "conditions", this.conditions);
  }
  
  protected final boolean canRun(LootContext context) {
    return this.compositeCondition.test(context);
  }
  
  public abstract MapCodec<? extends LootPoolEntryContainer> codec();
  
  public static abstract class Builder<T extends Builder<T>> implements ConditionUserBuilder<T> {
    private final ImmutableList.Builder<LootItemCondition> conditions = ImmutableList.builder();
    
    public T when(LootItemCondition.Builder condition) {
      this.conditions.add(condition.build());
      return getThis();
    }
    
    public final T unwrap() {
      return getThis();
    }
    
    protected List<LootItemCondition> getConditions() {
      return (List<LootItemCondition>)this.conditions.build();
    }
    
    public AlternativesEntry.Builder otherwise(Builder<?> other) {
      return new AlternativesEntry.Builder(new Builder[] { this, other });
    }
    
    public EntryGroup.Builder append(Builder<?> other) {
      return new EntryGroup.Builder(new Builder[] { this, other });
    }
    
    public SequentialEntry.Builder then(Builder<?> other) {
      return new SequentialEntry.Builder(new Builder[] { this, other });
    }
    
    protected abstract T getThis();
    
    public abstract LootPoolEntryContainer build();
  }
}
