package net.minecraft.util.datafix.fixes;

import com.mojang.datafixers.DSL;
import com.mojang.datafixers.Typed;
import com.mojang.datafixers.schemas.Schema;
import com.mojang.serialization.Dynamic;

public class StriderGravityFix extends NamedEntityFix {
  public StriderGravityFix(Schema outputSchema, boolean changesType) {
    super(outputSchema, changesType, "StriderGravityFix", References.ENTITY, "minecraft:strider");
  }
  
  public Dynamic<?> fixTag(Dynamic<?> input) {
    if (input.get("NoGravity").asBoolean(false))
      return input.set("NoGravity", input.createBoolean(false)); 
    return input;
  }
  
  protected Typed<?> fix(Typed<?> entity) {
    return entity.update(DSL.remainderFinder(), this::fixTag);
  }
}
