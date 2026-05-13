package net.minecraft.world.entity.ai.behavior;

import com.mojang.datafixers.kinds.App;
import java.util.function.Function;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.behavior.declarative.BehaviorBuilder;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryAccessor;
import net.minecraft.world.entity.ai.behavior.declarative.Trigger;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;

public class BecomePassiveIfMemoryPresent {
  public static BehaviorControl<LivingEntity> create(MemoryModuleType<?> pacifyingMemory, int pacifyDuration) {
    return BehaviorBuilder.create((Function<BehaviorBuilder.Instance<LivingEntity>, ? extends App<BehaviorBuilder.Mu<LivingEntity>, Trigger<LivingEntity>>>)(i -> i.group(
          i.registered(MemoryModuleType.ATTACK_TARGET), 
          i.absent(MemoryModuleType.PACIFIED), 
          i.present(pacifyingMemory))
        .apply(i, i.point(() -> "[BecomePassive if " + String.valueOf(pacifyingMemory) + " present]", (attackTarget, pacified, pacifying) -> (level, body, timestamp) -> {
              pacified.setWithExpiry(Boolean.valueOf(true), (long)pacifyDuration);
              attackTarget.erase();
              return true;
            }))));
  }
}
