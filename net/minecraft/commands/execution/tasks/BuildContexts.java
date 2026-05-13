package net.minecraft.commands.execution.tasks;

import com.google.common.annotations.VisibleForTesting;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.Message;
import com.mojang.brigadier.RedirectModifier;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.context.ContextChain;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.commands.CommandResultCallback;
import net.minecraft.commands.ExecutionCommandSource;
import net.minecraft.commands.execution.ChainModifiers;
import net.minecraft.commands.execution.CommandQueueEntry;
import net.minecraft.commands.execution.CustomCommandExecutor;
import net.minecraft.commands.execution.CustomModifierExecutor;
import net.minecraft.commands.execution.EntryAction;
import net.minecraft.commands.execution.ExecutionContext;
import net.minecraft.commands.execution.ExecutionControl;
import net.minecraft.commands.execution.Frame;
import net.minecraft.commands.execution.TraceCallbacks;
import net.minecraft.commands.execution.UnboundEntryAction;
import net.minecraft.network.chat.Component;

public class BuildContexts<T extends ExecutionCommandSource<T>> {
  @VisibleForTesting
  public static final DynamicCommandExceptionType ERROR_FORK_LIMIT_REACHED = new DynamicCommandExceptionType(limit -> Component.translatableEscape("command.forkLimit", new Object[] { limit }));
  
  private final String commandInput;
  
  private final ContextChain<T> command;
  
  public BuildContexts(String commandInput, ContextChain<T> command) {
    this.commandInput = commandInput;
    this.command = command;
  }
  
  protected void execute(T originalSource, List<T> initialSources, ExecutionContext<T> context, Frame frame, ChainModifiers initialModifiers) {
    ObjectArrayList<T> objectArrayList;
    ContextChain<T> currentStage = this.command;
    ChainModifiers modifiers = initialModifiers;
    List<T> currentSources = initialSources;
    if (currentStage.getStage() != ContextChain.Stage.EXECUTE) {
      context.profiler().push((Supplier<String>)(() -> "prepare " + this.commandInput));
      try {
        int forkLimit = context.forkLimit();
        while (currentStage.getStage() != ContextChain.Stage.EXECUTE) {
          CommandContext<T> contextToRun = currentStage.getTopContext();
          if (contextToRun.isForked())
            modifiers = modifiers.setForked(); 
          RedirectModifier<T> modifier = contextToRun.getRedirectModifier();
          if (modifier instanceof CustomModifierExecutor) {
            CustomModifierExecutor<T> customModifierExecutor = (CustomModifierExecutor<T>)modifier;
            customModifierExecutor.apply(originalSource, currentSources, currentStage, modifiers, ExecutionControl.create(context, frame));
            return;
          } 
          if (modifier != null) {
            context.incrementCost();
            boolean forkedMode = modifiers.isForked();
            ObjectArrayList<T> objectArrayList1 = new ObjectArrayList();
            for (T source : (Iterable<T>)currentSources) {
              try {
                Collection<T> newSources = ContextChain.runModifier(contextToRun, source, (c, s, r) -> {
                    
                    }, forkedMode);
                if (objectArrayList1.size() + newSources.size() >= forkLimit) {
                  originalSource.handleError(ERROR_FORK_LIMIT_REACHED.create(Integer.valueOf(forkLimit)), forkedMode, context.tracer());
                  return;
                } 
                objectArrayList1.addAll(newSources);
              } catch (CommandSyntaxException e) {
                source.handleError(e, forkedMode, context.tracer());
                if (!forkedMode)
                  return; 
              } 
            } 
            objectArrayList = objectArrayList1;
          } 
          currentStage = currentStage.nextStage();
        } 
      } finally {
        context.profiler().pop();
      } 
    } 
    if (objectArrayList.isEmpty()) {
      if (modifiers.isReturn())
        context.queueNext(new CommandQueueEntry<>(frame, FallthroughTask.instance())); 
      return;
    } 
    CommandContext<T> executeContext = currentStage.getTopContext();
    Command<T> command = executeContext.getCommand();
    if (command instanceof CustomCommandExecutor) {
      CustomCommandExecutor<T> customCommandExecutor = (CustomCommandExecutor<T>)command;
      ExecutionControl<T> executionControl = ExecutionControl.create(context, frame);
      for (T executionSource : (Iterable<T>)objectArrayList)
        customCommandExecutor.run(executionSource, currentStage, modifiers, executionControl); 
    } else {
      List<T> list;
      if (modifiers.isReturn()) {
        T returningSource = objectArrayList.get(0);
        returningSource = returningSource.withCallback(CommandResultCallback.chain(
              returningSource.callback(), 
              frame.returnValueConsumer()));
        list = List.of(returningSource);
      } 
      ExecuteCommand<T> action = new ExecuteCommand<>(this.commandInput, modifiers, executeContext);
      ContinuationTask.schedule(context, frame, list, (frame1, entrySource) -> 
          new CommandQueueEntry(frame1, action.bind(entrySource)));
    } 
  }
  
  protected void traceCommandStart(ExecutionContext<T> context, Frame frame) {
    TraceCallbacks tracer = context.tracer();
    if (tracer != null)
      tracer.onCommand(frame.depth(), this.commandInput); 
  }
  
  public String toString() {
    return this.commandInput;
  }
  
  public static class Unbound<T extends ExecutionCommandSource<T>> extends BuildContexts<T> implements UnboundEntryAction<T> {
    public Unbound(String commandInput, ContextChain<T> command) {
      super(commandInput, command);
    }
    
    public void execute(T sender, ExecutionContext<T> context, Frame frame) {
      traceCommandStart(context, frame);
      execute(sender, List.of(sender), context, frame, ChainModifiers.DEFAULT);
    }
  }
  
  public static class Continuation<T extends ExecutionCommandSource<T>> extends BuildContexts<T> implements EntryAction<T> {
    private final ChainModifiers modifiers;
    
    private final T originalSource;
    
    private final List<T> sources;
    
    public Continuation(String commandInput, ContextChain<T> command, ChainModifiers modifiers, T originalSource, List<T> sources) {
      super(commandInput, command);
      this.originalSource = originalSource;
      this.sources = sources;
      this.modifiers = modifiers;
    }
    
    public void execute(ExecutionContext<T> context, Frame frame) {
      execute(this.originalSource, this.sources, context, frame, this.modifiers);
    }
  }
  
  public static class TopLevel<T extends ExecutionCommandSource<T>> extends BuildContexts<T> implements EntryAction<T> {
    private final T source;
    
    public TopLevel(String commandInput, ContextChain<T> command, T source) {
      super(commandInput, command);
      this.source = source;
    }
    
    public void execute(ExecutionContext<T> context, Frame frame) {
      traceCommandStart(context, frame);
      execute(this.source, List.of(this.source), context, frame, ChainModifiers.DEFAULT);
    }
  }
}
