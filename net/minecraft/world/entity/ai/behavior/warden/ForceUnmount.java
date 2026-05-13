package net.minecraft.world.entity.ai.behavior.warden;

import com.google.common.collect.ImmutableMap;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;

public class ForceUnmount extends Behavior<LivingEntity> {
  public ForceUnmount() {
    super((Map<MemoryModuleType<?>, MemoryStatus>)ImmutableMap.of());
  }
  
  protected boolean checkExtraStartConditions(ServerLevel level, LivingEntity body) {
    return body.isPassenger();
  }
  
  protected void start(ServerLevel level, LivingEntity body, long timestamp) {
    body.unRide();
  }
}
