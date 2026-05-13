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

public class StopAttackingIfTargetInvalid {
  private static final int TIMEOUT_TO_GET_WITHIN_ATTACK_RANGE = 200;
  
  public static <E extends Mob> BehaviorControl<E> create(TargetErasedCallback<E> onTargetErased) {
    return create((level, entity) -> false, onTargetErased, true);
  }
  
  public static <E extends Mob> BehaviorControl<E> create(StopAttackCondition stopAttackingWhen) {
    return create(stopAttackingWhen, (level, body, target) -> {
        
        }, true);
  }
  
  public static <E extends Mob> BehaviorControl<E> create() {
    return create((level, entity) -> false, (level, body, target) -> {
        
        }, true);
  }
  
  public static <E extends Mob> BehaviorControl<E> create(StopAttackCondition stopAttackingWhen, TargetErasedCallback<E> onTargetErased, boolean canGrowTiredOfTryingToReachTarget) {
    return BehaviorBuilder.create((Function<BehaviorBuilder.Instance<LivingEntity>, ? extends App<BehaviorBuilder.Mu<LivingEntity>, Trigger<LivingEntity>>>)(i -> i.group(
          i.present(MemoryModuleType.ATTACK_TARGET), 
          i.registered(MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE))
        .apply(i, (attackTarget, cantReachSince) -> (level, body, timestamp) -> {
            LivingEntity target = (LivingEntity)i.get(attackTarget);
            if (!body.canAttack(target) || (canGrowTiredOfTryingToReachTarget && 
              isTiredOfTryingToReachTarget(body, i.tryGet(cantReachSince))) || 
              !target.isAlive() || 
              target.level() != body.level() || 
              stopAttackingWhen.test(level, target)) {
              onTargetErased.accept(level, body, target);
              attackTarget.erase();
              return true;
            } 
            return true;
          })));
  }
  
  private static boolean isTiredOfTryingToReachTarget(LivingEntity body, Optional<Long> cantReachSince) {
    return (cantReachSince.isPresent() && body.level().getGameTime() - cantReachSince.get() > 200L);
  }
  
  @FunctionalInterface
  public static interface StopAttackCondition {
    boolean test(ServerLevel param1ServerLevel, LivingEntity param1LivingEntity);
  }
  
  @FunctionalInterface
  public static interface TargetErasedCallback<E> {
    void accept(ServerLevel param1ServerLevel, E param1E, LivingEntity param1LivingEntity);
  }
}
