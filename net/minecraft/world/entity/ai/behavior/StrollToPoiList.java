package net.minecraft.world.entity.ai.behavior;

import com.mojang.datafixers.kinds.App;
import java.util.List;
import java.util.function.Function;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.declarative.BehaviorBuilder;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryAccessor;
import net.minecraft.world.entity.ai.behavior.declarative.Trigger;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.npc.villager.Villager;
import org.apache.commons.lang3.mutable.MutableLong;

public class StrollToPoiList {
  public static BehaviorControl<Villager> create(MemoryModuleType<List<GlobalPos>> strollToMemoryType, float speedModifier, int closeEnoughDist, int maxDistanceFromPoi, MemoryModuleType<GlobalPos> mustBeCloseToMemoryType) {
    MutableLong nextOkStartTime = new MutableLong(0L);
    return BehaviorBuilder.create((Function<BehaviorBuilder.Instance<Villager>, ? extends App<BehaviorBuilder.Mu<Villager>, Trigger<Villager>>>)(i -> i.group(
          i.registered(MemoryModuleType.WALK_TARGET), 
          i.present(strollToMemoryType), 
          i.present(mustBeCloseToMemoryType))
        .apply(i, (walkTarget, strollToMemory, mustBeCloseToMemory) -> (level, body, timestamp) -> {
            List<GlobalPos> strollTo = (List<GlobalPos>)i.get(strollToMemory);
            GlobalPos stayCloseTo = (GlobalPos)i.get(mustBeCloseToMemory);
            if (strollTo.isEmpty())
              return false; 
            GlobalPos targetPos = strollTo.get(level.getRandom().nextInt(strollTo.size()));
            if (targetPos == null || level.dimension() != targetPos.dimension() || !stayCloseTo.pos().closerToCenterThan(body.position(), (double)maxDistanceFromPoi))
              return false; 
            if (timestamp > nextOkStartTime.longValue()) {
              walkTarget.set(new WalkTarget(targetPos.pos(), speedModifier, closeEnoughDist));
              nextOkStartTime.setValue(timestamp + 100L);
            } 
            return true;
          })));
  }
}
