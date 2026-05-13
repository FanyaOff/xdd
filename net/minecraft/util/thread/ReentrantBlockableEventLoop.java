package net.minecraft.util.thread;

public abstract class ReentrantBlockableEventLoop<R extends Runnable> extends BlockableEventLoop<R> {
  private int reentrantCount;
  
  public ReentrantBlockableEventLoop(String name, boolean propagatesCrashes) {
    super(name, propagatesCrashes);
  }
  
  protected boolean scheduleExecutables() {
    return (runningTask() || super.scheduleExecutables());
  }
  
  protected boolean runningTask() {
    return (this.reentrantCount != 0);
  }
  
  protected void doRunTask(R task) {
    this.reentrantCount++;
    try {
      super.doRunTask(task);
    } finally {
      this.reentrantCount--;
    } 
  }
}
