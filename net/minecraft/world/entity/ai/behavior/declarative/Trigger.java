package net.minecraft.world.entity.ai.behavior.declarative;

import net.minecraft.server.level.ServerLevel;

public interface Trigger<E extends net.minecraft.world.entity.LivingEntity> {
  boolean trigger(ServerLevel paramServerLevel, E paramE, long paramLong);
}
