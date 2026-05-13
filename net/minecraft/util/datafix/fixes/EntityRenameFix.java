package net.minecraft.util.datafix.fixes;

import com.mojang.datafixers.DataFix;
import com.mojang.datafixers.TypeRewriteRule;
import com.mojang.datafixers.Typed;
import com.mojang.datafixers.schemas.Schema;
import com.mojang.datafixers.types.Type;
import com.mojang.datafixers.types.templates.TaggedChoice;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.DynamicOps;
import java.util.Locale;
import java.util.function.Function;
import net.minecraft.util.Util;
import net.minecraft.util.datafix.ExtraDataFixUtils;

public abstract class EntityRenameFix extends DataFix {
  protected final String name;
  
  public EntityRenameFix(String name, Schema outputSchema, boolean changesType) {
    super(outputSchema, changesType);
    this.name = name;
  }
  
  public TypeRewriteRule makeRule() {
    TaggedChoice.TaggedChoiceType<String> oldType = getInputSchema().findChoiceType(References.ENTITY);
    TaggedChoice.TaggedChoiceType<String> newType = getOutputSchema().findChoiceType(References.ENTITY);
    Function<String, Type<?>> patchedInputTypes = Util.memoize((Function<String, Type<?>>)(name -> {
          Type<?> type = (Type)oldType.types().get(name);
          return ExtraDataFixUtils.patchSubType(type, (Type<?>)oldType, (Type<?>)newType);
        }));
    return fixTypeEverywhere(this.name, (Type)oldType, (Type)newType, ops -> input -> {
          String oldName = (String)input.getFirst();
          Type<?> oldEntityType = patchedInputTypes.apply(oldName);
          Pair<String, Typed<?>> newEntity = fix(oldName, getEntity(input.getSecond(), ops, oldEntityType));
          Type<?> expectedType = (Type)newType.types().get(newEntity.getFirst());
          if (!expectedType.equals(((Typed)newEntity.getSecond()).getType(), true, true))
            throw new IllegalStateException(String.format(Locale.ROOT, "Dynamic type check failed: %s not equal to %s", expectedType, ((Typed)newEntity.getSecond()).getType())); 
          return Pair.of(newEntity.getFirst(), ((Typed)newEntity.getSecond()).getValue());
        });
  }
  
  private <A> Typed<A> getEntity(Object input, DynamicOps<?> ops, Type<A> oldEntityType) {
    return new Typed(oldEntityType, ops, input);
  }
  
  protected abstract Pair<String, Typed<?>> fix(String paramString, Typed<?> paramTyped);
}
