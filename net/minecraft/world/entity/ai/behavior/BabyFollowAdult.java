package net.minecraft.world.entity.ai.behavior;

import com.mojang.datafixers.kinds.App;
import java.util.function.Function;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.behavior.declarative.BehaviorBuilder;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryAccessor;
import net.minecraft.world.entity.ai.behavior.declarative.Trigger;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;

public class BabyFollowAdult {
  public static OneShot<LivingEntity> create(UniformInt followRange, float speedModifier) {
    return create(followRange, mob -> speedModifier, MemoryModuleType.NEAREST_VISIBLE_ADULT, false);
  }
  
  public static OneShot<LivingEntity> create(UniformInt followRange, Function<LivingEntity, Float> speedModifier, MemoryModuleType<? extends LivingEntity> nearestVisibleType, boolean targetEye) {
    return BehaviorBuilder.create((Function<BehaviorBuilder.Instance<LivingEntity>, ? extends App<BehaviorBuilder.Mu<LivingEntity>, Trigger<LivingEntity>>>)(i -> i.group(
          i.present(nearestVisibleType), 
          i.registered(MemoryModuleType.LOOK_TARGET), 
          i.absent(MemoryModuleType.WALK_TARGET))
        .apply(i, (nearestAdult, lookTarget, walkTarget) -> (level, body, timestamp) -> {
            if (!body.isBaby())
              return false; 
            LivingEntity adult = (LivingEntity)i.get(nearestAdult);
            if (body.closerThan(adult, (double)(followRange.maxInclusive() + 1)) && !body.closerThan(adult, (double)followRange.minInclusive())) {
              WalkTarget target = new WalkTarget(new EntityTracker(adult, targetEye, targetEye), speedModifier.apply(body), followRange.minInclusive() - 1);
              lookTarget.set(new EntityTracker(adult, true, targetEye));
              walkTarget.set(target);
              return true;
            } 
            return false;
          })));
  }
}
