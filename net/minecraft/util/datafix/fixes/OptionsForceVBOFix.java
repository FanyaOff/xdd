package net.minecraft.util.datafix.fixes;

import com.mojang.datafixers.DSL;
import com.mojang.datafixers.DataFix;
import com.mojang.datafixers.TypeRewriteRule;
import com.mojang.datafixers.Typed;
import com.mojang.datafixers.schemas.Schema;
import com.mojang.serialization.Dynamic;

public class OptionsForceVBOFix extends DataFix {
  public OptionsForceVBOFix(Schema outputSchema, boolean changesType) {
    super(outputSchema, changesType);
  }
  
  public TypeRewriteRule makeRule() {
    return fixTypeEverywhereTyped("OptionsForceVBOFix", getInputSchema().getType(References.OPTIONS), input -> input.update(DSL.remainderFinder(), tag -> 
          tag.set("useVbo", tag.createString("true"))));
  }
}
