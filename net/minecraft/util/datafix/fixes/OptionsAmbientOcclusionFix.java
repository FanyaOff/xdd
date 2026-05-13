package net.minecraft.util.datafix.fixes;

import com.mojang.datafixers.DSL;
import com.mojang.datafixers.DataFix;
import com.mojang.datafixers.DataFixUtils;
import com.mojang.datafixers.TypeRewriteRule;
import com.mojang.datafixers.Typed;
import com.mojang.datafixers.schemas.Schema;
import com.mojang.serialization.Dynamic;

public class OptionsAmbientOcclusionFix extends DataFix {
  public OptionsAmbientOcclusionFix(Schema outputSchema) {
    super(outputSchema, false);
  }
  
  public TypeRewriteRule makeRule() {
    return fixTypeEverywhereTyped("OptionsAmbientOcclusionFix", getInputSchema().getType(References.OPTIONS), input -> input.update(DSL.remainderFinder(), tag -> 
          DataFixUtils.orElse(tag.get("ao").asString().map(value -> tag.set("ao", tag.createString(updateValue(value)))).result(), tag)));
  }
  
  private static String updateValue(String value) {
    switch (value) {
      case "0":
      
      case "1":
      case "2":
      
      default:
        break;
    } 
    return 

      
      value;
  }
}
