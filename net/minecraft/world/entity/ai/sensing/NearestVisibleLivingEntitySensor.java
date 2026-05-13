package net.minecraft.world.entity.ai.sensing;

import java.util.Optional;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.NearestVisibleLivingEntities;

public abstract class NearestVisibleLivingEntitySensor extends Sensor<LivingEntity> {
  public Set<MemoryModuleType<?>> requires() {
    return Set.of(getMemoryToSet(), MemoryModuleType.NEAREST_VISIBLE_LIVING_ENTITIES);
  }
  
  protected void doTick(ServerLevel level, LivingEntity body) {
    body.getBrain().setMemory(getMemoryToSet(), getNearestEntity(level, body));
  }
  
  private Optional<LivingEntity> getNearestEntity(ServerLevel level, LivingEntity body) {
    return getVisibleEntities(body).flatMap(livingEntities -> 
        livingEntities.findClosest(mob -> isMatchingEntity(level, body, mob)));
  }
  
  protected Optional<NearestVisibleLivingEntities> getVisibleEntities(LivingEntity body) {
    return body.getBrain().getMemory(MemoryModuleType.NEAREST_VISIBLE_LIVING_ENTITIES);
  }
  
  protected abstract boolean isMatchingEntity(ServerLevel paramServerLevel, LivingEntity paramLivingEntity1, LivingEntity paramLivingEntity2);
  
  protected abstract MemoryModuleType<LivingEntity> getMemoryToSet();
}
