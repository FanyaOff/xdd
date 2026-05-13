package net.minecraft.commands.execution;

import net.minecraft.resources.Identifier;

public interface TraceCallbacks extends AutoCloseable {
  void onCommand(int paramInt, String paramString);
  
  void onReturn(int paramInt1, String paramString, int paramInt2);
  
  void onError(String paramString);
  
  void onCall(int paramInt1, Identifier paramIdentifier, int paramInt2);
  
  void close();
}
