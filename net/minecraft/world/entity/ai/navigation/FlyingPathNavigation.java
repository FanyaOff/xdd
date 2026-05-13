package net.minecraft.world.entity.ai.navigation;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.FlyNodeEvaluator;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.phys.Vec3;

public class FlyingPathNavigation extends PathNavigation {
  public FlyingPathNavigation(Mob mob, Level level) {
    super(mob, level);
  }
  
  protected PathFinder createPathFinder(int maxVisitedNodes) {
    this.nodeEvaluator = new FlyNodeEvaluator();
    return new PathFinder(this.nodeEvaluator, maxVisitedNodes);
  }
  
  protected boolean canMoveDirectly(Vec3 startPos, Vec3 stopPos) {
    return isClearForMovementBetween(this.mob, startPos, stopPos, true);
  }
  
  protected boolean canUpdatePath() {
    return ((canFloat() && this.mob.isInLiquid()) || !this.mob.isPassenger());
  }
  
  protected Vec3 getTempMobPos() {
    return this.mob.position();
  }
  
  public Path createPath(Entity target, int reachRange) {
    return createPath(target.blockPosition(), reachRange);
  }
  
  public void tick() {
    this.tick++;
    if (this.hasDelayedRecomputation)
      recomputePath(); 
    if (isDone())
      return; 
    if (canUpdatePath()) {
      followThePath();
    } else if (this.path != null && !this.path.isDone()) {
      Vec3 pos = this.path.getNextEntityPos(this.mob);
      if (this.mob.getBlockX() == Mth.floor(pos.x) && this.mob.getBlockY() == Mth.floor(pos.y) && this.mob.getBlockZ() == Mth.floor(pos.z))
        this.path.advance(); 
    } 
    if (isDone())
      return; 
    Vec3 target = this.path.getNextEntityPos(this.mob);
    this.mob.getMoveControl().setWantedPosition(target.x, target.y, target.z, this.speedModifier);
  }
  
  public boolean isStableDestination(BlockPos pos) {
    return this.level.getBlockState(pos).entityCanStandOn(this.level, pos, this.mob);
  }
  
  public boolean canNavigateGround() {
    return false;
  }
}
