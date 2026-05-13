package net.minecraft.world.level.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.portal.TeleportTransition;

public interface Portal {
  public enum Transition {
    CONFUSION, NONE;
  }
  
  default int getPortalTransitionTime(ServerLevel level, Entity entity) {
    return 0;
  }
  
  TeleportTransition getPortalDestination(ServerLevel paramServerLevel, Entity paramEntity, BlockPos paramBlockPos);
  
  default Transition getLocalTransition() {
    return Transition.NONE;
  }
}
