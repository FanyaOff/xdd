package net.minecraft.world.level.storage.loot.entries;

import com.google.common.collect.ImmutableList;
import com.mojang.datafixers.Products;
import com.mojang.datafixers.kinds.App;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.Validatable;
import net.minecraft.world.level.storage.loot.ValidationContext;
import net.minecraft.world.level.storage.loot.functions.FunctionUserBuilder;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctions;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

public abstract class LootPoolSingletonContainer extends LootPoolEntryContainer {
  public static final int DEFAULT_WEIGHT = 1;
  
  public static final int DEFAULT_QUALITY = 0;
  
  protected final int weight;
  
  protected final int quality;
  
  protected final List<LootItemFunction> functions;
  
  private final BiFunction<ItemStack, LootContext, ItemStack> compositeFunction;
  
  protected LootPoolSingletonContainer(int weight, int quality, List<LootItemCondition> conditions, List<LootItemFunction> functions) {
    super(conditions);
    this.weight = weight;
    this.quality = quality;
    this.functions = functions;
    this.compositeFunction = LootItemFunctions.compose(functions);
  }
  
  protected static <T extends LootPoolSingletonContainer> Products.P4<RecordCodecBuilder.Mu<T>, Integer, Integer, List<LootItemCondition>, List<LootItemFunction>> singletonFields(RecordCodecBuilder.Instance<T> i) {
    return i.group((App)
        Codec.INT.optionalFieldOf("weight", Integer.valueOf(1)).forGetter(e -> e.weight), (App)
        Codec.INT.optionalFieldOf("quality", Integer.valueOf(0)).forGetter(e -> e.quality))
      
      .and(commonFields(i).t1())
      .and((App)LootItemFunctions.ROOT_CODEC.listOf().optionalFieldOf("functions", List.of()).forGetter(e -> e.functions));
  }
  
  public void validate(ValidationContext context) {
    super.validate(context);
    Validatable.validate(context, "functions", this.functions);
  }
  
  protected abstract class EntryBase implements LootPoolEntry {
    public int getWeight(float luck) {
      return Math.max(Mth.floor((float)LootPoolSingletonContainer.this.weight + (float)LootPoolSingletonContainer.this.quality * luck), 0);
    }
  }
  
  private final LootPoolEntry entry = new EntryBase() {
      public void createItemStack(Consumer<ItemStack> output, LootContext context) {
        LootPoolSingletonContainer.this.createItemStack(LootItemFunction.decorate(LootPoolSingletonContainer.this.compositeFunction, output, context), context);
      }
    };
  
  public boolean expand(LootContext context, Consumer<LootPoolEntry> output) {
    if (canRun(context)) {
      output.accept(this.entry);
      return true;
    } 
    return false;
  }
  
  public static abstract class Builder<T extends Builder<T>> extends LootPoolEntryContainer.Builder<T> implements FunctionUserBuilder<T> {
    protected int weight = 1;
    
    protected int quality = 0;
    
    private final ImmutableList.Builder<LootItemFunction> functions = ImmutableList.builder();
    
    public T apply(LootItemFunction.Builder function) {
      this.functions.add(function.build());
      return getThis();
    }
    
    protected List<LootItemFunction> getFunctions() {
      return (List<LootItemFunction>)this.functions.build();
    }
    
    public T setWeight(int weight) {
      this.weight = weight;
      return getThis();
    }
    
    public T setQuality(int quality) {
      this.quality = quality;
      return getThis();
    }
  }
  
  private static class DummyBuilder extends Builder<DummyBuilder> {
    private final LootPoolSingletonContainer.EntryConstructor constructor;
    
    public DummyBuilder(LootPoolSingletonContainer.EntryConstructor constructor) {
      this.constructor = constructor;
    }
    
    protected DummyBuilder getThis() {
      return this;
    }
    
    public LootPoolEntryContainer build() {
      return this.constructor.build(this.weight, this.quality, getConditions(), getFunctions());
    }
  }
  
  public static Builder<?> simpleBuilder(EntryConstructor constructor) {
    return new DummyBuilder(constructor);
  }
  
  public abstract MapCodec<? extends LootPoolSingletonContainer> codec();
  
  protected abstract void createItemStack(Consumer<ItemStack> paramConsumer, LootContext paramLootContext);
  
  @FunctionalInterface
  protected static interface EntryConstructor {
    LootPoolSingletonContainer build(int param1Int1, int param1Int2, List<LootItemCondition> param1List, List<LootItemFunction> param1List1);
  }
}
