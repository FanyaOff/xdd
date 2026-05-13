package net.minecraft.util.datafix.fixes;

import com.mojang.datafixers.DSL;
import com.mojang.datafixers.DataFix;
import com.mojang.datafixers.DataFixUtils;
import com.mojang.datafixers.TypeRewriteRule;
import com.mojang.datafixers.Typed;
import com.mojang.datafixers.schemas.Schema;
import com.mojang.serialization.Dynamic;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class FeatureFlagRemoveFix extends DataFix {
  private final String name;
  
  private final Set<String> flagsToRemove;
  
  public FeatureFlagRemoveFix(Schema outputSchema, String name, Set<String> flagsToRemove) {
    super(outputSchema, false);
    this.name = name;
    this.flagsToRemove = flagsToRemove;
  }
  
  protected TypeRewriteRule makeRule() {
    return fixTypeEverywhereTyped(this.name, getInputSchema().getType(References.LIGHTWEIGHT_LEVEL), input -> 
        input.update(DSL.remainderFinder(), this::fixTag));
  }
  
  private <T> Dynamic<T> fixTag(Dynamic<T> tag) {
    List<Dynamic<T>> inactiveFeatures = (List<Dynamic<T>>)tag.get("removed_features").asStream().collect(Collectors.toCollection(java.util.ArrayList::new));
    Dynamic<T> result = tag.update("enabled_features", features -> {
          Objects.requireNonNull(tag);
          return DataFixUtils.orElse(features.asStreamOpt().result().map(s -> s.filter(feature -> {
                    Optional<String> asString = feature.asString().result();
                    if (asString.isEmpty())
                      return true; 
                    boolean shouldRemove = this.flagsToRemove.contains(asString.get());
                    if (shouldRemove)
                      inactiveFeatures.add(tag.createString(asString.get())); 
                    return !shouldRemove;
                  })).map(tag::createList), features);
        });
    if (!inactiveFeatures.isEmpty())
      result = result.set("removed_features", tag.createList(inactiveFeatures.stream())); 
    return result;
  }
}
