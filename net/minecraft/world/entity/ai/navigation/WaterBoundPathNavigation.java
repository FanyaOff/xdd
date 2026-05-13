package net.minecraft.world.entity.ai.navigation;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.level.pathfinder.SwimNodeEvaluator;
import net.minecraft.world.phys.Vec3;

public class WaterBoundPathNavigation extends PathNavigation {
  private boolean allowBreaching;
  
  public WaterBoundPathNavigation(Mob mob, Level level) {
    super(mob, level);
  }
  
  protected PathFinder createPathFinder(int maxVisitedNodes) {
    this.allowBreaching = this.mob.is(EntityTypes.DOLPHIN);
    this.nodeEvaluator = new SwimNodeEvaluator(this.allowBreaching);
    this.nodeEvaluator.setCanPassDoors(false);
    return new PathFinder(this.nodeEvaluator, maxVisitedNodes);
  }
  
  protected boolean canUpdatePath() {
    return (this.allowBreaching || this.mob.isInLiquid());
  }
  
  protected Vec3 getTempMobPos() {
    return new Vec3(this.mob.getX(), this.mob.getY(0.5D), this.mob.getZ());
  }
  
  protected double getGroundY(Vec3 target) {
    return target.y;
  }
  
  protected boolean canMoveDirectly(Vec3 startPos, Vec3 stopPos) {
    return isClearForMovementBetween(this.mob, startPos, stopPos, false);
  }
  
  public boolean isStableDestination(BlockPos pos) {
    return !this.level.getBlockState(pos).isSolidRender();
  }
  
  public void setCanFloat(boolean canFloat) {}
  
  public boolean canNavigateGround() {
    return false;
  }
  
  public float getMaxVerticalDistanceToWaypoint() {
    return 0.5F;
  }
}
