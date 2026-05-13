package net.minecraft.util.datafix.fixes;

import com.mojang.datafixers.DSL;
import com.mojang.datafixers.DataFix;
import com.mojang.datafixers.DataFixUtils;
import com.mojang.datafixers.TypeRewriteRule;
import com.mojang.datafixers.Typed;
import com.mojang.datafixers.schemas.Schema;
import com.mojang.serialization.Dynamic;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public class DebugProfileLookingAtSplitFix extends DataFix {
  public DebugProfileLookingAtSplitFix(Schema outputSchema) {
    super(outputSchema, false);
  }
  
  public TypeRewriteRule makeRule() {
    return fixTypeEverywhereTyped("DebugProfileLookingAtSplitFix", getInputSchema().getType(References.DEBUG_PROFILE), input -> 
        input.update(DSL.remainderFinder(), tag -> 
          tag.update("custom", DebugProfileLookingAtSplitFix::updateOptions)));
  }
  
  private static <T> Dynamic<T> updateOptions(Dynamic<T> custom) {
    return (Dynamic<T>)DataFixUtils.orElse(custom.getMapValues().map(map -> {
            Map<Dynamic<T>, Dynamic<T>> newOptions = new HashMap<>();
            map.forEach((key, value) -> 
                renamedKey(key).ifPresentOrElse(newKey -> 
                  newOptions.putIfAbsent(newKey, value), () -> 
                  newOptions.put(key, value)));
            return custom.createMap(newOptions);
          }).result(), custom);
  }
  
  private static <T> Optional<Dynamic<T>> renamedKey(Dynamic<T> keyDynamic) {
    Objects.requireNonNull(keyDynamic);
    return keyDynamic.asString().result().flatMap(key -> {
          switch (key) {
            case "minecraft:looking_at_block":
            
            case "minecraft:looking_at_fluid":
            
            default:
              break;
          } 
          return Optional.empty();
        }).map(keyDynamic::createString);
  }
}
