package net.minecraft.util.datafix.fixes;

import com.mojang.datafixers.DSL;
import com.mojang.datafixers.Typed;
import com.mojang.datafixers.schemas.Schema;
import com.mojang.serialization.Dynamic;
import java.util.List;
import java.util.Objects;

public class EntityShulkerRotationFix extends NamedEntityFix {
  public EntityShulkerRotationFix(Schema outputSchema) {
    super(outputSchema, false, "EntityShulkerRotationFix", References.ENTITY, "minecraft:shulker");
  }
  
  public Dynamic<?> fixTag(Dynamic<?> input) {
    List<Double> rotation = input.get("Rotation").asList(d -> d.asDouble(180.0D));
    if (!rotation.isEmpty()) {
      rotation.set(0, Double.valueOf(rotation.get(0) - 180.0D));
      Objects.requireNonNull(input);
      return input.set("Rotation", input.createList(rotation.stream().map(input::createDouble)));
    } 
    return input;
  }
  
  protected Typed<?> fix(Typed<?> entity) {
    return entity.update(DSL.remainderFinder(), this::fixTag);
  }
}
