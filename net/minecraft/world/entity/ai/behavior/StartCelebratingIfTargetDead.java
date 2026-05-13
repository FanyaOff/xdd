package net.minecraft.world.entity.ai.behavior;

import com.mojang.datafixers.kinds.App;
import java.util.function.BiPredicate;
import java.util.function.Function;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.behavior.declarative.BehaviorBuilder;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryAccessor;
import net.minecraft.world.entity.ai.behavior.declarative.Trigger;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.level.gamerules.GameRules;

public class StartCelebratingIfTargetDead {
  public static BehaviorControl<LivingEntity> create(int celebrateDuration, BiPredicate<LivingEntity, LivingEntity> dancePredicate) {
    return BehaviorBuilder.create((Function<BehaviorBuilder.Instance<LivingEntity>, ? extends App<BehaviorBuilder.Mu<LivingEntity>, Trigger<LivingEntity>>>)(i -> i.group(
          i.present(MemoryModuleType.ATTACK_TARGET), 
          i.registered(MemoryModuleType.ANGRY_AT), 
          i.absent(MemoryModuleType.CELEBRATE_LOCATION), 
          i.registered(MemoryModuleType.DANCING))
        .apply(i, (attackTarget, angryAt, celebrateAt, dancing) -> (level, body, timestamp) -> {
            LivingEntity target = (LivingEntity)i.get(attackTarget);
            if (!target.isDeadOrDying())
              return false; 
            if (dancePredicate.test(body, target))
              dancing.setWithExpiry(Boolean.valueOf(true), (long)celebrateDuration); 
            celebrateAt.setWithExpiry(target.blockPosition(), (long)celebrateDuration);
            if (!target.is(EntityTypes.PLAYER) || level.getGameRules().get(GameRules.FORGIVE_DEAD_PLAYERS)) {
              attackTarget.erase();
              angryAt.erase();
            } 
            return true;
          })));
  }
}
