package net.minecraft.world.entity.monster.piglin;

import com.mojang.datafixers.kinds.App;
import java.util.function.Function;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.BehaviorControl;
import net.minecraft.world.entity.ai.behavior.declarative.BehaviorBuilder;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryAccessor;
import net.minecraft.world.entity.ai.behavior.declarative.Trigger;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;

public class StopHoldingItemIfNoLongerAdmiring {
  public static BehaviorControl<Piglin> create() {
    return BehaviorBuilder.create((Function<BehaviorBuilder.Instance<Piglin>, ? extends App<BehaviorBuilder.Mu<Piglin>, Trigger<Piglin>>>)(i -> i.group(
          i.absent(MemoryModuleType.ADMIRING_ITEM))
        .apply(i, admiring -> (level, body, timestamp) -> {
            if (body.getOffhandItem().isEmpty() || body.getOffhandItem().has(DataComponents.BLOCKS_ATTACKS))
              return false; 
            PiglinAi.stopHoldingOffHandItem(level, body, true);
            return true;
          })));
  }
}
