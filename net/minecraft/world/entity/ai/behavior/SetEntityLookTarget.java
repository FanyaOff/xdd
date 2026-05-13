package net.minecraft.world.entity.ai.behavior;

import com.mojang.datafixers.kinds.App;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.behavior.declarative.BehaviorBuilder;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryAccessor;
import net.minecraft.world.entity.ai.behavior.declarative.Trigger;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.NearestVisibleLivingEntities;

public class SetEntityLookTarget {
  public static BehaviorControl<LivingEntity> create(MobCategory category, float maxDist) {
    return create(mob -> category.equals(mob.getType().getCategory()), maxDist);
  }
  
  public static OneShot<LivingEntity> create(EntityType<?> type, float maxDist) {
    return create(mob -> mob.is(type), maxDist);
  }
  
  public static OneShot<LivingEntity> create(float maxDist) {
    return create(mob -> true, maxDist);
  }
  
  public static OneShot<LivingEntity> create(Predicate<LivingEntity> predicate, float maxDist) {
    float maxDistSqr = maxDist * maxDist;
    return BehaviorBuilder.create((Function<BehaviorBuilder.Instance<LivingEntity>, ? extends App<BehaviorBuilder.Mu<LivingEntity>, Trigger<LivingEntity>>>)(i -> i.group(
          i.absent(MemoryModuleType.LOOK_TARGET), 
          i.present(MemoryModuleType.NEAREST_VISIBLE_LIVING_ENTITIES))
        .apply(i, (lookTarget, nearestEntities) -> (level, body, timestamp) -> {
            Optional<LivingEntity> target = ((NearestVisibleLivingEntities)i.get(nearestEntities)).findClosest(predicate.and(mob -> (mob.distanceToSqr(body) <= (double)maxDistSqr && !body.hasPassenger(mob))));
            if (target.isEmpty())
              return false; 
            lookTarget.set(new EntityTracker(target.get(), true));
            return true;
          })));
  }
}
