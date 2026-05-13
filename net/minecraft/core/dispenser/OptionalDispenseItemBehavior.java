package net.minecraft.core.dispenser;

public abstract class OptionalDispenseItemBehavior extends DefaultDispenseItemBehavior {
  private boolean success = true;
  
  public boolean isSuccess() {
    return this.success;
  }
  
  public void setSuccess(boolean success) {
    this.success = success;
  }
  
  protected void playSound(BlockSource source) {
    source.level().levelEvent(isSuccess() ? 1000 : 1001, source.pos(), 0);
  }
}
