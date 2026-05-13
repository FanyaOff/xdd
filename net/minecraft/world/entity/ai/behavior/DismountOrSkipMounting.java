package net.minecraft.world.entity.ai.behavior;

import com.mojang.datafixers.kinds.App;
import java.util.function.BiPredicate;
import java.util.function.Function;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.behavior.declarative.BehaviorBuilder;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryAccessor;
import net.minecraft.world.entity.ai.behavior.declarative.Trigger;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;

public class DismountOrSkipMounting {
  public static <E extends LivingEntity> BehaviorControl<E> create(int maxWalkDistToRideTarget, BiPredicate<E, Entity> dontRideIf) {
    return BehaviorBuilder.create((Function<BehaviorBuilder.Instance<E>, ? extends App<BehaviorBuilder.Mu<E>, Trigger<E>>>)(i -> i.group(
          i.registered(MemoryModuleType.RIDE_TARGET))
        .apply(i, rideTarget -> (level, body, timestamp) -> {
            Entity currentVehicle = body.getVehicle();
            Entity targetVehicle = i.tryGet(rideTarget).orElse(null);
            if (currentVehicle == null && targetVehicle == null)
              return false; 
            Entity vehicle = (currentVehicle == null) ? targetVehicle : currentVehicle;
            if (!isVehicleValid(body, vehicle, maxWalkDistToRideTarget) || dontRideIf.test(body, vehicle)) {
              body.stopRiding();
              rideTarget.erase();
              return true;
            } 
            return false;
          })));
  }
  
  private static boolean isVehicleValid(LivingEntity body, Entity vehicle, int maxWalkDistToRideTarget) {
    return (vehicle.isAlive() && 
      vehicle.closerThan(body, (double)maxWalkDistToRideTarget) && 
      vehicle.level() == body.level());
  }
}
