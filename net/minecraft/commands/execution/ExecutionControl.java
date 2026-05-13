package net.minecraft.commands.execution;

public interface ExecutionControl<T> {
  void queueNext(EntryAction<T> paramEntryAction);
  
  void tracer(TraceCallbacks paramTraceCallbacks);
  
  TraceCallbacks tracer();
  
  Frame currentFrame();
  
  static <T extends net.minecraft.commands.ExecutionCommandSource<T>> ExecutionControl<T> create(final ExecutionContext<T> context, final Frame frame) {
    return new ExecutionControl<>() {
        public void queueNext(EntryAction<T> action) {
          context.queueNext(new CommandQueueEntry<>(frame, action));
        }
        
        public void tracer(TraceCallbacks tracer) {
          context.tracer(tracer);
        }
        
        public TraceCallbacks tracer() {
          return context.tracer();
        }
        
        public Frame currentFrame() {
          return frame;
        }
      };
  }
}
