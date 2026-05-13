package net.minecraft.commands.execution;

@FunctionalInterface
public interface UnboundEntryAction<T> {
  void execute(T paramT, ExecutionContext<T> paramExecutionContext, Frame paramFrame);
  
  default EntryAction<T> bind(T sender) {
    return (context, frame) -> execute(sender, context, frame);
  }
}
