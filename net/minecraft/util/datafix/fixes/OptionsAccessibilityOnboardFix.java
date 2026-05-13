package net.minecraft.util.datafix.fixes;

import com.mojang.datafixers.DSL;
import com.mojang.datafixers.DataFix;
import com.mojang.datafixers.TypeRewriteRule;
import com.mojang.datafixers.Typed;
import com.mojang.datafixers.schemas.Schema;
import com.mojang.serialization.Dynamic;

public class OptionsAccessibilityOnboardFix extends DataFix {
  public OptionsAccessibilityOnboardFix(Schema outputSchema) {
    super(outputSchema, false);
  }
  
  protected TypeRewriteRule makeRule() {
    return fixTypeEverywhereTyped("OptionsAccessibilityOnboardFix", 
        getInputSchema().getType(References.OPTIONS), typed -> 
        typed.update(DSL.remainderFinder(), value -> 
          value.set("onboardAccessibility", value.createString("false"))));
  }
}
