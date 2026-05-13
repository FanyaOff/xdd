package net.minecraft.world.entity.monster.piglin;

import com.mojang.datafixers.kinds.App;
import java.util.function.Function;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.behavior.BehaviorControl;
import net.minecraft.world.entity.ai.behavior.declarative.BehaviorBuilder;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryAccessor;
import net.minecraft.world.entity.ai.behavior.declarative.Trigger;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;

public class RememberIfHoglinWasKilled {
  public static BehaviorControl<LivingEntity> create() {
    return BehaviorBuilder.create((Function<BehaviorBuilder.Instance<LivingEntity>, ? extends App<BehaviorBuilder.Mu<LivingEntity>, Trigger<LivingEntity>>>)(i -> i.group(
          i.present(MemoryModuleType.ATTACK_TARGET), 
          i.registered(MemoryModuleType.HUNTED_RECENTLY))
        .apply(i, (attackTarget, huntedRecently) -> (level, body, timestamp) -> {
            LivingEntity target = (LivingEntity)i.get(attackTarget);
            if (target.is(EntityTypes.HOGLIN) && target.isDeadOrDying())
              huntedRecently.setWithExpiry(Boolean.valueOf(true), (long)PiglinAi.TIME_BETWEEN_HUNTS.sample(body.level().getRandom())); 
            return true;
          })));
  }
}
