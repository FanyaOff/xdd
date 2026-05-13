package net.minecraft.world.entity.monster.piglin;

import com.mojang.datafixers.kinds.App;
import java.util.Optional;
import java.util.function.Function;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.behavior.BehaviorControl;
import net.minecraft.world.entity.ai.behavior.declarative.BehaviorBuilder;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryAccessor;
import net.minecraft.world.entity.ai.behavior.declarative.Trigger;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;

public class StopAdmiringIfTiredOfTryingToReachItem {
  public static BehaviorControl<LivingEntity> create(int maxTimeToReachItem, int disableTime) {
    return BehaviorBuilder.create((Function<BehaviorBuilder.Instance<LivingEntity>, ? extends App<BehaviorBuilder.Mu<LivingEntity>, Trigger<LivingEntity>>>)(i -> i.group(
          i.present(MemoryModuleType.ADMIRING_ITEM), 
          i.present(MemoryModuleType.NEAREST_VISIBLE_WANTED_ITEM), 
          i.registered(MemoryModuleType.TIME_TRYING_TO_REACH_ADMIRE_ITEM), 
          i.registered(MemoryModuleType.DISABLE_WALK_TO_ADMIRE_ITEM))
        .apply(i, (admiring, nearestVisible, time, disableWalk) -> (level, body, timestamp) -> {
            if (!body.getOffhandItem().isEmpty())
              return false; 
            Optional<Integer> tryReachItemTimeOptional = i.tryGet(time);
            if (tryReachItemTimeOptional.isEmpty()) {
              time.set(Integer.valueOf(0));
            } else {
              int timeTryingToReach = tryReachItemTimeOptional.get();
              if (timeTryingToReach > maxTimeToReachItem) {
                admiring.erase();
                time.erase();
                disableWalk.setWithExpiry(Boolean.valueOf(true), (long)disableTime);
              } else {
                time.set(Integer.valueOf(timeTryingToReach + 1));
              } 
            } 
            return true;
          })));
  }
}
