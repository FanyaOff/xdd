package net.minecraft.world.entity.ai.behavior;

import com.mojang.datafixers.kinds.App;
import java.util.function.Function;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.behavior.declarative.BehaviorBuilder;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryAccessor;
import net.minecraft.world.entity.ai.behavior.declarative.Trigger;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import org.apache.commons.lang3.mutable.MutableLong;

public class StrollToPoi {
  public static BehaviorControl<PathfinderMob> create(MemoryModuleType<GlobalPos> memoryType, float speedModifier, int closeEnoughDist, int maxDistanceFromPoi) {
    MutableLong nextOkStartTime = new MutableLong(0L);
    return BehaviorBuilder.create((Function<BehaviorBuilder.Instance<PathfinderMob>, ? extends App<BehaviorBuilder.Mu<PathfinderMob>, Trigger<PathfinderMob>>>)(i -> i.group(
          i.registered(MemoryModuleType.WALK_TARGET), 
          i.present(memoryType))
        .apply(i, (walkTarget, memory) -> (level, body, timestamp) -> {
            GlobalPos pos = (GlobalPos)i.get(memory);
            if (level.dimension() != pos.dimension() || !pos.pos().closerToCenterThan(body.position(), (double)maxDistanceFromPoi))
              return false; 
            if (timestamp <= nextOkStartTime.longValue())
              return true; 
            walkTarget.set(new WalkTarget(pos.pos(), speedModifier, closeEnoughDist));
            nextOkStartTime.setValue(timestamp + 80L);
            return true;
          })));
  }
}
