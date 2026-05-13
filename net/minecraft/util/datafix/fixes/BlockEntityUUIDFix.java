package net.minecraft.util.datafix.fixes;

import com.mojang.datafixers.TypeRewriteRule;
import com.mojang.datafixers.Typed;
import com.mojang.datafixers.schemas.Schema;
import com.mojang.serialization.Dynamic;

public class BlockEntityUUIDFix extends AbstractUUIDFix {
  public BlockEntityUUIDFix(Schema outputSchema) {
    super(outputSchema, References.BLOCK_ENTITY);
  }
  
  protected TypeRewriteRule makeRule() {
    return fixTypeEverywhereTyped("BlockEntityUUIDFix", getInputSchema().getType(this.typeReference), input -> {
          input = updateNamedChoice(input, "minecraft:conduit", this::updateConduit);
          input = updateNamedChoice(input, "minecraft:skull", this::updateSkull);
          return input;
        });
  }
  
  private Dynamic<?> updateSkull(Dynamic<?> tag) {
    return tag.get("Owner").get().map(ownerTag -> 
        replaceUUIDString(ownerTag, "Id", "Id").orElse(ownerTag))
      .map(ownerTag -> 
        tag.remove("Owner").set("SkullOwner", ownerTag))
      .result().orElse(tag);
  }
  
  private Dynamic<?> updateConduit(Dynamic<?> tag) {
    return replaceUUIDMLTag(tag, "target_uuid", "Target").orElse(tag);
  }
}
