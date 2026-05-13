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
import java.util.function.Function;

public class AddNewChoices extends DataFix {
  private final String name;
  
  private final DSL.TypeReference type;
  
  public AddNewChoices(Schema outputSchema, String name, DSL.TypeReference type) {
    super(outputSchema, true);
    this.name = name;
    this.type = type;
  }
  
  public TypeRewriteRule makeRule() {
    TaggedChoice.TaggedChoiceType<?> inputType = getInputSchema().findChoiceType(this.type);
    TaggedChoice.TaggedChoiceType<?> outputType = getOutputSchema().findChoiceType(this.type);
    return cap(inputType, outputType);
  }
  
  private <K> TypeRewriteRule cap(TaggedChoice.TaggedChoiceType<K> inputType, TaggedChoice.TaggedChoiceType<?> outputType) {
    if (inputType.getKeyType() != outputType.getKeyType())
      throw new IllegalStateException("Could not inject: key type is not the same"); 
    TaggedChoice.TaggedChoiceType<K> outputChoiceType = (TaggedChoice.TaggedChoiceType<K>)outputType;
    return fixTypeEverywhere(this.name, (Type)inputType, (Type)outputChoiceType, ops -> input -> {
          if (!outputChoiceType.hasType(input.getFirst()))
            throw new IllegalArgumentException(String.format(Locale.ROOT, "%s: Unknown type %s in '%s'", this.name, input.getFirst(), this.type.typeName())); 
          return input;
        });
  }
}
