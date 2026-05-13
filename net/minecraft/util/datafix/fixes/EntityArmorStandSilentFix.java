package net.minecraft.util.datafix.fixes;

import com.mojang.datafixers.DSL;
import com.mojang.datafixers.Typed;
import com.mojang.datafixers.schemas.Schema;
import com.mojang.serialization.Dynamic;

public class EntityArmorStandSilentFix extends NamedEntityFix {
  public EntityArmorStandSilentFix(Schema outputSchema, boolean changesType) {
    super(outputSchema, changesType, "EntityArmorStandSilentFix", References.ENTITY, "ArmorStand");
  }
  
  public Dynamic<?> fixTag(Dynamic<?> input) {
    if (input.get("Silent").asBoolean(false) && !input.get("Marker").asBoolean(false))
      return input.remove("Silent"); 
    return input;
  }
  
  protected Typed<?> fix(Typed<?> entity) {
    return entity.update(DSL.remainderFinder(), this::fixTag);
  }
}
