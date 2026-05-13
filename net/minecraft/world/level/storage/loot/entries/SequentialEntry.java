package net.minecraft.world.level.storage.loot.entries;

import com.google.common.collect.ImmutableList;
import com.mojang.serialization.MapCodec;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

public class SequentialEntry extends CompositeEntryBase {
  public static final MapCodec<SequentialEntry> MAP_CODEC = createCodec(SequentialEntry::new);
  
  public SequentialEntry(List<LootPoolEntryContainer> children, List<LootItemCondition> conditions) {
    super(children, conditions);
  }
  
  public MapCodec<SequentialEntry> codec() {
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
          if (!entry.expand(context, output))
            return false; 
        } 
        return true;
      };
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
    
    public Builder then(LootPoolEntryContainer.Builder<?> other) {
      this.entries.add(other.build());
      return this;
    }
    
    public LootPoolEntryContainer build() {
      return new SequentialEntry((List<LootPoolEntryContainer>)this.entries.build(), getConditions());
    }
  }
  
  public static Builder sequential(LootPoolEntryContainer.Builder<?>... entries) {
    return new Builder(entries);
  }
}
