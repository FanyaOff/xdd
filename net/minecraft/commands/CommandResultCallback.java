package net.minecraft.commands;

@FunctionalInterface
public interface CommandResultCallback {
  public static final CommandResultCallback EMPTY = new CommandResultCallback() {
      public void onResult(boolean success, int result) {}
      
      public String toString() {
        return "<empty>";
      }
    };
  
  void onResult(boolean paramBoolean, int paramInt);
  
  default void onSuccess(int result) {
    onResult(true, result);
  }
  
  default void onFailure() {
    onResult(false, 0);
  }
  
  static CommandResultCallback chain(CommandResultCallback first, CommandResultCallback second) {
    if (first == EMPTY)
      return second; 
    if (second == EMPTY)
      return first; 
    return (success, result) -> {
        first.onResult(success, result);
        second.onResult(success, result);
      };
  }
}
