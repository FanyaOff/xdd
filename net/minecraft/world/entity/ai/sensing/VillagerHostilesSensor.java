package net.minecraft.world.entity.ai.sensing;

import com.google.common.collect.ImmutableMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;

public class VillagerHostilesSensor extends NearestVisibleLivingEntitySensor {
  private static final ImmutableMap<EntityType<?>, Float> ACCEPTABLE_DISTANCE_FROM_HOSTILES = ImmutableMap.builder()
    .put(EntityTypes.DROWNED, Float.valueOf(8.0F))
    .put(EntityTypes.EVOKER, Float.valueOf(12.0F))
    .put(EntityTypes.HUSK, Float.valueOf(8.0F))
    .put(EntityTypes.ILLUSIONER, Float.valueOf(12.0F))
    .put(EntityTypes.PILLAGER, Float.valueOf(15.0F))
    .put(EntityTypes.RAVAGER, Float.valueOf(12.0F))
    .put(EntityTypes.VEX, Float.valueOf(8.0F))
    .put(EntityTypes.VINDICATOR, Float.valueOf(10.0F))
    .put(EntityTypes.ZOGLIN, Float.valueOf(10.0F))
    .put(EntityTypes.ZOMBIE, Float.valueOf(8.0F))
    .put(EntityTypes.ZOMBIE_VILLAGER, Float.valueOf(8.0F))
    .build();
  
  protected boolean isMatchingEntity(ServerLevel level, LivingEntity body, LivingEntity mob) {
    return (isHostile(mob) && isClose(body, mob));
  }
  
  private boolean isClose(LivingEntity body, LivingEntity mob) {
    float distThreshold = (Float)ACCEPTABLE_DISTANCE_FROM_HOSTILES.get(mob.getType());
    return (mob.distanceToSqr(body) <= (double)(distThreshold * distThreshold));
  }
  
  protected MemoryModuleType<LivingEntity> getMemoryToSet() {
    return MemoryModuleType.NEAREST_HOSTILE;
  }
  
  private boolean isHostile(LivingEntity entity) {
    return ACCEPTABLE_DISTANCE_FROM_HOSTILES.containsKey(entity.getType());
  }
}
