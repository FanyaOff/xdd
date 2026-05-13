package net.minecraft.world.entity.ai.goal;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.behavior.BehaviorUtils;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;

public class MoveBackToVillageGoal extends RandomStrollGoal {
  private static final int MAX_XZ_DIST = 10;
  
  private static final int MAX_Y_DIST = 7;
  
  public MoveBackToVillageGoal(PathfinderMob mob, double speedModifier, boolean checkNoActionTime) {
    super(mob, speedModifier, 10, checkNoActionTime);
  }
  
  public boolean canUse() {
    ServerLevel level = (ServerLevel)this.mob.level();
    BlockPos pos = this.mob.blockPosition();
    if (level.isVillage(pos))
      return false; 
    return super.canUse();
  }
  
  protected Vec3 getPosition() {
    ServerLevel level = (ServerLevel)this.mob.level();
    BlockPos pos = this.mob.blockPosition();
    SectionPos sectionPos = SectionPos.of(pos);
    SectionPos optimalSectionPos = BehaviorUtils.findSectionClosestToVillage(level, sectionPos, 2);
    if (optimalSectionPos != sectionPos)
      return DefaultRandomPos.getPosTowards(this.mob, 10, 7, Vec3.atBottomCenterOf(optimalSectionPos.center()), 1.5707963705062866D); 
    return null;
  }
}
