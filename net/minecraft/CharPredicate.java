package net.minecraft;

import java.util.Objects;

@FunctionalInterface
public interface CharPredicate {
  default CharPredicate and(CharPredicate other) {
    Objects.requireNonNull(other);
    return value -> (test(value) && other.test(value));
  }
  
  default CharPredicate negate() {
    return value -> !test(value);
  }
  
  default CharPredicate or(CharPredicate other) {
    Objects.requireNonNull(other);
    return value -> (test(value) || other.test(value));
  }
  
  boolean test(char paramChar);
}
