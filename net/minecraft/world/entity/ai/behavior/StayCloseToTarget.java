package net.minecraft.world.entity.ai.behavior;

import com.mojang.datafixers.kinds.App;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.behavior.declarative.BehaviorBuilder;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryAccessor;
import net.minecraft.world.entity.ai.behavior.declarative.Trigger;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;

public class StayCloseToTarget {
  public static BehaviorControl<LivingEntity> create(Function<LivingEntity, Optional<PositionTracker>> targetPositionGetter, Predicate<LivingEntity> shouldRunPredicate, int closeEnough, int tooFar, float speedModifier) {
    return BehaviorBuilder.create((Function<BehaviorBuilder.Instance<LivingEntity>, ? extends App<BehaviorBuilder.Mu<LivingEntity>, Trigger<LivingEntity>>>)(i -> i.group(
          i.registered(MemoryModuleType.LOOK_TARGET), 
          i.registered(MemoryModuleType.WALK_TARGET))
        .apply(i, (lookTarget, walkTarget) -> (level, body, timestamp) -> {
            Optional<PositionTracker> targetPosition = targetPositionGetter.apply(body);
            if (targetPosition.isEmpty() || !shouldRunPredicate.test(body))
              return false; 
            PositionTracker positionTracker = targetPosition.get();
            if (body.position().closerThan(positionTracker.currentPosition(), (double)tooFar))
              return false; 
            PositionTracker target = targetPosition.get();
            lookTarget.set(target);
            walkTarget.set(new WalkTarget(target, speedModifier, closeEnough));
            return true;
          })));
  }
}
