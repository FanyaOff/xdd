package net.minecraft.world.entity.ai.util;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.phys.Vec3;

public class DefaultRandomPos {
  public static Vec3 getPos(PathfinderMob mob, int horizontalDist, int verticalDist) {
    boolean restrict = GoalUtils.mobRestricted(mob, (double)horizontalDist);
    return RandomPos.generateRandomPos(mob, () -> {
          BlockPos direction = RandomPos.generateRandomDirection(mob.getRandom(), horizontalDist, verticalDist);
          return generateRandomPosTowardDirection(mob, horizontalDist, restrict, direction);
        });
  }
  
  public static Vec3 getPosTowards(PathfinderMob mob, int horizontalDist, int verticalDist, Vec3 towardsPos, double maxXzRadiansFromDir) {
    Vec3 dir = towardsPos.subtract(mob.getX(), mob.getY(), mob.getZ());
    boolean restrict = GoalUtils.mobRestricted(mob, (double)horizontalDist);
    return RandomPos.generateRandomPos(mob, () -> {
          BlockPos direction = RandomPos.generateRandomDirectionWithinRadians(mob.getRandom(), 0.0D, (double)horizontalDist, verticalDist, 0, dir.x, dir.z, maxXzRadiansFromDir);
          if (direction == null)
            return null; 
          return generateRandomPosTowardDirection(mob, horizontalDist, restrict, direction);
        });
  }
  
  public static Vec3 getPosAway(PathfinderMob mob, int horizontalDist, int verticalDist, Vec3 avoidPos) {
    Vec3 dirAway = mob.position().subtract(avoidPos);
    boolean restrict = GoalUtils.mobRestricted(mob, (double)horizontalDist);
    return RandomPos.generateRandomPos(mob, () -> {
          BlockPos direction = RandomPos.generateRandomDirectionWithinRadians(mob.getRandom(), 0.0D, (double)horizontalDist, verticalDist, 0, dirAway.x, dirAway.z, 1.5707963705062866D);
          if (direction == null)
            return null; 
          return generateRandomPosTowardDirection(mob, horizontalDist, restrict, direction);
        });
  }
  
  private static BlockPos generateRandomPosTowardDirection(PathfinderMob mob, int horizontalDist, boolean restrict, BlockPos direction) {
    BlockPos pos = RandomPos.generateRandomPosTowardDirection(mob, (double)horizontalDist, mob.getRandom(), direction);
    if (GoalUtils.isOutsideLimits(pos, mob) || GoalUtils.isRestricted(restrict, mob, pos) || GoalUtils.isNotStable(mob.getNavigation(), pos) || GoalUtils.hasMalus(mob, pos))
      return null; 
    return pos;
  }
}
