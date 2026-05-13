package net.minecraft.util.datafix.fixes;

import com.mojang.datafixers.DSL;
import com.mojang.datafixers.DataFix;
import com.mojang.datafixers.OpticFinder;
import com.mojang.datafixers.TypeRewriteRule;
import com.mojang.datafixers.Typed;
import com.mojang.datafixers.schemas.Schema;
import com.mojang.datafixers.types.Type;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.Dynamic;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Stream;
import net.minecraft.util.datafix.schemas.NamespacedSchema;

public class RenameEnchantmentsFix extends DataFix {
  private final String name;
  
  private final Map<String, String> renames;
  
  public RenameEnchantmentsFix(Schema outputSchema, String name, Map<String, String> renames) {
    super(outputSchema, false);
    this.name = name;
    this.renames = renames;
  }
  
  protected TypeRewriteRule makeRule() {
    Type<?> item = getInputSchema().getType(References.ITEM_STACK);
    OpticFinder<?> tagFinder = item.findField("tag");
    return fixTypeEverywhereTyped(this.name, item, input -> input.updateTyped(tagFinder, tag -> tag.update(DSL.remainderFinder(), this::fixTag)));
  }
  
  private Dynamic<?> fixTag(Dynamic<?> tag) {
    tag = fixEnchantmentList(tag, "Enchantments");
    tag = fixEnchantmentList(tag, "StoredEnchantments");
    return tag;
  }
  
  private Dynamic<?> fixEnchantmentList(Dynamic<?> itemStack, String field) {
    return itemStack.update(field, tag -> {
          Objects.requireNonNull(tag);
          return tag.asStreamOpt().map(s -> s.map(element -> element.update("id", id -> id.asString().map(stringId -> element.createString(this.renames.getOrDefault(NamespacedSchema.ensureNamespaced(stringId), stringId))).mapOrElse(Function.identity(), fail -> id)))).map(tag::createList).mapOrElse(Function.identity(), fail -> tag);
        });
  }
}
