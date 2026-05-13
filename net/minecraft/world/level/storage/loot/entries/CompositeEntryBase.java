package net.minecraft.world.level.storage.loot.entries;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.Validatable;
import net.minecraft.world.level.storage.loot.ValidationContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

public abstract class CompositeEntryBase extends LootPoolEntryContainer {
  public static final ProblemReporter.Problem NO_CHILDREN_PROBLEM = new ProblemReporter.Problem() {
      public String description() {
        return "Empty children list";
      }
    };
  
  protected final List<LootPoolEntryContainer> children;
  
  private final ComposableEntryContainer composedChildren;
  
  @FunctionalInterface
  public static interface CompositeEntryConstructor<T extends CompositeEntryBase> {
    T create(List<LootPoolEntryContainer> param1List, List<LootItemCondition> param1List1);
  }
  
  protected CompositeEntryBase(List<LootPoolEntryContainer> children, List<LootItemCondition> conditions) {
    super(conditions);
    this.children = children;
    this.composedChildren = compose(children);
  }
  
  public abstract MapCodec<? extends CompositeEntryBase> codec();
  
  public void validate(ValidationContext context) {
    super.validate(context);
    if (this.children.isEmpty())
      context.reportProblem(NO_CHILDREN_PROBLEM); 
    Validatable.validate(context, "children", this.children);
  }
  
  protected abstract ComposableEntryContainer compose(List<? extends ComposableEntryContainer> paramList);
  
  public final boolean expand(LootContext context, Consumer<LootPoolEntry> output) {
    if (!canRun(context))
      return false; 
    return this.composedChildren.expand(context, output);
  }
  
  public static <T extends CompositeEntryBase> MapCodec<T> createCodec(CompositeEntryConstructor<T> constructor) {
    return RecordCodecBuilder.mapCodec(i -> {
          Objects.requireNonNull(constructor);
          return i.group((App)LootPoolEntries.CODEC.listOf().optionalFieldOf("children", List.of()).forGetter(e -> e.children)).and(commonFields(i).t1()).apply((Applicative)i, constructor::create);
        });
  }
}
