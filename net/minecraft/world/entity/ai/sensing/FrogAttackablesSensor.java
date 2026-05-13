package net.minecraft.world.entity.ai.sensing;

import com.google.common.collect.Sets;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.frog.Frog;

public class FrogAttackablesSensor extends NearestVisibleLivingEntitySensor {
  public static final float TARGET_DETECTION_DISTANCE = 10.0F;
  
  protected boolean isMatchingEntity(ServerLevel level, LivingEntity body, LivingEntity mob) {
    if (Sensor.isEntityAttackable(level, body, mob) && 
      Frog.canEat(mob) && 
      !isUnreachableAttackTarget(body, mob))
      return mob.closerThan(body, 10.0D); 
    return false;
  }
  
  private boolean isUnreachableAttackTarget(LivingEntity body, LivingEntity mob) {
    List<UUID> unreachableAttackTargets = body.getBrain().<List<UUID>>getMemory(MemoryModuleType.UNREACHABLE_TONGUE_TARGETS).orElseGet(java.util.ArrayList::new);
    return unreachableAttackTargets.contains(mob.getUUID());
  }
  
  protected MemoryModuleType<LivingEntity> getMemoryToSet() {
    return MemoryModuleType.NEAREST_ATTACKABLE;
  }
  
  public Set<MemoryModuleType<?>> requires() {
    return (Set<MemoryModuleType<?>>)Sets.union(super.requires(), Set.of(MemoryModuleType.UNREACHABLE_TONGUE_TARGETS));
  }
}
