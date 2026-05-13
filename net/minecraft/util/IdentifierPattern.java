package net.minecraft.util;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import net.minecraft.resources.Identifier;

public class IdentifierPattern {
  public static final Codec<IdentifierPattern> CODEC = RecordCodecBuilder.create(i -> i.group((App)
        ExtraCodecs.PATTERN.optionalFieldOf("namespace").forGetter(o -> o.namespacePattern), (App)
        ExtraCodecs.PATTERN.optionalFieldOf("path").forGetter(o -> o.pathPattern))
      .apply((Applicative)i, IdentifierPattern::new));
  
  private final Optional<Pattern> namespacePattern;
  
  private final Predicate<String> namespacePredicate;
  
  private final Optional<Pattern> pathPattern;
  
  private final Predicate<String> pathPredicate;
  
  private final Predicate<Identifier> locationPredicate;
  
  private IdentifierPattern(Optional<Pattern> namespacePattern, Optional<Pattern> pathPattern) {
    this.namespacePattern = namespacePattern;
    this.namespacePredicate = namespacePattern.<Predicate<String>>map(Pattern::asPredicate).orElse(r -> true);
    this.pathPattern = pathPattern;
    this.pathPredicate = pathPattern.<Predicate<String>>map(Pattern::asPredicate).orElse(r -> true);
    this.locationPredicate = (location -> (this.namespacePredicate.test(location.getNamespace()) && this.pathPredicate.test(location.getPath())));
  }
  
  public Predicate<String> namespacePredicate() {
    return this.namespacePredicate;
  }
  
  public Predicate<String> pathPredicate() {
    return this.pathPredicate;
  }
  
  public Predicate<Identifier> locationPredicate() {
    return this.locationPredicate;
  }
}
