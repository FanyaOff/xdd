package net.minecraft.util.datafix.fixes;

import com.mojang.datafixers.DSL;
import com.mojang.datafixers.DataFix;
import com.mojang.datafixers.TypeRewriteRule;
import com.mojang.datafixers.Typed;
import com.mojang.datafixers.schemas.Schema;
import com.mojang.serialization.Dynamic;

public class OptionsMenuBlurrinessFix extends DataFix {
  public OptionsMenuBlurrinessFix(Schema outputSchema) {
    super(outputSchema, false);
  }
  
  public TypeRewriteRule makeRule() {
    return fixTypeEverywhereTyped("OptionsMenuBlurrinessFix", 
        getInputSchema().getType(References.OPTIONS), input -> 
        input.update(DSL.remainderFinder(), tag -> 
          tag.update("menuBackgroundBlurriness", value -> {
              int intValue = convertToIntRange(value.asString("0.5"));
              return value.createString(String.valueOf(intValue));
            })));
  }
  
  private int convertToIntRange(String floatBlurriness) {
    try {
      return Math.round(Float.parseFloat(floatBlurriness) * 10.0F);
    } catch (NumberFormatException e) {
      return 5;
    } 
  }
}
