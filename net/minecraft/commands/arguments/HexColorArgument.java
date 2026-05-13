package net.minecraft.commands.arguments;

import com.mojang.brigadier.Message;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.Arrays;
import java.util.Collection;
import java.util.concurrent.CompletableFuture;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;

public class HexColorArgument implements ArgumentType<Integer> {
  private static final Collection<String> EXAMPLES = Arrays.asList("F00", "FF0000");
  
  public static final DynamicCommandExceptionType ERROR_INVALID_HEX = new DynamicCommandExceptionType(value -> Component.translatableEscape("argument.hexcolor.invalid", new Object[] { value }));
  
  public static HexColorArgument hexColor() {
    return new HexColorArgument();
  }
  
  public static Integer getHexColor(CommandContext<CommandSourceStack> context, String name) {
    return (Integer)context.getArgument(name, Integer.class);
  }
  
  public Integer parse(StringReader reader) throws CommandSyntaxException {
    assert false : "Decompilation failed at line #36 -> offsets [0]";
    assert false : "Decompilation failed at line #38 -> offsets [5, 121]";
    assert false : "Decompilation failed at line #39 -> offsets [36, 69]";
    assert false : "Decompilation failed at line #40 -> offsets [41]";
    assert false : "Decompilation failed at line #41 -> offsets [52]";
    assert false : "Decompilation failed at line #42 -> offsets [63]";
    assert false : "Decompilation failed at line #44 -> offsets [78, 103]";
    assert false : "Decompilation failed at line #45 -> offsets [83]";
    assert false : "Decompilation failed at line #46 -> offsets [91]";
    assert false : "Decompilation failed at line #47 -> offsets [100]";
    assert false : "Decompilation failed at line #49 -> offsets [112]";
  }
  
  private static int duplicateDigit(int digit) {
    return digit * 17;
  }
  
  public <S> CompletableFuture<Suggestions> listSuggestions(CommandContext<S> contextBuilder, SuggestionsBuilder builder) {
    return SharedSuggestionProvider.suggest(EXAMPLES, builder);
  }
  
  public Collection<String> getExamples() {
    return EXAMPLES;
  }
}
