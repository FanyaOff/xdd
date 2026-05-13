package net.minecraft.world.entity.ai.behavior;

import com.mojang.datafixers.kinds.App;
import java.util.Optional;
import java.util.function.Function;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.behavior.declarative.BehaviorBuilder;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryAccessor;
import net.minecraft.world.entity.ai.behavior.declarative.Trigger;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;

public class StartAttacking {
  public static <E extends Mob> BehaviorControl<E> create(TargetFinder<E> targetFinderFunction) {
    return create((level, body) -> true, targetFinderFunction);
  }
  
  public static <E extends Mob> BehaviorControl<E> create(StartAttackingCondition<E> canAttackPredicate, TargetFinder<E> targetFinderFunction) {
    return BehaviorBuilder.create((Function<BehaviorBuilder.Instance<LivingEntity>, ? extends App<BehaviorBuilder.Mu<LivingEntity>, Trigger<LivingEntity>>>)(i -> i.group(
          i.absent(MemoryModuleType.ATTACK_TARGET), 
          i.registered(MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE))
        .apply(i, (attackTarget, cantReachSince) -> (level, body, timestamp) -> {
            if (!canAttackPredicate.test(level, body))
              return false; 
            Optional<? extends LivingEntity> target = targetFinderFunction.get(level, body);
            if (target.isEmpty())
              return false; 
            LivingEntity targetEntity = target.get();
            if (!body.canAttack(targetEntity))
              return false; 
            attackTarget.set(targetEntity);
            cantReachSince.erase();
            return true;
          })));
  }
  
  @FunctionalInterface
  public static interface StartAttackingCondition<E> {
    boolean test(ServerLevel param1ServerLevel, E param1E);
  }
  
  @FunctionalInterface
  public static interface TargetFinder<E> {
    Optional<? extends LivingEntity> get(ServerLevel param1ServerLevel, E param1E);
  }
}
