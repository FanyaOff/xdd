package net.minecraft.world.entity.ai.behavior;

import com.mojang.datafixers.kinds.App;
import java.util.function.Function;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.declarative.BehaviorBuilder;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryAccessor;
import net.minecraft.world.entity.ai.behavior.declarative.Trigger;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerData;
import net.minecraft.world.entity.npc.villager.VillagerProfession;

public class ResetProfession {
  public static BehaviorControl<Villager> create() {
    return BehaviorBuilder.create((Function<BehaviorBuilder.Instance<Villager>, ? extends App<BehaviorBuilder.Mu<Villager>, Trigger<Villager>>>)(i -> i.group(
          i.absent(MemoryModuleType.JOB_SITE))
        .apply(i, jobSite -> (level, body, timestamp) -> {
            VillagerData bodyData = body.getVillagerData();
            boolean canBeFired = (!bodyData.profession().is(VillagerProfession.NONE) && !bodyData.profession().is(VillagerProfession.NITWIT));
            if (canBeFired && 
              body.getVillagerXp() == 0 && 
              bodyData.level() <= 1) {
              body.setVillagerData(body.getVillagerData().withProfession(level.registryAccess(), VillagerProfession.NONE));
              body.refreshBrain(level);
              return true;
            } 
            return false;
          })));
  }
}
