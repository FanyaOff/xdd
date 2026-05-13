package net.minecraft.util.datafix.fixes;

import com.mojang.datafixers.DSL;
import com.mojang.datafixers.DataFix;
import com.mojang.datafixers.TypeRewriteRule;
import com.mojang.datafixers.Typed;
import com.mojang.datafixers.schemas.Schema;
import com.mojang.serialization.Dynamic;

public class OptionsFancyGraphicsToGraphicsModeFix extends DataFix {
  public OptionsFancyGraphicsToGraphicsModeFix(Schema outputSchema) {
    super(outputSchema, true);
  }
  
  public TypeRewriteRule makeRule() {
    return fixTypeEverywhereTyped("fancyGraphics to graphicsMode", getInputSchema().getType(References.OPTIONS), input -> 
        input.update(DSL.remainderFinder(), tag -> tag.renameAndFixField("fancyGraphics", "graphicsMode", OptionsFancyGraphicsToGraphicsModeFix::fixGraphicsMode)));
  }
  
  private static <T> Dynamic<T> fixGraphicsMode(Dynamic<T> field) {
    if ("true".equals(field.asString("true")))
      return field.createString("1"); 
    return field.createString("0");
  }
}
