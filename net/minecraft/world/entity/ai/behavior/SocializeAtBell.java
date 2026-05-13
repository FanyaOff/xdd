package net.minecraft.world.entity.ai.behavior;

import com.mojang.datafixers.kinds.App;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.behavior.declarative.BehaviorBuilder;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryAccessor;
import net.minecraft.world.entity.ai.behavior.declarative.Trigger;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.NearestVisibleLivingEntities;
import net.minecraft.world.entity.ai.memory.WalkTarget;

public class SocializeAtBell {
  private static final float SPEED_MODIFIER = 0.3F;
  
  public static OneShot<LivingEntity> create() {
    return BehaviorBuilder.create((Function<BehaviorBuilder.Instance<LivingEntity>, ? extends App<BehaviorBuilder.Mu<LivingEntity>, Trigger<LivingEntity>>>)(i -> i.group(
          i.registered(MemoryModuleType.WALK_TARGET), 
          i.registered(MemoryModuleType.LOOK_TARGET), 
          i.present(MemoryModuleType.MEETING_POINT), 
          i.present(MemoryModuleType.NEAREST_VISIBLE_LIVING_ENTITIES), 
          i.absent(MemoryModuleType.INTERACTION_TARGET))
        .apply(i, (walkTarget, lookTarget, meetingPoint, nearestEntities, interactionTarget) -> (level, body, timestamp) -> {
            GlobalPos memory = (GlobalPos)i.get(meetingPoint);
            NearestVisibleLivingEntities visibleEntities = (NearestVisibleLivingEntities)i.get(nearestEntities);
            if (level.getRandom().nextInt(100) == 0 && 
              level.dimension() == memory.dimension() && 
              memory.pos().closerToCenterThan(body.position(), 4.0D) && 
              visibleEntities.contains((Predicate<LivingEntity>)(mob -> mob.is(EntityTypes.VILLAGER)))) {
              visibleEntities.findClosest(mob -> (mob.is(EntityTypes.VILLAGER) && mob.distanceToSqr(body) <= 32.0D)).ifPresent(mob -> {
                    interactionTarget.set(mob);
                    lookTarget.set(new EntityTracker(mob, true));
                    walkTarget.set(new WalkTarget(new EntityTracker(mob, false), 0.3F, 1));
                  });
              return true;
            } 
            return false;
          })));
  }
}
