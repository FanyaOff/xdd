package net.minecraft.util.datafix.fixes;

import com.mojang.datafixers.schemas.Schema;
import com.mojang.serialization.Dynamic;

public class TridentAnimationFix extends DataComponentRemainderFix {
  public TridentAnimationFix(Schema outputSchema) {
    super(outputSchema, "TridentAnimationFix", "minecraft:consumable");
  }
  
  protected <T> Dynamic<T> fixComponent(Dynamic<T> input) {
    return input.update("animation", animation -> {
          String optional = animation.asString().result().orElse("");
          if ("spear".equals(optional))
            return animation.createString("trident"); 
          return animation;
        });
  }
}
