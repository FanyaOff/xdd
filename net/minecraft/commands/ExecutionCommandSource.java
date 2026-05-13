package net.minecraft.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.Message;
import com.mojang.brigadier.ResultConsumer;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandExceptionType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.execution.TraceCallbacks;
import net.minecraft.server.permissions.PermissionSetSupplier;

public interface ExecutionCommandSource<T extends ExecutionCommandSource<T>> extends PermissionSetSupplier {
  T withCallback(CommandResultCallback paramCommandResultCallback);
  
  CommandResultCallback callback();
  
  default T clearCallbacks() {
    return withCallback(CommandResultCallback.EMPTY);
  }
  
  CommandDispatcher<T> dispatcher();
  
  void handleError(CommandExceptionType paramCommandExceptionType, Message paramMessage, boolean paramBoolean, TraceCallbacks paramTraceCallbacks);
  
  boolean isSilent();
  
  default void handleError(CommandSyntaxException e, boolean forked, TraceCallbacks tracer) {
    handleError(e.getType(), e.getRawMessage(), forked, tracer);
  }
  
  static <T extends ExecutionCommandSource<T>> ResultConsumer<T> resultConsumer() {
    return (context, success, result) -> ((ExecutionCommandSource)context.getSource()).callback().onResult(success, result);
  }
}
