package net.minecraft.util.datafix.fixes;

import com.mojang.datafixers.DSL;
import com.mojang.datafixers.DataFix;
import com.mojang.datafixers.TypeRewriteRule;
import com.mojang.datafixers.Typed;
import com.mojang.datafixers.schemas.Schema;
import com.mojang.datafixers.types.Type;
import com.mojang.serialization.Dynamic;
import java.util.Objects;
import java.util.stream.Stream;

public class IglooMetadataRemovalFix extends DataFix {
  public IglooMetadataRemovalFix(Schema outputSchema, boolean changesType) {
    super(outputSchema, changesType);
  }
  
  protected TypeRewriteRule makeRule() {
    Type<?> type = getInputSchema().getType(References.STRUCTURE_FEATURE);
    return fixTypeEverywhereTyped("IglooMetadataRemovalFix", type, typed -> typed.update(DSL.remainderFinder(), IglooMetadataRemovalFix::fixTag));
  }
  
  private static <T> Dynamic<T> fixTag(Dynamic<T> input) {
    boolean isIglooOnly = input.get("Children").asStreamOpt().map(s -> s.allMatch(IglooMetadataRemovalFix::isIglooPiece)).result().orElse(Boolean.valueOf(false));
    if (isIglooOnly)
      return input.set("id", input.createString("Igloo")).remove("Children"); 
    return input.update("Children", IglooMetadataRemovalFix::removeIglooPieces);
  }
  
  private static <T> Dynamic<T> removeIglooPieces(Dynamic<T> children) {
    Objects.requireNonNull(children);
    return children.asStreamOpt().map(s -> s.filter(v -> !isIglooPiece(v))).map(children::createList).result().orElse(children);
  }
  
  private static boolean isIglooPiece(Dynamic<?> tag) {
    return tag.get("id").asString("").equals("Iglu");
  }
}
