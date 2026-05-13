package net.minecraft.world.level.gameevent;

import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

public interface GameEventListener {
  PositionSource getListenerSource();
  
  int getListenerRadius();
  
  boolean handleGameEvent(ServerLevel paramServerLevel, Holder<GameEvent> paramHolder, GameEvent.Context paramContext, Vec3 paramVec3);
  
  public enum DeliveryMode {
    UNSPECIFIED, BY_DISTANCE;
  }
  
  default DeliveryMode getDeliveryMode() {
    return DeliveryMode.UNSPECIFIED;
  }
  
  public static interface Provider<T extends GameEventListener> {
    T getListener();
  }
}
