package net.minecraft.commands.functions;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.ParseResults;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.context.ContextChain;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.List;
import java.util.Optional;
import net.minecraft.commands.Commands;
import net.minecraft.commands.FunctionInstantiationException;
import net.minecraft.commands.execution.UnboundEntryAction;
import net.minecraft.commands.execution.tasks.BuildContexts;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;

public interface CommandFunction<T> {
  Identifier id();
  
  InstantiatedFunction<T> instantiate(CompoundTag paramCompoundTag, CommandDispatcher<T> paramCommandDispatcher) throws FunctionInstantiationException;
  
  private static boolean shouldConcatenateNextLine(CharSequence line) {
    int length = line.length();
    return (length > 0 && line.charAt(length - 1) == '\\');
  }
  
  static <T extends net.minecraft.commands.ExecutionCommandSource<T>> CommandFunction<T> fromLines(Identifier id, CommandDispatcher<T> dispatcher, T compilationContext, List<String> lines) {
    FunctionBuilder<T> functionBuilder = new FunctionBuilder<>();
    for (int i = 0; i < lines.size(); i++) {
      int lineNumber = i + 1;
      String inputLine = lines.get(i).trim();
      if (shouldConcatenateNextLine(inputLine)) {
        StringBuilder builder = new StringBuilder(inputLine);
        while (true) {
          i++;
          if (i == lines.size())
            throw new IllegalArgumentException("Line continuation at end of file"); 
          builder.deleteCharAt(builder.length() - 1);
          String innerLine = lines.get(i).trim();
          builder.append(innerLine);
          checkCommandLineLength(builder);
          if (!shouldConcatenateNextLine(builder)) {
            String line = builder.toString();
            checkCommandLineLength(line);
            StringReader input = new StringReader(line);
            if (!input.canRead() || input.peek() == '#')
              break; 
            if (input.peek() == '/') {
              input.skip();
              if (input.peek() == '/')
                throw new IllegalArgumentException("Unknown or invalid command '" + line + "' on line " + lineNumber + " (if you intended to make a comment, use '#' not '//')"); 
              String name = input.readUnquotedString();
              throw new IllegalArgumentException("Unknown or invalid command '" + line + "' on line " + lineNumber + " (did you mean '" + name + "'? Do not use a preceding forwards slash.)");
            } 
            if (input.peek() == '$') {
              functionBuilder.addMacro(line.substring(1), lineNumber, compilationContext);
            } else {
              try {
                functionBuilder.addCommand(parseCommand(dispatcher, compilationContext, input));
              } catch (CommandSyntaxException e) {
                throw new IllegalArgumentException("Whilst parsing command on line " + lineNumber + ": " + e.getMessage());
              } 
            } 
          } 
        } 
      } else {
        String line = inputLine;
        continue;
      } 
    } 
    return functionBuilder.build(id);
  }
  
  static void checkCommandLineLength(CharSequence line) {
    if (line.length() > 2000000) {
      CharSequence truncated = line.subSequence(0, Math.min(512, 2000000));
      throw new IllegalStateException("Command too long: " + line.length() + " characters, contents: " + String.valueOf(truncated) + "...");
    } 
  }
  
  static <T extends net.minecraft.commands.ExecutionCommandSource<T>> UnboundEntryAction<T> parseCommand(CommandDispatcher<T> dispatcher, T compilationContext, StringReader input) throws CommandSyntaxException {
    ParseResults<T> parse = dispatcher.parse(input, compilationContext);
    Commands.validateParseResults(parse);
    Optional<ContextChain<T>> commandChain = ContextChain.tryFlatten(parse.getContext().build(input.getString()));
    if (commandChain.isEmpty())
      throw CommandSyntaxException.BUILT_IN_EXCEPTIONS.dispatcherUnknownCommand().createWithContext(parse.getReader()); 
    return new BuildContexts.Unbound<>(input.getString(), commandChain.get());
  }
}
