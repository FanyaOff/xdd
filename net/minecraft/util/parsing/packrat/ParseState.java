package net.minecraft.util.parsing.packrat;

import java.util.Optional;

public interface ParseState<S> {
  Scope scope();
  
  ErrorCollector<S> errorCollector();
  
  default <T> Optional<T> parseTopRule(NamedRule<S, T> rule) {
    T result = parse(rule);
    if (result != null)
      errorCollector().finish(mark()); 
    if (!scope().hasOnlySingleFrame())
      throw new IllegalStateException("Malformed scope: " + String.valueOf(scope())); 
    return Optional.ofNullable(result);
  }
  
  <T> T parse(NamedRule<S, T> paramNamedRule);
  
  S input();
  
  int mark();
  
  void restore(int paramInt);
  
  Control acquireControl();
  
  void releaseControl();
  
  ParseState<S> silent();
}
