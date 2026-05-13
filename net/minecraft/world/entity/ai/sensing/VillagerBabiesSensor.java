package net.minecraft.world.entity.ai.sensing;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableSet;
import java.util.List;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.NearestVisibleLivingEntities;

public class VillagerBabiesSensor extends Sensor<LivingEntity> {
  public Set<MemoryModuleType<?>> requires() {
    return (Set<MemoryModuleType<?>>)ImmutableSet.of(MemoryModuleType.VISIBLE_VILLAGER_BABIES);
  }
  
  protected void doTick(ServerLevel level, LivingEntity body) {
    body.getBrain().setMemory(MemoryModuleType.VISIBLE_VILLAGER_BABIES, getNearestVillagerBabies(body));
  }
  
  private List<LivingEntity> getNearestVillagerBabies(LivingEntity myBody) {
    return (List<LivingEntity>)ImmutableList.copyOf(getVisibleEntities(myBody).findAll(this::isVillagerBaby));
  }
  
  private boolean isVillagerBaby(LivingEntity entity) {
    return (entity.is(EntityTypes.VILLAGER) && entity.isBaby());
  }
  
  private NearestVisibleLivingEntities getVisibleEntities(LivingEntity myBody) {
    return myBody.getBrain().<NearestVisibleLivingEntities>getMemory(MemoryModuleType.NEAREST_VISIBLE_LIVING_ENTITIES)
      .orElse(NearestVisibleLivingEntities.empty());
  }
}
