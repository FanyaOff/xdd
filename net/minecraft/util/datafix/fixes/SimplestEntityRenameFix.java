package net.minecraft.util.datafix.fixes;

import com.mojang.datafixers.DSL;
import com.mojang.datafixers.DataFix;
import com.mojang.datafixers.TypeRewriteRule;
import com.mojang.datafixers.schemas.Schema;
import com.mojang.datafixers.types.Type;
import com.mojang.datafixers.types.templates.TaggedChoice;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.DynamicOps;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Function;
import net.minecraft.util.datafix.schemas.NamespacedSchema;

public abstract class SimplestEntityRenameFix extends DataFix {
  private final String name;
  
  public SimplestEntityRenameFix(String name, Schema outputSchema, boolean changesType) {
    super(outputSchema, changesType);
    this.name = name;
  }
  
  public TypeRewriteRule makeRule() {
    TaggedChoice.TaggedChoiceType<String> oldType = getInputSchema().findChoiceType(References.ENTITY);
    TaggedChoice.TaggedChoiceType<String> newType = getOutputSchema().findChoiceType(References.ENTITY);
    Type<Pair<String, String>> entityNameType = DSL.named(References.ENTITY_NAME.typeName(), NamespacedSchema.namespacedString());
    if (!Objects.equals(getOutputSchema().getType(References.ENTITY_NAME), entityNameType))
      throw new IllegalStateException("Entity name type is not what was expected."); 
    return TypeRewriteRule.seq(
        fixTypeEverywhere(this.name, (Type)oldType, (Type)newType, ops -> input -> input.mapFirst(oldName -> {
              String newName = rename(oldName);
              Type<?> oldEntityType = (Type)oldType.types().get(oldName);
              Type<?> newEntityType = (Type)newType.types().get(newName);
              if (!newEntityType.equals(oldEntityType, true, true))
                throw new IllegalStateException(String.format(Locale.ROOT, "Dynamic type check failed: %s not equal to %s", newEntityType, oldEntityType)); 
              return newName;
            })), fixTypeEverywhere(this.name + " for entity name", entityNameType, ops -> input -> input.mapSecond(this::rename)));
  }
  
  protected abstract String rename(String paramString);
}
