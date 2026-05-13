package net.minecraft.world.entity.ai.behavior;

import com.mojang.datafixers.kinds.App;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.behavior.declarative.BehaviorBuilder;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryAccessor;
import net.minecraft.world.entity.ai.behavior.declarative.Trigger;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.level.gamerules.GameRules;

public class StopBeingAngryIfTargetDead {
  public static BehaviorControl<LivingEntity> create() {
    return BehaviorBuilder.create((Function<BehaviorBuilder.Instance<LivingEntity>, ? extends App<BehaviorBuilder.Mu<LivingEntity>, Trigger<LivingEntity>>>)(i -> i.group(
          i.present(MemoryModuleType.ANGRY_AT))
        .apply(i, angryAt -> (level, body, timestamp) -> {
            Optional.<Entity>ofNullable(level.getEntity((UUID)i.get(angryAt)))
              .map(entity -> {
                  LivingEntity livingEntity = (LivingEntity)entity;
                  return (entity instanceof LivingEntity) ? livingEntity : null;
                }).filter(LivingEntity::isDeadOrDying)
              .filter(angerTarget -> (!angerTarget.is(EntityTypes.PLAYER) || level.getGameRules().get(GameRules.FORGIVE_DEAD_PLAYERS)))
              .ifPresent(angerTarget -> angryAt.erase());
            return true;
          })));
  }
}
