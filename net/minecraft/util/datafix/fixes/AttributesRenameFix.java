package net.minecraft.util.datafix.fixes;

import com.mojang.datafixers.DSL;
import com.mojang.datafixers.DataFix;
import com.mojang.datafixers.DataFixUtils;
import com.mojang.datafixers.TypeRewriteRule;
import com.mojang.datafixers.Typed;
import com.mojang.datafixers.schemas.Schema;
import com.mojang.serialization.Dynamic;
import java.util.Objects;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;
import net.minecraft.util.datafix.ExtraDataFixUtils;

public class AttributesRenameFix extends DataFix {
  private final String name;
  
  private final UnaryOperator<String> renames;
  
  private final boolean oldDataComponentFormat;
  
  public AttributesRenameFix(Schema outputSchema, String name, UnaryOperator<String> renames) {
    this(outputSchema, name, renames, false);
  }
  
  public AttributesRenameFix(Schema outputSchema, String name, UnaryOperator<String> renames, boolean oldDataComponentFormat) {
    super(outputSchema, false);
    this.name = name;
    this.renames = renames;
    this.oldDataComponentFormat = oldDataComponentFormat;
  }
  
  protected TypeRewriteRule makeRule() {
    return TypeRewriteRule.seq(
        fixTypeEverywhereTyped(this.name + " (Components)", getInputSchema().getType(References.DATA_COMPONENTS), this.oldDataComponentFormat ? this::fixDataComponentsOld : this::fixDataComponents), new TypeRewriteRule[] { fixTypeEverywhereTyped(this.name + " (Entity)", getInputSchema().getType(References.ENTITY), this::fixEntity), 
          fixTypeEverywhereTyped(this.name + " (Player)", getInputSchema().getType(References.PLAYER), this::fixEntity) });
  }
  
  private Typed<?> fixDataComponents(Typed<?> components) {
    return components.update(DSL.remainderFinder(), componentData -> 
        componentData.update("minecraft:attribute_modifiers", attributeModifiers -> {
            Objects.requireNonNull(attributeModifiers);
            return DataFixUtils.orElse(attributeModifiers.asStreamOpt().result().map(modifierStream -> modifierStream.map(this::fixTypeField)).map(attributeModifiers::createList), attributeModifiers);
          }));
  }
  
  private Typed<?> fixDataComponentsOld(Typed<?> components) {
    return components.update(DSL.remainderFinder(), componentData -> 
        componentData.update("minecraft:attribute_modifiers", attributeModifiers -> 
          attributeModifiers.update("modifiers", modifiers -> {
              Objects.requireNonNull(modifiers);
              return DataFixUtils.orElse(modifiers.asStreamOpt().result().map(modifierStream -> modifierStream.map(this::fixTypeField)).map(modifiers::createList), modifiers);
            })));
  }
  
  private Typed<?> fixEntity(Typed<?> entity) {
    return entity.update(DSL.remainderFinder(), tag -> 
        tag.update("attributes", attributeList -> {
            Objects.requireNonNull(attributeList);
            return DataFixUtils.orElse(attributeList.asStreamOpt().result().map(s -> s.map(this::fixIdField)).map(attributeList::createList), attributeList);
          }));
  }
  
  private Dynamic<?> fixIdField(Dynamic<?> dynamic) {
    return ExtraDataFixUtils.fixStringField(dynamic, "id", this.renames);
  }
  
  private Dynamic<?> fixTypeField(Dynamic<?> dynamic) {
    return ExtraDataFixUtils.fixStringField(dynamic, "type", this.renames);
  }
}
