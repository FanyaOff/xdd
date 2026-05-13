package net.minecraft.util.datafix.fixes;

import com.mojang.datafixers.DataFix;
import com.mojang.datafixers.TypeRewriteRule;
import com.mojang.datafixers.schemas.Schema;
import com.mojang.serialization.Dynamic;
import java.util.Optional;
import java.util.stream.Stream;

public class FoodToConsumableFix extends DataFix {
  public FoodToConsumableFix(Schema outputSchema) {
    super(outputSchema, true);
  }
  
  protected TypeRewriteRule makeRule() {
    return writeFixAndRead("Food to consumable fix", getInputSchema().getType(References.DATA_COMPONENTS), getOutputSchema().getType(References.DATA_COMPONENTS), components -> {
          Optional<? extends Dynamic<?>> foodComponent = components.get("minecraft:food").result();
          if (foodComponent.isPresent()) {
            float eatSeconds = foodComponent.get().get("eat_seconds").asFloat(1.6F);
            Stream<? extends Dynamic<?>> effects = foodComponent.get().get("effects").asStream();
            Stream<? extends Dynamic<?>> onConsumeEffects = effects.map(effect -> effect.emptyMap()
                .set("type", effect.createString("minecraft:apply_effects"))
                .set("effects", effect.createList(effect.get("effect").result().stream()))
                .set("probability", effect.createFloat(effect.get("probability").asFloat(1.0F))));
            components = Dynamic.copyField(foodComponent.get(), "using_converts_to", components, "minecraft:use_remainder");
            components = components.set("minecraft:food", foodComponent.get().remove("eat_seconds").remove("effects").remove("using_converts_to"));
            components = components.set("minecraft:consumable", components.emptyMap()
                .set("consume_seconds", components.createFloat(eatSeconds))
                .set("on_consume_effects", components.createList(onConsumeEffects)));
            return components;
          } 
          return components;
        });
  }
}
