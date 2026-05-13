package net.minecraft.world.entity.ai.behavior;

import com.mojang.datafixers.kinds.App;
import java.util.function.Function;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.behavior.declarative.BehaviorBuilder;
import net.minecraft.world.entity.ai.behavior.declarative.Trigger;
import net.minecraft.world.entity.raid.Raid;
import net.minecraft.world.entity.schedule.Activity;

public class SetRaidStatus {
  public static BehaviorControl<LivingEntity> create() {
    return BehaviorBuilder.create((Function<BehaviorBuilder.Instance<LivingEntity>, ? extends App<BehaviorBuilder.Mu<LivingEntity>, Trigger<LivingEntity>>>)(i -> i.point((level, body, timestamp) -> {
            if (level.getRandom().nextInt(20) != 0)
              return false; 
            Brain<?> brain = body.getBrain();
            Raid nearbyRaid = level.getRaidAt(body.blockPosition());
            if (nearbyRaid != null)
              if (!nearbyRaid.hasFirstWaveSpawned() || nearbyRaid.isBetweenWaves()) {
                brain.setDefaultActivity(Activity.PRE_RAID);
                brain.setActiveActivityIfPossible(Activity.PRE_RAID);
              } else {
                brain.setDefaultActivity(Activity.RAID);
                brain.setActiveActivityIfPossible(Activity.RAID);
              }  
            return true;
          })));
  }
}
