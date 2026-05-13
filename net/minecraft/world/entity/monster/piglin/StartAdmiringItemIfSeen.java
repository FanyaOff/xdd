package net.minecraft.world.entity.monster.piglin;

import com.mojang.datafixers.kinds.App;
import java.util.function.Function;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.behavior.BehaviorControl;
import net.minecraft.world.entity.ai.behavior.declarative.BehaviorBuilder;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryAccessor;
import net.minecraft.world.entity.ai.behavior.declarative.Trigger;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.item.ItemEntity;

public class StartAdmiringItemIfSeen {
  public static BehaviorControl<LivingEntity> create(int admireDuration) {
    return BehaviorBuilder.create((Function<BehaviorBuilder.Instance<LivingEntity>, ? extends App<BehaviorBuilder.Mu<LivingEntity>, Trigger<LivingEntity>>>)(i -> i.group(
          i.present(MemoryModuleType.NEAREST_VISIBLE_WANTED_ITEM), 
          i.absent(MemoryModuleType.ADMIRING_ITEM), 
          i.absent(MemoryModuleType.ADMIRING_DISABLED), 
          i.absent(MemoryModuleType.DISABLE_WALK_TO_ADMIRE_ITEM))
        .apply(i, (nearestItem, admiring, admiringDisabled, walkDisabled) -> (level, body, timestamp) -> {
            ItemEntity itemEntity = (ItemEntity)i.get(nearestItem);
            if (!PiglinAi.isLovedItem(itemEntity.getItem()))
              return false; 
            admiring.setWithExpiry(Boolean.valueOf(true), (long)admireDuration);
            return true;
          })));
  }
}
