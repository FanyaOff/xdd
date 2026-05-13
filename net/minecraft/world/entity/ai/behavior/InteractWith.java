package net.minecraft.world.entity.ai.behavior;

import com.mojang.datafixers.kinds.App;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.behavior.declarative.BehaviorBuilder;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryAccessor;
import net.minecraft.world.entity.ai.behavior.declarative.Trigger;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.NearestVisibleLivingEntities;
import net.minecraft.world.entity.ai.memory.WalkTarget;

public class InteractWith {
  public static <T extends LivingEntity> BehaviorControl<LivingEntity> of(EntityType<? extends T> type, int interactionRange, MemoryModuleType<T> interactionTarget, float speedModifier, int stopDistance) {
    return of(type, interactionRange, mob -> true, mob -> true, interactionTarget, speedModifier, stopDistance);
  }
  
  public static <E extends LivingEntity, T extends LivingEntity> BehaviorControl<E> of(EntityType<? extends T> type, int interactionRange, Predicate<E> selfFilter, Predicate<T> targetFilter, MemoryModuleType<T> interactionTarget, float speedModifier, int stopDistance) {
    int interactionRangeSqr = interactionRange * interactionRange;
    Predicate<LivingEntity> isTargetValid = mob -> (mob.is(type) && targetFilter.test(mob));
    return BehaviorBuilder.create((Function<BehaviorBuilder.Instance<E>, ? extends App<BehaviorBuilder.Mu<E>, Trigger<E>>>)(i -> i.group(
          i.registered(interactionTarget), 
          i.registered(MemoryModuleType.LOOK_TARGET), 
          i.absent(MemoryModuleType.WALK_TARGET), 
          i.present(MemoryModuleType.NEAREST_VISIBLE_LIVING_ENTITIES))
        .apply(i, (target, lookTarget, walkTarget, nearestEntities) -> (level, body, timestamp) -> {
            NearestVisibleLivingEntities entities = (NearestVisibleLivingEntities)i.get(nearestEntities);
            if (selfFilter.test(body) && entities.contains(isTargetValid)) {
              Optional<LivingEntity> closest = entities.findClosest(mob -> (mob.distanceToSqr(body) <= (double)interactionRangeSqr && isTargetValid.test(mob)));
              closest.ifPresent(mob -> {
                    target.set(mob);
                    lookTarget.set(new EntityTracker(mob, true));
                    walkTarget.set(new WalkTarget(new EntityTracker(mob, false), speedModifier, stopDistance));
                  });
              return true;
            } 
            return false;
          })));
  }
}
