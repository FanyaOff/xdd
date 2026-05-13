package net.minecraft.util.datafix.fixes;

import com.mojang.datafixers.DSL;
import com.mojang.datafixers.Typed;
import com.mojang.datafixers.schemas.Schema;
import com.mojang.serialization.Dynamic;

public class EntityShulkerColorFix extends NamedEntityFix {
  public EntityShulkerColorFix(Schema outputSchema, boolean changesType) {
    super(outputSchema, changesType, "EntityShulkerColorFix", References.ENTITY, "minecraft:shulker");
  }
  
  public Dynamic<?> fixTag(Dynamic<?> input) {
    if (input.get("Color").map(Dynamic::asNumber).result().isEmpty())
      return input.set("Color", input.createByte((byte)10)); 
    return input;
  }
  
  protected Typed<?> fix(Typed<?> entity) {
    return entity.update(DSL.remainderFinder(), this::fixTag);
  }
}
