package net.minecraft.world.entity.ai.behavior;

import com.mojang.datafixers.kinds.App;
import java.util.Optional;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.behavior.declarative.BehaviorBuilder;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryAccessor;
import net.minecraft.world.entity.ai.behavior.declarative.Trigger;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.phys.Vec3;

public class VillageBoundRandomStroll {
  private static final int MAX_XZ_DIST = 10;
  
  private static final int MAX_Y_DIST = 7;
  
  public static OneShot<PathfinderMob> create(float speedModifier) {
    return create(speedModifier, 10, 7);
  }
  
  public static OneShot<PathfinderMob> create(float speedModifier, int maxXyDist, int maxYDist) {
    return BehaviorBuilder.create((Function<BehaviorBuilder.Instance<PathfinderMob>, ? extends App<BehaviorBuilder.Mu<PathfinderMob>, Trigger<PathfinderMob>>>)(i -> i.group(
          i.absent(MemoryModuleType.WALK_TARGET))
        .apply(i, walkTarget -> (level, body, timestamp) -> {
            Vec3 landPos;
            BlockPos bodyPos = body.blockPosition();
            if (level.isVillage(bodyPos)) {
              landPos = LandRandomPos.getPos(body, maxXyDist, maxYDist);
            } else {
              SectionPos sectionPos = SectionPos.of(bodyPos);
              SectionPos optimalSectionPos = BehaviorUtils.findSectionClosestToVillage(level, sectionPos, 2);
              if (optimalSectionPos != sectionPos) {
                landPos = DefaultRandomPos.getPosTowards(body, maxXyDist, maxYDist, Vec3.atBottomCenterOf(optimalSectionPos.center()), 1.5707963705062866D);
              } else {
                landPos = LandRandomPos.getPos(body, maxXyDist, maxYDist);
              } 
            } 
            walkTarget.setOrErase(Optional.<Vec3>ofNullable(landPos).map(pos -> new WalkTarget(pos, speedModifier, 0)));
            return true;
          })));
  }
}
