package net.minecraft.util.datafix.fixes;

import com.mojang.datafixers.DSL;
import com.mojang.datafixers.DataFix;
import com.mojang.datafixers.TypeRewriteRule;
import com.mojang.datafixers.Typed;
import com.mojang.datafixers.schemas.Schema;
import com.mojang.serialization.Dynamic;

public class EntityFallDistanceFloatToDoubleFix extends DataFix {
  private final DSL.TypeReference type;
  
  public EntityFallDistanceFloatToDoubleFix(Schema outputSchema, DSL.TypeReference type) {
    super(outputSchema, false);
    this.type = type;
  }
  
  protected TypeRewriteRule makeRule() {
    return fixTypeEverywhereTyped("EntityFallDistanceFloatToDoubleFixFor" + this.type.typeName(), getOutputSchema().getType(this.type), EntityFallDistanceFloatToDoubleFix::fixEntity);
  }
  
  private static Typed<?> fixEntity(Typed<?> entity) {
    return entity.update(DSL.remainderFinder(), remainder -> 
        remainder.renameAndFixField("FallDistance", "fall_distance", fallDistance -> fallDistance.createDouble((double)fallDistance.asFloat(0.0F))));
  }
}
