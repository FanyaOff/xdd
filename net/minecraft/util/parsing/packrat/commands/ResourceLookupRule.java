package net.minecraft.util.parsing.packrat.commands;

import com.mojang.brigadier.ImmutableStringReader;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.resources.Identifier;
import net.minecraft.util.parsing.packrat.DelayedException;
import net.minecraft.util.parsing.packrat.NamedRule;
import net.minecraft.util.parsing.packrat.ParseState;
import net.minecraft.util.parsing.packrat.Rule;
import net.minecraft.util.parsing.packrat.SuggestionSupplier;

public abstract class ResourceLookupRule<C, V> implements Rule<StringReader, V>, ResourceSuggestion {
  private final NamedRule<StringReader, Identifier> idParser;
  
  protected final C context;
  
  private final DelayedException<CommandSyntaxException> error;
  
  protected ResourceLookupRule(NamedRule<StringReader, Identifier> idParser, C context) {
    this.idParser = idParser;
    this.context = context;
    this.error = DelayedException.create(Identifier.ERROR_INVALID);
  }
  
  public V parse(ParseState<StringReader> state) {
    state.input().skipWhitespace();
    int mark = state.mark();
    Identifier id = state.<Identifier>parse(this.idParser);
    if (id != null)
      try {
        return validateElement((ImmutableStringReader)state.input(), id);
      } catch (Exception e) {
        state.errorCollector().store(mark, (SuggestionSupplier<C>)this, e);
        return null;
      }  
    state.errorCollector().store(mark, (SuggestionSupplier<C>)this, this.error);
    return null;
  }
  
  protected abstract V validateElement(ImmutableStringReader paramImmutableStringReader, Identifier paramIdentifier) throws Exception;
}
