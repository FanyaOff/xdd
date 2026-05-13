package net.minecraft.world.entity.ai.behavior;

import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;

public interface BehaviorControl<E extends net.minecraft.world.entity.LivingEntity> {
  Behavior.Status getStatus();
  
  Set<MemoryModuleType<?>> getRequiredMemories();
  
  boolean tryStart(ServerLevel paramServerLevel, E paramE, long paramLong);
  
  void tickOrStop(ServerLevel paramServerLevel, E paramE, long paramLong);
  
  void doStop(ServerLevel paramServerLevel, E paramE, long paramLong);
  
  String debugString();
}
