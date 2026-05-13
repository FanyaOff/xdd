package net.minecraft.util.datafix.fixes;

import com.mojang.datafixers.DSL;
import com.mojang.datafixers.DataFix;
import com.mojang.datafixers.TypeRewriteRule;
import com.mojang.datafixers.Typed;
import com.mojang.datafixers.schemas.Schema;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Dynamic;

public class DebugProfileOverlayReferenceFix extends DataFix {
  public DebugProfileOverlayReferenceFix(Schema outputSchema) {
    super(outputSchema, false);
  }
  
  protected TypeRewriteRule makeRule() {
    return fixTypeEverywhereTyped("DebugProfileOverlayReferenceFix", 
        getInputSchema().getType(References.DEBUG_PROFILE), typed -> 
        typed.update(DSL.remainderFinder(), file -> 
          file.update("custom", custom -> custom.updateMapValues(pair -> pair.mapSecond(value -> {
                  if (value.asString("").equals("inF3"))
                    return value.createString("inOverlay"); 
                  return value;
                })))));
  }
}
