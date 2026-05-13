package net.minecraft.world.level.storage.loot.predicates;

import com.mojang.serialization.MapCodec;
import java.util.List;
import java.util.function.Function;
import net.minecraft.util.Util;

public class AnyOfCondition extends CompositeLootItemCondition {
  public static final MapCodec<AnyOfCondition> MAP_CODEC = createCodec(AnyOfCondition::new);
  
  private AnyOfCondition(List<LootItemCondition> terms) {
    super(terms, Util.anyOf(terms));
  }
  
  public MapCodec<AnyOfCondition> codec() {
    return MAP_CODEC;
  }
  
  public static class Builder extends CompositeLootItemCondition.Builder {
    public Builder(LootItemCondition.Builder... terms) {
      super(terms);
    }
    
    public Builder or(LootItemCondition.Builder term) {
      addTerm(term);
      return this;
    }
    
    protected LootItemCondition create(List<LootItemCondition> terms) {
      return new AnyOfCondition(terms);
    }
  }
  
  public static Builder anyOf(LootItemCondition.Builder... terms) {
    return new Builder(terms);
  }
}
