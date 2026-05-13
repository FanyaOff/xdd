package net.minecraft.commands;

import com.google.common.base.CharMatcher;
import com.google.common.base.Strings;
import com.google.common.collect.Lists;
import com.mojang.brigadier.Message;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.permissions.PermissionSetSupplier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.level.Level;

public interface SharedSuggestionProvider extends PermissionSetSupplier {
  public static final CharMatcher MATCH_SPLITTER = CharMatcher.anyOf("._/");
  
  public static class TextCoordinates {
    public static final TextCoordinates DEFAULT_LOCAL = new TextCoordinates("^", "^", "^");
    
    public static final TextCoordinates DEFAULT_GLOBAL = new TextCoordinates("~", "~", "~");
    
    public final String x;
    
    public final String y;
    
    public final String z;
    
    public TextCoordinates(String x, String y, String z) {
      this.x = x;
      this.y = y;
      this.z = z;
    }
  }
  
  default Collection<String> getCustomTabSuggestions() {
    return getOnlinePlayerNames();
  }
  
  default Collection<String> getSelectedEntities() {
    return Collections.emptyList();
  }
  
  default Collection<TextCoordinates> getRelevantCoordinates() {
    return Collections.singleton(TextCoordinates.DEFAULT_GLOBAL);
  }
  
  default Collection<TextCoordinates> getAbsoluteCoordinates() {
    return Collections.singleton(TextCoordinates.DEFAULT_GLOBAL);
  }
  
  public enum ElementSuggestionType {
    TAGS, ELEMENTS, ALL;
    
    public boolean shouldSuggestTags() {
      return (this == TAGS || this == ALL);
    }
    
    public boolean shouldSuggestElements() {
      return (this == ELEMENTS || this == ALL);
    }
  }
  
  default void suggestRegistryElements(HolderLookup<?> registry, ElementSuggestionType elements, SuggestionsBuilder builder) {
    if (elements.shouldSuggestTags())
      suggestResource(registry.listTagIds().map(TagKey::location), builder, "#"); 
    if (elements.shouldSuggestElements())
      suggestResource(registry.listElementIds().map(ResourceKey::identifier), builder); 
  }
  
  static <S> CompletableFuture<Suggestions> listSuggestions(CommandContext<S> context, SuggestionsBuilder builder, ResourceKey<? extends Registry<?>> registryKey, ElementSuggestionType type) {
    Object object = context.getSource();
    if (object instanceof SharedSuggestionProvider) {
      SharedSuggestionProvider suggestionProvider = (SharedSuggestionProvider)object;
      return suggestionProvider.suggestRegistryElements(registryKey, type, builder, context);
    } 
    return builder.buildFuture();
  }
  
  static <T> void filterResources(Iterable<T> values, String contents, Function<T, Identifier> converter, Consumer<T> consumer) {
    boolean hasNamespace = (contents.indexOf(':') > -1);
    for (T value : (Iterable<T>)values) {
      Identifier id = converter.apply(value);
      if (hasNamespace) {
        String name = id.toString();
        if (matchesSubStr(contents, name))
          consumer.accept(value); 
        continue;
      } 
      if (matchesSubStr(contents, id.getNamespace()) || matchesSubStr(contents, id.getPath()))
        consumer.accept(value); 
    } 
  }
  
  static <T> void filterResources(Iterable<T> values, String contents, String prefix, Function<T, Identifier> converter, Consumer<T> consumer) {
    if (contents.isEmpty()) {
      values.forEach(consumer);
    } else {
      String commonPrefix = Strings.commonPrefix(contents, prefix);
      if (!commonPrefix.isEmpty()) {
        String strippedContents = contents.substring(commonPrefix.length());
        filterResources(values, strippedContents, converter, consumer);
      } 
    } 
  }
  
  static CompletableFuture<Suggestions> suggestResource(Iterable<Identifier> values, SuggestionsBuilder builder, String prefix) {
    String contents = builder.getRemaining().toLowerCase(Locale.ROOT);
    filterResources(values, contents, prefix, t -> t, v -> builder.suggest(prefix + prefix));
    return builder.buildFuture();
  }
  
  static CompletableFuture<Suggestions> suggestResource(Stream<Identifier> values, SuggestionsBuilder builder, String prefix) {
    Objects.requireNonNull(values);
    return suggestResource(values::iterator, builder, prefix);
  }
  
  static CompletableFuture<Suggestions> suggestResource(Iterable<Identifier> values, SuggestionsBuilder builder) {
    String contents = builder.getRemaining().toLowerCase(Locale.ROOT);
    filterResources(values, contents, t -> t, v -> builder.suggest(v.toString()));
    return builder.buildFuture();
  }
  
  static <T> CompletableFuture<Suggestions> suggestResource(Iterable<T> values, SuggestionsBuilder builder, Function<T, Identifier> id, Function<T, Message> tooltip) {
    String contents = builder.getRemaining().toLowerCase(Locale.ROOT);
    filterResources(values, contents, id, v -> builder.suggest(((Identifier)id.apply(v)).toString(), (Message)tooltip.apply(v)));
    return builder.buildFuture();
  }
  
  static CompletableFuture<Suggestions> suggestResource(Stream<Identifier> values, SuggestionsBuilder builder) {
    Objects.requireNonNull(values);
    return suggestResource(values::iterator, builder);
  }
  
  static <T> CompletableFuture<Suggestions> suggestResource(Stream<T> values, SuggestionsBuilder builder, Function<T, Identifier> id, Function<T, Message> tooltip) {
    Objects.requireNonNull(values);
    return suggestResource(values::iterator, builder, id, tooltip);
  }
  
  static CompletableFuture<Suggestions> suggestCoordinates(String currentInput, Collection<TextCoordinates> allSuggestions, SuggestionsBuilder builder, Predicate<String> validator) {
    List<String> result = Lists.newArrayList();
    if (Strings.isNullOrEmpty(currentInput)) {
      for (TextCoordinates coordinate : allSuggestions) {
        String fullValue = coordinate.x + " " + coordinate.x + " " + coordinate.y;
        if (validator.test(fullValue)) {
          result.add(coordinate.x);
          result.add(coordinate.x + " " + coordinate.x);
          result.add(fullValue);
        } 
      } 
    } else {
      String[] fields = currentInput.split(" ");
      if (fields.length == 1) {
        for (TextCoordinates coordinate : allSuggestions) {
          String fullValue = fields[0] + " " + fields[0] + " " + coordinate.y;
          if (validator.test(fullValue)) {
            result.add(fields[0] + " " + fields[0]);
            result.add(fullValue);
          } 
        } 
      } else if (fields.length == 2) {
        for (TextCoordinates coordinate : allSuggestions) {
          String fullValue = fields[0] + " " + fields[0] + " " + fields[1];
          if (validator.test(fullValue))
            result.add(fullValue); 
        } 
      } 
    } 
    return suggest(result, builder);
  }
  
  static CompletableFuture<Suggestions> suggest2DCoordinates(String currentInput, Collection<TextCoordinates> allSuggestions, SuggestionsBuilder builder, Predicate<String> validator) {
    List<String> result = Lists.newArrayList();
    if (Strings.isNullOrEmpty(currentInput)) {
      for (TextCoordinates coordinate : allSuggestions) {
        String fullValue = coordinate.x + " " + coordinate.x;
        if (validator.test(fullValue)) {
          result.add(coordinate.x);
          result.add(fullValue);
        } 
      } 
    } else {
      String[] fields = currentInput.split(" ");
      if (fields.length == 1)
        for (TextCoordinates coordinate : allSuggestions) {
          String fullValue = fields[0] + " " + fields[0];
          if (validator.test(fullValue))
            result.add(fullValue); 
        }  
    } 
    return suggest(result, builder);
  }
  
  static CompletableFuture<Suggestions> suggest(Iterable<String> values, SuggestionsBuilder builder) {
    String lowerPrefix = builder.getRemaining().toLowerCase(Locale.ROOT);
    for (String name : values) {
      if (matchesSubStr(lowerPrefix, name.toLowerCase(Locale.ROOT)))
        builder.suggest(name); 
    } 
    return builder.buildFuture();
  }
  
  static CompletableFuture<Suggestions> suggest(Stream<String> values, SuggestionsBuilder builder) {
    String lowerPrefix = builder.getRemaining().toLowerCase(Locale.ROOT);
    Objects.requireNonNull(builder);
    values.filter(v -> matchesSubStr(lowerPrefix, v.toLowerCase(Locale.ROOT))).forEach(builder::suggest);
    return builder.buildFuture();
  }
  
  static CompletableFuture<Suggestions> suggest(String[] values, SuggestionsBuilder builder) {
    String lowerPrefix = builder.getRemaining().toLowerCase(Locale.ROOT);
    for (String name : values) {
      if (matchesSubStr(lowerPrefix, name.toLowerCase(Locale.ROOT)))
        builder.suggest(name); 
    } 
    return builder.buildFuture();
  }
  
  static <T> CompletableFuture<Suggestions> suggest(Iterable<T> values, SuggestionsBuilder builder, Function<T, String> toString, Function<T, Message> tooltip) {
    String lowerPrefix = builder.getRemaining().toLowerCase(Locale.ROOT);
    for (T value : (Iterable<T>)values) {
      String name = toString.apply(value);
      if (matchesSubStr(lowerPrefix, name.toLowerCase(Locale.ROOT)))
        builder.suggest(name, tooltip.apply(value)); 
    } 
    return builder.buildFuture();
  }
  
  static boolean matchesSubStr(String pattern, String input) {
    int index = 0;
    while (!input.startsWith(pattern, index)) {
      int indexOfSplitter = MATCH_SPLITTER.indexIn(input, index);
      if (indexOfSplitter < 0)
        return false; 
      index = indexOfSplitter + 1;
    } 
    return true;
  }
  
  Collection<String> getOnlinePlayerNames();
  
  Collection<String> getAllTeams();
  
  Stream<Identifier> getAvailableSounds();
  
  CompletableFuture<Suggestions> customSuggestion(CommandContext<?> paramCommandContext);
  
  Set<ResourceKey<Level>> levels();
  
  RegistryAccess registryAccess();
  
  FeatureFlagSet enabledFeatures();
  
  CompletableFuture<Suggestions> suggestRegistryElements(ResourceKey<? extends Registry<?>> paramResourceKey, ElementSuggestionType paramElementSuggestionType, SuggestionsBuilder paramSuggestionsBuilder, CommandContext<?> paramCommandContext);
}
