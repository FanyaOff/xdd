package net.minecraft.commands.arguments.item;

import com.mojang.brigadier.ImmutableStringReader;
import com.mojang.brigadier.Message;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.Dynamic2CommandExceptionType;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.mojang.serialization.DataResult;
import it.unimi.dsi.fastutil.objects.ReferenceArraySet;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import org.apache.commons.lang3.mutable.MutableObject;

public class ItemParser {
  private static final DynamicCommandExceptionType ERROR_UNKNOWN_ITEM = new DynamicCommandExceptionType(id -> Component.translatableEscape("argument.item.id.invalid", new Object[] { id }));
  
  private static final DynamicCommandExceptionType ERROR_UNKNOWN_COMPONENT = new DynamicCommandExceptionType(id -> Component.translatableEscape("arguments.item.component.unknown", new Object[] { id }));
  
  private static final Dynamic2CommandExceptionType ERROR_MALFORMED_COMPONENT = new Dynamic2CommandExceptionType((type, message) -> Component.translatableEscape("arguments.item.component.malformed", new Object[] { type, message }));
  
  private static final SimpleCommandExceptionType ERROR_EXPECTED_COMPONENT = new SimpleCommandExceptionType(Component.translatable("arguments.item.component.expected"));
  
  private static final DynamicCommandExceptionType ERROR_REPEATED_COMPONENT = new DynamicCommandExceptionType(id -> Component.translatableEscape("arguments.item.component.repeated", new Object[] { id }));
  
  public static final char SYNTAX_START_COMPONENTS = '[';
  
  public static final char SYNTAX_END_COMPONENTS = ']';
  
  public static final char SYNTAX_COMPONENT_SEPARATOR = ',';
  
  public static final char SYNTAX_COMPONENT_ASSIGNMENT = '=';
  
  public static final char SYNTAX_REMOVED_COMPONENT = '!';
  
  private static final Function<SuggestionsBuilder, CompletableFuture<Suggestions>> SUGGEST_NOTHING = SuggestionsBuilder::buildFuture;
  
  private final HolderLookup.RegistryLookup<Item> items;
  
  private final RegistryOps<Tag> registryOps;
  
  private final TagParser<Tag> tagParser;
  
  public ItemParser(HolderLookup.Provider registries) {
    this.items = registries.lookupOrThrow(Registries.ITEM);
    this.registryOps = registries.createSerializationContext(NbtOps.INSTANCE);
    this.tagParser = TagParser.create(this.registryOps);
  }
  
  public ItemInput parse(StringReader reader) throws CommandSyntaxException {
    final MutableObject<Holder<Item>> itemResult = new MutableObject<>();
    final DataComponentPatch.Builder componentsBuilder = DataComponentPatch.builder();
    parse(reader, new Visitor(this) {
          public void visitItem(Holder<Item> item) {
            itemResult.setValue(item);
          }
          
          public <T> void visitComponent(DataComponentType<T> type, T value) {
            componentsBuilder.set(type, value);
          }
          
          public <T> void visitRemovedComponent(DataComponentType<T> type) {
            componentsBuilder.remove(type);
          }
        });
    Holder<Item> item = Objects.<Holder<Item>>requireNonNull(itemResult.get(), "Parser gave no item");
    DataComponentPatch components = componentsBuilder.build();
    return new ItemInput(item, components);
  }
  
  public void parse(StringReader reader, Visitor visitor) throws CommandSyntaxException {
    int cursor = reader.getCursor();
    try {
      new State(reader, visitor).parse();
    } catch (CommandSyntaxException e) {
      reader.setCursor(cursor);
      throw e;
    } 
  }
  
  public CompletableFuture<Suggestions> fillSuggestions(SuggestionsBuilder builder) {
    StringReader reader = new StringReader(builder.getInput());
    reader.setCursor(builder.getStart());
    SuggestionsVisitor handler = new SuggestionsVisitor();
    State state = new State(reader, handler);
    try {
      state.parse();
    } catch (CommandSyntaxException e) {}
    return handler.resolveSuggestions(builder, reader);
  }
  
  private class State {
    private final StringReader reader;
    
    private final ItemParser.Visitor visitor;
    
    private State(StringReader reader, ItemParser.Visitor visitor) {
      this.reader = reader;
      this.visitor = visitor;
    }
    
    public void parse() throws CommandSyntaxException {
      this.visitor.visitSuggestions(this::suggestItem);
      readItem();
      this.visitor.visitSuggestions(this::suggestStartComponents);
      if (this.reader.canRead() && this.reader.peek() == '[') {
        this.visitor.visitSuggestions(ItemParser.SUGGEST_NOTHING);
        readComponents();
      } 
    }
    
    private void readItem() throws CommandSyntaxException {
      int cursor = this.reader.getCursor();
      Identifier id = Identifier.read(this.reader);
      this.visitor.visitItem((Holder<Item>)ItemParser.this.items.get(ResourceKey.create(Registries.ITEM, id)).orElseThrow(() -> {
              this.reader.setCursor(cursor);
              return ItemParser.ERROR_UNKNOWN_ITEM.createWithContext((ImmutableStringReader)this.reader, id);
            }));
    }
    
    private void readComponents() throws CommandSyntaxException {
      this.reader.expect('[');
      this.visitor.visitSuggestions(this::suggestComponentAssignmentOrRemoval);
      ReferenceArraySet referenceArraySet = new ReferenceArraySet();
      while (this.reader.canRead() && this.reader.peek() != ']') {
        this.reader.skipWhitespace();
        if (this.reader.canRead() && this.reader.peek() == '!') {
          this.reader.skip();
          this.visitor.visitSuggestions(this::suggestComponent);
          DataComponentType<?> componentType = readComponentType(this.reader);
          if (!referenceArraySet.add(componentType))
            throw ItemParser.ERROR_REPEATED_COMPONENT.create(componentType); 
          this.visitor.visitRemovedComponent(componentType);
          this.visitor.visitSuggestions(ItemParser.SUGGEST_NOTHING);
          this.reader.skipWhitespace();
        } else {
          DataComponentType<?> componentType = readComponentType(this.reader);
          if (!referenceArraySet.add(componentType))
            throw ItemParser.ERROR_REPEATED_COMPONENT.create(componentType); 
          this.visitor.visitSuggestions(this::suggestAssignment);
          this.reader.skipWhitespace();
          this.reader.expect('=');
          this.visitor.visitSuggestions(ItemParser.SUGGEST_NOTHING);
          this.reader.skipWhitespace();
          readComponent(ItemParser.this.tagParser, ItemParser.this.registryOps, componentType);
          this.reader.skipWhitespace();
        } 
        this.visitor.visitSuggestions(this::suggestNextOrEndComponents);
        if (!this.reader.canRead() || this.reader.peek() != ',')
          break; 
        this.reader.skip();
        this.reader.skipWhitespace();
        this.visitor.visitSuggestions(this::suggestComponentAssignmentOrRemoval);
        if (!this.reader.canRead())
          throw ItemParser.ERROR_EXPECTED_COMPONENT.createWithContext(this.reader); 
      } 
      this.reader.expect(']');
      this.visitor.visitSuggestions(ItemParser.SUGGEST_NOTHING);
    }
    
    public static DataComponentType<?> readComponentType(StringReader reader) throws CommandSyntaxException {
      if (!reader.canRead())
        throw ItemParser.ERROR_EXPECTED_COMPONENT.createWithContext(reader); 
      int cursor = reader.getCursor();
      Identifier id = Identifier.read(reader);
      DataComponentType<?> component = BuiltInRegistries.DATA_COMPONENT_TYPE.getValue(id);
      if (component == null || component.isTransient()) {
        reader.setCursor(cursor);
        throw ItemParser.ERROR_UNKNOWN_COMPONENT.createWithContext(reader, id);
      } 
      return component;
    }
    
    private <T, O> void readComponent(TagParser<O> tagParser, RegistryOps<O> registryOps, DataComponentType<T> componentType) throws CommandSyntaxException {
      int cursor = this.reader.getCursor();
      O tag = tagParser.parseAsArgument(this.reader);
      DataResult<T> result = componentType.codecOrThrow().parse(registryOps, tag);
      this.visitor.visitComponent(componentType, (T)result.getOrThrow(message -> {
              this.reader.setCursor(cursor);
              return ItemParser.ERROR_MALFORMED_COMPONENT.createWithContext((ImmutableStringReader)this.reader, componentType.toString(), message);
            }));
    }
    
    private CompletableFuture<Suggestions> suggestStartComponents(SuggestionsBuilder builder) {
      if (builder.getRemaining().isEmpty())
        builder.suggest(String.valueOf('[')); 
      return builder.buildFuture();
    }
    
    private CompletableFuture<Suggestions> suggestNextOrEndComponents(SuggestionsBuilder builder) {
      if (builder.getRemaining().isEmpty()) {
        builder.suggest(String.valueOf(','));
        builder.suggest(String.valueOf(']'));
      } 
      return builder.buildFuture();
    }
    
    private CompletableFuture<Suggestions> suggestAssignment(SuggestionsBuilder builder) {
      if (builder.getRemaining().isEmpty())
        builder.suggest(String.valueOf('=')); 
      return builder.buildFuture();
    }
    
    private CompletableFuture<Suggestions> suggestItem(SuggestionsBuilder builder) {
      return SharedSuggestionProvider.suggestResource(ItemParser.this.items.listElementIds().map(ResourceKey::identifier), builder);
    }
    
    private CompletableFuture<Suggestions> suggestComponentAssignmentOrRemoval(SuggestionsBuilder builder) {
      builder.suggest(String.valueOf('!'));
      return suggestComponent(builder, String.valueOf('='));
    }
    
    private CompletableFuture<Suggestions> suggestComponent(SuggestionsBuilder builder) {
      return suggestComponent(builder, "");
    }
    
    private CompletableFuture<Suggestions> suggestComponent(SuggestionsBuilder builder, String suffix) {
      String contents = builder.getRemaining().toLowerCase(Locale.ROOT);
      SharedSuggestionProvider.filterResources(BuiltInRegistries.DATA_COMPONENT_TYPE.entrySet(), contents, entry -> ((ResourceKey)entry.getKey()).identifier(), entry -> {
            DataComponentType<?> type = (DataComponentType)entry.getValue();
            if (type.codec() != null) {
              Identifier id = ((ResourceKey)entry.getKey()).identifier();
              builder.suggest(String.valueOf(id) + String.valueOf(id));
            } 
          });
      return builder.buildFuture();
    }
  }
  
  private static class SuggestionsVisitor implements Visitor {
    private Function<SuggestionsBuilder, CompletableFuture<Suggestions>> suggestions;
    
    private SuggestionsVisitor() {
      this.suggestions = ItemParser.SUGGEST_NOTHING;
    }
    
    public void visitSuggestions(Function<SuggestionsBuilder, CompletableFuture<Suggestions>> suggestions) {
      this.suggestions = suggestions;
    }
    
    public CompletableFuture<Suggestions> resolveSuggestions(SuggestionsBuilder builder, StringReader reader) {
      return this.suggestions.apply(builder.createOffset(reader.getCursor()));
    }
  }
  
  public static interface Visitor {
    default void visitItem(Holder<Item> item) {}
    
    default <T> void visitComponent(DataComponentType<T> type, T value) {}
    
    default <T> void visitRemovedComponent(DataComponentType<T> type) {}
    
    default void visitSuggestions(Function<SuggestionsBuilder, CompletableFuture<Suggestions>> suggestions) {}
  }
}
