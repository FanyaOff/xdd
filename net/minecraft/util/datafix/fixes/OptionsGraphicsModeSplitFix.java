package net.minecraft.util.datafix.fixes;

import com.mojang.datafixers.DSL;
import com.mojang.datafixers.DataFix;
import com.mojang.datafixers.DataFixUtils;
import com.mojang.datafixers.TypeRewriteRule;
import com.mojang.datafixers.Typed;
import com.mojang.datafixers.schemas.Schema;
import com.mojang.serialization.Dynamic;

public class OptionsGraphicsModeSplitFix extends DataFix {
  private final String newFieldName;
  
  private final String valueIfFast;
  
  private final String valueIfFancy;
  
  private final String valueIfFabulous;
  
  public OptionsGraphicsModeSplitFix(Schema outputSchema, String newFieldName, String valueIfFast, String valueIfFancy, String valueIfFabulous) {
    super(outputSchema, true);
    this.newFieldName = newFieldName;
    this.valueIfFast = valueIfFast;
    this.valueIfFancy = valueIfFancy;
    this.valueIfFabulous = valueIfFabulous;
  }
  
  public TypeRewriteRule makeRule() {
    return fixTypeEverywhereTyped("graphicsMode split to " + this.newFieldName, getInputSchema().getType(References.OPTIONS), input -> input.update(DSL.remainderFinder(), tag -> 
          DataFixUtils.orElseGet(
            tag.get("graphicsMode").asString().map(mode -> tag.set(this.newFieldName, tag.createString(getValue(mode)))).result(), () -> 
            tag.set(this.newFieldName, tag.createString(this.valueIfFancy)))));
  }
  
  private String getValue(String mode) {
    switch (mode) {
      case "2":
      
      case "0":
      
      default:
        break;
    } 
    return 

      
      this.valueIfFancy;
  }
}
