package net.minecraft.world.entity.ai.sensing;

import com.google.common.collect.ImmutableSet;
import com.google.common.collect.Iterables;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.warden.Warden;

public class WardenEntitySensor extends NearestLivingEntitySensor<Warden> {
  public Set<MemoryModuleType<?>> requires() {
    return (Set<MemoryModuleType<?>>)ImmutableSet.copyOf(Iterables.concat(super
          .requires(), 
          List.of(MemoryModuleType.NEAREST_ATTACKABLE)));
  }
  
  protected void doTick(ServerLevel level, Warden body) {
    super.doTick(level, body);
    getClosest(body, e -> e.is(EntityTypes.PLAYER))
      .or(() -> getClosest(body, e -> !e.is(EntityTypes.PLAYER)))
      .ifPresentOrElse(entity -> 
        body.getBrain().setMemory(MemoryModuleType.NEAREST_ATTACKABLE, entity), () -> 
        body.getBrain().eraseMemory(MemoryModuleType.NEAREST_ATTACKABLE));
  }
  
  private static Optional<LivingEntity> getClosest(Warden body, Predicate<LivingEntity> test) {
    Objects.requireNonNull(body);
    return body.getBrain().<List<LivingEntity>>getMemory(MemoryModuleType.NEAREST_LIVING_ENTITIES).stream().flatMap(Collection::stream).filter(body::canTargetEntity)
      .filter(test)
      .findFirst();
  }
}
