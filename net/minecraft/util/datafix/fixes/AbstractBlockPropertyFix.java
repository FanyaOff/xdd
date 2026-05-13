package net.minecraft.util.datafix.fixes;

import com.mojang.datafixers.DSL;
import com.mojang.datafixers.DataFix;
import com.mojang.datafixers.TypeRewriteRule;
import com.mojang.datafixers.Typed;
import com.mojang.datafixers.schemas.Schema;
import com.mojang.serialization.Dynamic;
import java.util.Optional;
import net.minecraft.util.datafix.schemas.NamespacedSchema;

public abstract class AbstractBlockPropertyFix extends DataFix {
  private final String name;
  
  public AbstractBlockPropertyFix(Schema outputSchema, String name) {
    super(outputSchema, false);
    this.name = name;
  }
  
  protected TypeRewriteRule makeRule() {
    return fixTypeEverywhereTyped(this.name, getInputSchema().getType(References.BLOCK_STATE), input -> input.update(DSL.remainderFinder(), this::fixBlockState));
  }
  
  private Dynamic<?> fixBlockState(Dynamic<?> tag) {
    Optional<String> blockId = tag.get("Name").asString().result().map(NamespacedSchema::ensureNamespaced);
    if (blockId.isPresent() && shouldFix(blockId.get()))
      return tag.update("Properties", properties -> fixProperties(blockId.get(), properties)); 
    return tag;
  }
  
  protected abstract boolean shouldFix(String paramString);
  
  protected abstract <T> Dynamic<T> fixProperties(String paramString, Dynamic<T> paramDynamic);
}
