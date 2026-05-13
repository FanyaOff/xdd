package net.minecraft.commands.arguments.item;

import com.google.common.collect.ImmutableList;
import com.mojang.brigadier.ImmutableStringReader;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.Dynamic;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Unit;
import net.minecraft.util.Util;
import net.minecraft.util.parsing.packrat.Atom;
import net.minecraft.util.parsing.packrat.Dictionary;
import net.minecraft.util.parsing.packrat.NamedRule;
import net.minecraft.util.parsing.packrat.ParseState;
import net.minecraft.util.parsing.packrat.Scope;
import net.minecraft.util.parsing.packrat.Term;
import net.minecraft.util.parsing.packrat.commands.Grammar;
import net.minecraft.util.parsing.packrat.commands.IdentifierParseRule;
import net.minecraft.util.parsing.packrat.commands.ResourceLookupRule;
import net.minecraft.util.parsing.packrat.commands.StringReaderTerms;
import net.minecraft.util.parsing.packrat.commands.TagParseRule;

public class ComponentPredicateParser {
  public static <T, C, P> Grammar<List<T>> createGrammar(Context<T, C, P> context) {
    Atom<List<T>> top = Atom.of("top");
    Atom<Optional<T>> type = Atom.of("type");
    Atom<Unit> anyType = Atom.of("any_type");
    Atom<T> elementType = Atom.of("element_type");
    Atom<T> tagType = Atom.of("tag_type");
    Atom<List<T>> conditions = Atom.of("conditions");
    Atom<List<T>> alternatives = Atom.of("alternatives");
    Atom<T> term = Atom.of("term");
    Atom<T> negation = Atom.of("negation");
    Atom<T> test = Atom.of("test");
    Atom<C> componentType = Atom.of("component_type");
    Atom<P> predicateType = Atom.of("predicate_type");
    Atom<Identifier> id = Atom.of("id");
    Atom<Dynamic<?>> tag = Atom.of("tag");
    Dictionary<StringReader> rules = new Dictionary<>();
    NamedRule<StringReader, Identifier> idRule = rules.put(id, IdentifierParseRule.INSTANCE);
    NamedRule<StringReader, List<T>> topRule = rules.put(top, 
        Term.alternative(new Term[] { Term.sequence(new Term[] { rules.named(type), StringReaderTerms.character('['), Term.cut(), Term.optional(rules.named(conditions)), StringReaderTerms.character(']') }), rules.named(type) }), scope -> {
          ImmutableList.Builder<T> builder = ImmutableList.builder();
          Objects.requireNonNull(builder);
          scope.<Optional>getOrThrow(type).ifPresent(builder::add);
          List<T> parsedConditions = scope.<List<T>>get(conditions);
          if (parsedConditions != null)
            builder.addAll(parsedConditions); 
          return builder.build();
        });
    rules.put(type, Term.alternative(new Term[] { rules.named(elementType), 
            Term.sequence(new Term[] { StringReaderTerms.character('#'), Term.cut(), rules.named(tagType) }), rules.named(anyType) }), scope -> Optional.ofNullable(scope.getAny(elementType, tagType)));
    rules.put(anyType, StringReaderTerms.character('*'), s -> Unit.INSTANCE);
    rules.put(elementType, new ElementLookupRule<>(idRule, context));
    rules.put(tagType, new TagLookupRule<>(idRule, context));
    rules.put(conditions, 
        Term.sequence(new Term[] { rules.named(alternatives), 
            Term.optional(Term.sequence(new Term[] { StringReaderTerms.character(','), rules.named(conditions) })) }), scope -> {
          T parsedCondition = context.anyOf(scope.<List>getOrThrow(alternatives));
          return Optional.<List>ofNullable(scope.<List>get(conditions))
            .map(rest -> Util.copyAndAdd(parsedCondition, rest))
            .orElse(List.of(parsedCondition));
        });
    rules.put(alternatives, 
        Term.sequence(new Term[] { rules.named(term), 
            Term.optional(Term.sequence(new Term[] { StringReaderTerms.character('|'), rules.named(alternatives) })) }), scope -> {
          T alternative = scope.getOrThrow(term);
          return Optional.<List>ofNullable(scope.<List>get(alternatives))
            .map(rest -> Util.copyAndAdd(alternative, rest))
            .orElse(List.of(alternative));
        });
    rules.put(term, 
        Term.alternative(new Term[] { rules.named(test), 
            Term.sequence(new Term[] { StringReaderTerms.character('!'), rules.named(negation) }) }), scope -> scope.getAnyOrThrow(test, negation));
    rules.put(negation, 
        rules.named(test), scope -> 
        context.negate(scope.getOrThrow(test)));
    rules.putComplex(test, 
        Term.alternative(new Term[] { Term.sequence(new Term[] { rules.named(componentType), StringReaderTerms.character('='), Term.cut(), rules.named(tag) }), Term.sequence(new Term[] { rules.named(predicateType), StringReaderTerms.character('~'), Term.cut(), rules.named(tag) }), rules.named(componentType) }), state -> {
          Scope scope = state.scope();
          P predicate = scope.get(predicateType);
          try {
            if (predicate != null) {
              Dynamic<?> dynamic = scope.<Dynamic>getOrThrow(tag);
              return context.createPredicateTest(state.input(), predicate, dynamic);
            } 
            C component = scope.getOrThrow(componentType);
            Dynamic<?> value = scope.<Dynamic>get(tag);
            return (value != null) ? 
              context.createComponentTest(state.input(), component, value) : 
              context.createComponentTest(state.input(), component);
          } catch (CommandSyntaxException e) {
            state.errorCollector().store(state.mark(), e);
            return null;
          } 
        });
    rules.put(componentType, new ComponentLookupRule<>(idRule, context));
    rules.put(predicateType, new PredicateLookupRule<>(idRule, context));
    rules.put(tag, new TagParseRule(NbtOps.INSTANCE));
    return new Grammar<>(rules, topRule);
  }
  
  private static class ElementLookupRule<T, C, P> extends ResourceLookupRule<Context<T, C, P>, T> {
    private ElementLookupRule(NamedRule<StringReader, Identifier> idParser, ComponentPredicateParser.Context<T, C, P> context) {
      super(idParser, context);
    }
    
    protected T validateElement(ImmutableStringReader reader, Identifier id) throws Exception {
      return this.context.forElementType(reader, id);
    }
    
    public Stream<Identifier> possibleResources() {
      return this.context.listElementTypes();
    }
  }
  
  public static interface Context<T, C, P> {
    T forElementType(ImmutableStringReader param1ImmutableStringReader, Identifier param1Identifier) throws CommandSyntaxException;
    
    Stream<Identifier> listElementTypes();
    
    T forTagType(ImmutableStringReader param1ImmutableStringReader, Identifier param1Identifier) throws CommandSyntaxException;
    
    Stream<Identifier> listTagTypes();
    
    C lookupComponentType(ImmutableStringReader param1ImmutableStringReader, Identifier param1Identifier) throws CommandSyntaxException;
    
    Stream<Identifier> listComponentTypes();
    
    T createComponentTest(ImmutableStringReader param1ImmutableStringReader, C param1C, Dynamic<?> param1Dynamic) throws CommandSyntaxException;
    
    T createComponentTest(ImmutableStringReader param1ImmutableStringReader, C param1C);
    
    P lookupPredicateType(ImmutableStringReader param1ImmutableStringReader, Identifier param1Identifier) throws CommandSyntaxException;
    
    Stream<Identifier> listPredicateTypes();
    
    T createPredicateTest(ImmutableStringReader param1ImmutableStringReader, P param1P, Dynamic<?> param1Dynamic) throws CommandSyntaxException;
    
    T negate(T param1T);
    
    T anyOf(List<T> param1List);
  }
  
  private static class TagLookupRule<T, C, P> extends ResourceLookupRule<Context<T, C, P>, T> {
    private TagLookupRule(NamedRule<StringReader, Identifier> idParser, ComponentPredicateParser.Context<T, C, P> context) {
      super(idParser, context);
    }
    
    protected T validateElement(ImmutableStringReader reader, Identifier id) throws Exception {
      return this.context.forTagType(reader, id);
    }
    
    public Stream<Identifier> possibleResources() {
      return this.context.listTagTypes();
    }
  }
  
  private static class ComponentLookupRule<T, C, P> extends ResourceLookupRule<Context<T, C, P>, C> {
    private ComponentLookupRule(NamedRule<StringReader, Identifier> idParser, ComponentPredicateParser.Context<T, C, P> context) {
      super(idParser, context);
    }
    
    protected C validateElement(ImmutableStringReader reader, Identifier id) throws Exception {
      return this.context.lookupComponentType(reader, id);
    }
    
    public Stream<Identifier> possibleResources() {
      return this.context.listComponentTypes();
    }
  }
  
  private static class PredicateLookupRule<T, C, P> extends ResourceLookupRule<Context<T, C, P>, P> {
    private PredicateLookupRule(NamedRule<StringReader, Identifier> idParser, ComponentPredicateParser.Context<T, C, P> context) {
      super(idParser, context);
    }
    
    protected P validateElement(ImmutableStringReader reader, Identifier id) throws Exception {
      return this.context.lookupPredicateType(reader, id);
    }
    
    public Stream<Identifier> possibleResources() {
      return this.context.listPredicateTypes();
    }
  }
}
