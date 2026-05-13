package net.minecraft.commands.execution;

import com.google.common.collect.Queues;
import com.mojang.brigadier.context.ContextChain;
import com.mojang.logging.LogUtils;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Objects;
import net.minecraft.commands.CommandResultCallback;
import net.minecraft.commands.execution.tasks.BuildContexts;
import net.minecraft.commands.execution.tasks.CallFunction;
import net.minecraft.commands.functions.InstantiatedFunction;
import net.minecraft.util.profiling.ProfilerFiller;
import org.slf4j.Logger;

public class ExecutionContext<T> implements AutoCloseable {
  private static final int MAX_QUEUE_DEPTH = 10000000;
  
  private static final Logger LOGGER = LogUtils.getLogger();
  
  private final int commandLimit;
  
  private final int forkLimit;
  
  private final ProfilerFiller profiler;
  
  private TraceCallbacks tracer;
  
  private int commandQuota;
  
  private boolean queueOverflow;
  
  private final Deque<CommandQueueEntry<T>> commandQueue = Queues.newArrayDeque();
  
  private final List<CommandQueueEntry<T>> newTopCommands = new ObjectArrayList();
  
  private int currentFrameDepth;
  
  public ExecutionContext(int commandLimit, int forkLimit, ProfilerFiller profiler) {
    this.commandLimit = commandLimit;
    this.forkLimit = forkLimit;
    this.profiler = profiler;
    this.commandQuota = commandLimit;
  }
  
  private static <T extends net.minecraft.commands.ExecutionCommandSource<T>> Frame createTopFrame(ExecutionContext<T> context, CommandResultCallback frameResult) {
    if (context.currentFrameDepth == 0) {
      Objects.requireNonNull(context.commandQueue);
      return new Frame(0, frameResult, context.commandQueue::clear);
    } 
    int reentrantFrameDepth = context.currentFrameDepth + 1;
    return new Frame(reentrantFrameDepth, frameResult, context.frameControlForDepth(reentrantFrameDepth));
  }
  
  public static <T extends net.minecraft.commands.ExecutionCommandSource<T>> void queueInitialFunctionCall(ExecutionContext<T> context, InstantiatedFunction<T> function, T sender, CommandResultCallback functionReturn) {
    context.queueNext(new CommandQueueEntry<>(createTopFrame(context, functionReturn), new CallFunction<T>(function, sender.callback(), false).bind(sender)));
  }
  
  public static <T extends net.minecraft.commands.ExecutionCommandSource<T>> void queueInitialCommandExecution(ExecutionContext<T> context, String command, ContextChain<T> executionChain, T sender, CommandResultCallback commandReturn) {
    context.queueNext(new CommandQueueEntry<>(createTopFrame(context, commandReturn), new BuildContexts.TopLevel<>(command, executionChain, sender)));
  }
  
  private void handleQueueOverflow() {
    this.queueOverflow = true;
    this.newTopCommands.clear();
    this.commandQueue.clear();
  }
  
  public void queueNext(CommandQueueEntry<T> entry) {
    if (this.newTopCommands.size() + this.commandQueue.size() > 10000000)
      handleQueueOverflow(); 
    if (!this.queueOverflow)
      this.newTopCommands.add(entry); 
  }
  
  public void discardAtDepthOrHigher(int depthToDiscard) {
    while (!this.commandQueue.isEmpty() && this.commandQueue.peek().frame().depth() >= depthToDiscard)
      this.commandQueue.removeFirst(); 
  }
  
  public Frame.FrameControl frameControlForDepth(int depthToDiscard) {
    return () -> discardAtDepthOrHigher(depthToDiscard);
  }
  
  public void runCommandQueue() {
    pushNewCommands();
    while (true) {
      if (this.commandQuota <= 0) {
        LOGGER.info("Command execution stopped due to limit (executed {} commands)", Integer.valueOf(this.commandLimit));
        break;
      } 
      CommandQueueEntry<T> command = this.commandQueue.pollFirst();
      if (command == null)
        return; 
      this.currentFrameDepth = command.frame().depth();
      command.execute(this);
      if (this.queueOverflow) {
        LOGGER.error("Command execution stopped due to command queue overflow (max {})", Integer.valueOf(10000000));
        break;
      } 
      pushNewCommands();
    } 
    this.currentFrameDepth = 0;
  }
  
  private void pushNewCommands() {
    for (int i = this.newTopCommands.size() - 1; i >= 0; i--)
      this.commandQueue.addFirst(this.newTopCommands.get(i)); 
    this.newTopCommands.clear();
  }
  
  public void tracer(TraceCallbacks tracer) {
    this.tracer = tracer;
  }
  
  public TraceCallbacks tracer() {
    return this.tracer;
  }
  
  public ProfilerFiller profiler() {
    return this.profiler;
  }
  
  public int forkLimit() {
    return this.forkLimit;
  }
  
  public void incrementCost() {
    this.commandQuota--;
  }
  
  public void close() {
    if (this.tracer != null)
      this.tracer.close(); 
  }
}
