package net.minecraft.util.datafix.fixes;

import com.mojang.datafixers.DSL;
import com.mojang.datafixers.DataFix;
import com.mojang.datafixers.TypeRewriteRule;
import com.mojang.datafixers.Typed;
import com.mojang.datafixers.schemas.Schema;
import com.mojang.datafixers.types.Type;
import com.mojang.serialization.Dynamic;
import java.util.Map;
import java.util.stream.Stream;

public class CustomModelDataExpandFix extends DataFix {
  public CustomModelDataExpandFix(Schema outputSchema) {
    super(outputSchema, false);
  }
  
  protected TypeRewriteRule makeRule() {
    Type<?> componentsType = getInputSchema().getType(References.DATA_COMPONENTS);
    return fixTypeEverywhereTyped("Custom Model Data expansion", componentsType, component -> component.update(DSL.remainderFinder(), tag -> 
          tag.update("minecraft:custom_model_data", cmd -> {
              float currentValue = cmd.asNumber(Float.valueOf(0.0F)).floatValue();
              return cmd.createMap(Map.of(
                    cmd.createString("floats"), cmd.createList(Stream.of(cmd.createFloat(currentValue)))));
            })));
  }
}
