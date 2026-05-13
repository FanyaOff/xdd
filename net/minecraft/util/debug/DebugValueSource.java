package net.minecraft.util.debug;

import net.minecraft.server.level.ServerLevel;

public interface DebugValueSource {
  void registerDebugValues(ServerLevel paramServerLevel, Registration paramRegistration);
  
  public static interface ValueGetter<T> {
    T get();
  }
  
  public static interface Registration {
    <T> void register(DebugSubscription<T> param1DebugSubscription, DebugValueSource.ValueGetter<T> param1ValueGetter);
  }
}
