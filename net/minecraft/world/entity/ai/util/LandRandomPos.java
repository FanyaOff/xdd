package net.minecraft.world.entity.ai.util;

import java.util.Objects;
import java.util.function.ToDoubleFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.phys.Vec3;

public class LandRandomPos {
  public static Vec3 getPos(PathfinderMob mob, int horizontalDist, int verticalDist) {
    Objects.requireNonNull(mob);
    return getPos(mob, horizontalDist, verticalDist, mob::getWalkTargetValue);
  }
  
  public static Vec3 getPos(PathfinderMob mob, int horizontalDist, int verticalDist, ToDoubleFunction<BlockPos> positionWeight) {
    boolean restrict = GoalUtils.mobRestricted(mob, (double)horizontalDist);
    return RandomPos.generateRandomPos(() -> {
          BlockPos direction = RandomPos.generateRandomDirection(mob.getRandom(), horizontalDist, verticalDist);
          BlockPos pos = generateRandomPosTowardDirection(mob, (double)horizontalDist, restrict, direction);
          if (pos == null)
            return null; 
          return movePosUpOutOfSolid(mob, pos);
        }, positionWeight);
  }
  
  public static Vec3 getPosTowards(PathfinderMob mob, int horizontalDist, int verticalDist, Vec3 towardsPos) {
    Vec3 dir = towardsPos.subtract(mob.getX(), mob.getY(), mob.getZ());
    boolean restrict = GoalUtils.mobRestricted(mob, (double)horizontalDist);
    return getPosInDirection(mob, 0.0D, (double)horizontalDist, verticalDist, dir, restrict);
  }
  
  public static Vec3 getPosAway(PathfinderMob mob, int horizontalDist, int verticalDist, Vec3 avoidPos) {
    return getPosAway(mob, 0.0D, (double)horizontalDist, verticalDist, avoidPos);
  }
  
  public static Vec3 getPosAway(PathfinderMob mob, double minHorizontalDist, double maxHorizontalDist, int verticalDist, Vec3 avoidPos) {
    Vec3 dirAway = mob.position().subtract(avoidPos);
    if (dirAway.length() == 0.0D)
      dirAway = new Vec3(mob.getRandom().nextDouble() - 0.5D, 0.0D, mob.getRandom().nextDouble() - 0.5D); 
    boolean restrict = GoalUtils.mobRestricted(mob, maxHorizontalDist);
    return getPosInDirection(mob, minHorizontalDist, maxHorizontalDist, verticalDist, dirAway, restrict);
  }
  
  private static Vec3 getPosInDirection(PathfinderMob mob, double minHorizontalDist, double maxHorizontalDist, int verticalDist, Vec3 dir, boolean restrict) {
    return RandomPos.generateRandomPos(mob, () -> {
          BlockPos direction = RandomPos.generateRandomDirectionWithinRadians(mob.getRandom(), minHorizontalDist, maxHorizontalDist, verticalDist, 0, dir.x, dir.z, 1.5707963705062866D);
          if (direction == null)
            return null; 
          BlockPos pos = generateRandomPosTowardDirection(mob, maxHorizontalDist, restrict, direction);
          if (pos == null)
            return null; 
          return movePosUpOutOfSolid(mob, pos);
        });
  }
  
  public static BlockPos movePosUpOutOfSolid(PathfinderMob mob, BlockPos pos) {
    pos = RandomPos.moveUpOutOfSolid(pos, mob.level().getMaxY(), blockPos -> GoalUtils.isSolid(mob, blockPos));
    if (GoalUtils.isWater(mob, pos) || GoalUtils.hasMalus(mob, pos))
      return null; 
    return pos;
  }
  
  public static BlockPos generateRandomPosTowardDirection(PathfinderMob mob, double horizontalDist, boolean restrict, BlockPos direction) {
    BlockPos pos = RandomPos.generateRandomPosTowardDirection(mob, horizontalDist, mob.getRandom(), direction);
    if (GoalUtils.isOutsideLimits(pos, mob) || GoalUtils.isRestricted(restrict, mob, pos) || GoalUtils.isNotStable(mob.getNavigation(), pos))
      return null; 
    return pos;
  }
}
