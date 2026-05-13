package net.minecraft.commands.arguments;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.Arrays;
import java.util.Collection;
import java.util.concurrent.CompletableFuture;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.scores.ScoreAccess;

public class OperationArgument implements ArgumentType<OperationArgument.Operation> {
  private static final Collection<String> EXAMPLES = Arrays.asList("=", ">", "<");
  
  private static final SimpleCommandExceptionType ERROR_INVALID_OPERATION = new SimpleCommandExceptionType(Component.translatable("arguments.operation.invalid"));
  
  private static final SimpleCommandExceptionType ERROR_DIVIDE_BY_ZERO = new SimpleCommandExceptionType(Component.translatable("arguments.operation.div0"));
  
  public static OperationArgument operation() {
    return new OperationArgument();
  }
  
  public static Operation getOperation(CommandContext<CommandSourceStack> context, String name) {
    return (Operation)context.getArgument(name, Operation.class);
  }
  
  public Operation parse(StringReader reader) throws CommandSyntaxException {
    if (reader.canRead()) {
      int start = reader.getCursor();
      while (reader.canRead() && reader.peek() != ' ')
        reader.skip(); 
      return getOperation(reader.getString().substring(start, reader.getCursor()));
    } 
    throw ERROR_INVALID_OPERATION.createWithContext(reader);
  }
  
  public <S> CompletableFuture<Suggestions> listSuggestions(CommandContext<S> context, SuggestionsBuilder builder) {
    return SharedSuggestionProvider.suggest(new String[] { "=", "+=", "-=", "*=", "/=", "%=", "<", ">", "><" }, builder);
  }
  
  public Collection<String> getExamples() {
    return EXAMPLES;
  }
  
  private static Operation getOperation(String op) throws CommandSyntaxException {
    if (op.equals("><"))
      return (a, b) -> {
          int swap = a.get();
          a.set(b.get());
          b.set(swap);
        }; 
    return getSimpleOperation(op);
  }
  
  private static SimpleOperation getSimpleOperation(String op) throws CommandSyntaxException {
    assert false : "Decompilation failed at line #69 -> offsets [0, 315]";
    assert false : "Decompilation failed at line #70 -> offsets [244]";
    assert false : "Decompilation failed at line #71 -> offsets [252]";
    assert false : "Decompilation failed at line #72 -> offsets [260]";
    assert false : "Decompilation failed at line #73 -> offsets [268]";
    assert false : "Decompilation failed at line #74 -> offsets [276]";
    assert false : "Decompilation failed at line #80 -> offsets [284]";
    assert false : "Decompilation failed at line #86 -> offsets [292]";
    assert false : "Decompilation failed at line #87 -> offsets [300]";
    assert false : "Decompilation failed at line #88 -> offsets [308]";
  }
  
  @FunctionalInterface
  public static interface Operation {
    void apply(ScoreAccess param1ScoreAccess1, ScoreAccess param1ScoreAccess2) throws CommandSyntaxException;
  }
  
  @FunctionalInterface
  private static interface SimpleOperation extends Operation {
    int apply(int param1Int1, int param1Int2) throws CommandSyntaxException;
    
    default void apply(ScoreAccess a, ScoreAccess b) throws CommandSyntaxException {
      a.set(apply(a.get(), b.get()));
    }
  }
}
