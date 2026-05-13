package net.minecraft.util.datafix.fixes;

import com.mojang.datafixers.DSL;
import com.mojang.datafixers.DataFix;
import com.mojang.datafixers.TypeRewriteRule;
import com.mojang.datafixers.Typed;
import com.mojang.datafixers.schemas.Schema;
import com.mojang.serialization.Dynamic;

public class OptionsSetGraphicsPresetToCustomFix extends DataFix {
  public OptionsSetGraphicsPresetToCustomFix(Schema outputSchema) {
    super(outputSchema, true);
  }
  
  public TypeRewriteRule makeRule() {
    return fixTypeEverywhereTyped("graphicsPreset set to \"custom\"", getInputSchema().getType(References.OPTIONS), input -> input.update(DSL.remainderFinder(), tag -> 
          tag.set("graphicsPreset", tag.createString("custom"))));
  }
}
