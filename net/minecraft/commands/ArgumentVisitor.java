package net.minecraft.commands;

import com.mojang.brigadier.ParseResults;
import com.mojang.brigadier.context.CommandContextBuilder;
import com.mojang.brigadier.context.ParsedArgument;
import com.mojang.brigadier.context.ParsedCommandNode;
import com.mojang.brigadier.tree.ArgumentCommandNode;
import com.mojang.brigadier.tree.CommandNode;
import java.util.Map;

public class ArgumentVisitor {
  public static <S> void visitArguments(ParseResults<S> command, Output<S> output, boolean rejectRootRedirects) {
    CommandContextBuilder<S> rootContext = command.getContext();
    CommandContextBuilder<S> context = rootContext;
    visitNodeArguments(context, output);
    CommandContextBuilder<S> child;
    while ((child = context.getChild()) != null) {
      if (rejectRootRedirects && child.getRootNode() == rootContext.getRootNode())
        break; 
      visitNodeArguments(child, output);
      context = child;
    } 
  }
  
  private static <S> void visitNodeArguments(CommandContextBuilder<S> context, Output<S> output) {
    Map<String, ParsedArgument<S, ?>> values = context.getArguments();
    for (ParsedCommandNode<S> node : (Iterable<ParsedCommandNode<S>>)context.getNodes()) {
      CommandNode commandNode = node.getNode();
      if (commandNode instanceof ArgumentCommandNode) {
        ArgumentCommandNode<S, ?> argument = (ArgumentCommandNode<S, ?>)commandNode;
        ParsedArgument<S, ?> value = values.get(argument.getName());
        callVisitor(context, output, argument, value);
      } 
    } 
  }
  
  private static <S, T> void callVisitor(CommandContextBuilder<S> context, Output<S> output, ArgumentCommandNode<S, T> argument, ParsedArgument<S, ?> value) {
    output.accept(context, argument, (ParsedArgument)value);
  }
  
  @FunctionalInterface
  public static interface Output<S> {
    <T> void accept(CommandContextBuilder<S> param1CommandContextBuilder, ArgumentCommandNode<S, T> param1ArgumentCommandNode, ParsedArgument<S, T> param1ParsedArgument);
  }
}
