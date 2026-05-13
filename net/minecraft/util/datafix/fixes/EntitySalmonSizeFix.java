package net.minecraft.util.datafix.fixes;

import com.mojang.datafixers.DSL;
import com.mojang.datafixers.Typed;
import com.mojang.datafixers.schemas.Schema;
import com.mojang.serialization.Dynamic;

public class EntitySalmonSizeFix extends NamedEntityFix {
  public EntitySalmonSizeFix(Schema outputSchema) {
    super(outputSchema, false, "EntitySalmonSizeFix", References.ENTITY, "minecraft:salmon");
  }
  
  protected Typed<?> fix(Typed<?> entity) {
    return entity.update(DSL.remainderFinder(), tag -> {
          String type = tag.get("type").asString("medium");
          if (type.equals("large"))
            return tag; 
          return tag.set("type", tag.createString("medium"));
        });
  }
}
