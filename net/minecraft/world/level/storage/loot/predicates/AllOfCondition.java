package net.minecraft.world.level.storage.loot.predicates;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import java.util.List;
import java.util.function.Function;
import net.minecraft.util.Util;

public class AllOfCondition extends CompositeLootItemCondition {
  public static final MapCodec<AllOfCondition> MAP_CODEC = createCodec(AllOfCondition::new);
  
  public static final Codec<AllOfCondition> INLINE_CODEC = createInlineCodec(AllOfCondition::new);
  
  private AllOfCondition(List<LootItemCondition> terms) {
    super(terms, Util.allOf(terms));
  }
  
  public static AllOfCondition allOf(List<LootItemCondition> terms) {
    return new AllOfCondition(List.copyOf(terms));
  }
  
  public MapCodec<AllOfCondition> codec() {
    return MAP_CODEC;
  }
  
  public static class Builder extends CompositeLootItemCondition.Builder {
    public Builder(LootItemCondition.Builder... terms) {
      super(terms);
    }
    
    public Builder and(LootItemCondition.Builder term) {
      addTerm(term);
      return this;
    }
    
    protected LootItemCondition create(List<LootItemCondition> terms) {
      return new AllOfCondition(terms);
    }
  }
  
  public static Builder allOf(LootItemCondition.Builder... terms) {
    return new Builder(terms);
  }
}
