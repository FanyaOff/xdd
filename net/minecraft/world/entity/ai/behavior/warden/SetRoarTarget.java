package net.minecraft.world.entity.ai.behavior.warden;

import com.mojang.datafixers.kinds.App;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.behavior.BehaviorControl;
import net.minecraft.world.entity.ai.behavior.declarative.BehaviorBuilder;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryAccessor;
import net.minecraft.world.entity.ai.behavior.declarative.Trigger;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.warden.Warden;

public class SetRoarTarget {
  public static <E extends Warden> BehaviorControl<E> create(Function<E, Optional<? extends LivingEntity>> targetFinderFunction) {
    return BehaviorBuilder.create((Function<BehaviorBuilder.Instance<LivingEntity>, ? extends App<BehaviorBuilder.Mu<LivingEntity>, Trigger<LivingEntity>>>)(i -> i.group(
          i.absent(MemoryModuleType.ROAR_TARGET), 
          i.absent(MemoryModuleType.ATTACK_TARGET), 
          i.registered(MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE))
        .apply(i, (roarTarget, attackTarget, cantReachSince) -> (level, body, timestamp) -> {
            Optional<? extends LivingEntity> target = targetFinderFunction.apply(body);
            Objects.requireNonNull(body);
            if (target.filter(body::canTargetEntity).isEmpty())
              return false; 
            roarTarget.set(target.get());
            cantReachSince.erase();
            return true;
          })));
  }
}
