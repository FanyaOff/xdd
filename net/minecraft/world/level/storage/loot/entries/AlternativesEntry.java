package net.minecraft.world.level.storage.loot.entries;

import com.google.common.collect.ImmutableList;
import com.mojang.serialization.MapCodec;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.ValidationContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

public class AlternativesEntry extends CompositeEntryBase {
  public static final MapCodec<AlternativesEntry> MAP_CODEC = createCodec(AlternativesEntry::new);
  
  public static final ProblemReporter.Problem UNREACHABLE_PROBLEM = new ProblemReporter.Problem() {
      public String description() {
        return "Unreachable entry!";
      }
    };
  
  public AlternativesEntry(List<LootPoolEntryContainer> children, List<LootItemCondition> conditions) {
    super(children, conditions);
  }
  
  public MapCodec<AlternativesEntry> codec() {
    return MAP_CODEC;
  }
  
  protected ComposableEntryContainer compose(List<? extends ComposableEntryContainer> entries) {
    switch (entries.size()) {
      case 0:
      
      case 1:
      
      case 2:
      
      default:
        break;
    } 
    return (context, output) -> {
        for (ComposableEntryContainer entry : (Iterable<ComposableEntryContainer>)entries) {
          if (entry.expand(context, output))
            return true; 
        } 
        return false;
      };
  }
  
  public void validate(ValidationContext context) {
    super.validate(context);
    for (int i = 0; i < this.children.size() - 1; i++) {
      if (((LootPoolEntryContainer)this.children.get(i)).conditions.isEmpty())
        context.reportProblem(UNREACHABLE_PROBLEM); 
    } 
  }
  
  public static class Builder extends LootPoolEntryContainer.Builder<Builder> {
    private final ImmutableList.Builder<LootPoolEntryContainer> entries = ImmutableList.builder();
    
    public Builder(LootPoolEntryContainer.Builder<?>... entries) {
      for (LootPoolEntryContainer.Builder<?> entry : entries)
        this.entries.add(entry.build()); 
    }
    
    protected Builder getThis() {
      return this;
    }
    
    public Builder otherwise(LootPoolEntryContainer.Builder<?> other) {
      this.entries.add(other.build());
      return this;
    }
    
    public LootPoolEntryContainer build() {
      return new AlternativesEntry((List<LootPoolEntryContainer>)this.entries.build(), getConditions());
    }
  }
  
  public static Builder alternatives(LootPoolEntryContainer.Builder<?>... entries) {
    return new Builder(entries);
  }
  
  public static <E> Builder alternatives(Collection<E> items, Function<E, LootPoolEntryContainer.Builder<?>> provider) {
    Objects.requireNonNull(provider);
    return new Builder((LootPoolEntryContainer.Builder[])items.stream().map(provider::apply).toArray(x$0 -> new LootPoolEntryContainer.Builder[x$0]));
  }
}
