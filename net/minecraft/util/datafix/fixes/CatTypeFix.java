package net.minecraft.util.datafix.fixes;

import com.mojang.datafixers.DSL;
import com.mojang.datafixers.Typed;
import com.mojang.datafixers.schemas.Schema;
import com.mojang.serialization.Dynamic;

public class CatTypeFix extends NamedEntityFix {
  public CatTypeFix(Schema outputSchema, boolean changesType) {
    super(outputSchema, changesType, "CatTypeFix", References.ENTITY, "minecraft:cat");
  }
  
  public Dynamic<?> fixTag(Dynamic<?> input) {
    if (input.get("CatType").asInt(0) == 9)
      return input.set("CatType", input.createInt(10)); 
    return input;
  }
  
  protected Typed<?> fix(Typed<?> entity) {
    return entity.update(DSL.remainderFinder(), this::fixTag);
  }
}
