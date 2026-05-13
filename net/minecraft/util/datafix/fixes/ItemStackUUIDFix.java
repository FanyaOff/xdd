package net.minecraft.util.datafix.fixes;

import com.mojang.datafixers.DSL;
import com.mojang.datafixers.OpticFinder;
import com.mojang.datafixers.TypeRewriteRule;
import com.mojang.datafixers.Typed;
import com.mojang.datafixers.schemas.Schema;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Dynamic;
import net.minecraft.util.datafix.schemas.NamespacedSchema;

public class ItemStackUUIDFix extends AbstractUUIDFix {
  public ItemStackUUIDFix(Schema outputSchema) {
    super(outputSchema, References.ITEM_STACK);
  }
  
  public TypeRewriteRule makeRule() {
    OpticFinder<Pair<String, String>> idF = DSL.fieldFinder("id", DSL.named(References.ITEM_NAME.typeName(), NamespacedSchema.namespacedString()));
    return fixTypeEverywhereTyped("ItemStackUUIDFix", getInputSchema().getType(this.typeReference), input -> {
          OpticFinder<?> itemTagFinder = input.getType().findField("tag");
          return input.updateTyped(itemTagFinder, typedTag -> 
              typedTag.update(DSL.remainderFinder(), tag -> {
                  tag = updateAttributeModifiers(tag);
                  if (input.getOptional(idF).map(idPair -> "minecraft:player_head".equals(idPair.getSecond())).orElse(Boolean.valueOf(false)))
                    tag = updateSkullOwner(tag); 
                  return tag;
                }));
        });
  }
  
  private Dynamic<?> updateAttributeModifiers(Dynamic<?> tag) {
    return tag.update("AttributeModifiers", modifiers -> 
        tag.createList(modifiers.asStream().map(modifier -> 
            replaceUUIDLeastMost(modifier, "UUID", "UUID").orElse(modifier))));
  }
  
  private Dynamic<?> updateSkullOwner(Dynamic<?> tag) {
    return tag.update("SkullOwner", skullOwner -> 
        replaceUUIDString(skullOwner, "Id", "Id").orElse(skullOwner));
  }
}
