package net.minecraft.commands;

import net.minecraft.network.chat.Component;

public interface CommandSource {
  public static final CommandSource NULL = new CommandSource() {
      public void sendSystemMessage(Component message) {}
      
      public boolean acceptsSuccess() {
        return false;
      }
      
      public boolean acceptsFailure() {
        return false;
      }
      
      public boolean shouldInformAdmins() {
        return false;
      }
    };
  
  void sendSystemMessage(Component paramComponent);
  
  boolean acceptsSuccess();
  
  boolean acceptsFailure();
  
  boolean shouldInformAdmins();
  
  default boolean alwaysAccepts() {
    return false;
  }
}
