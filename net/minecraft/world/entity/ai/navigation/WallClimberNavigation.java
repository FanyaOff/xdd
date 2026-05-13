package net.minecraft.world.entity.ai.navigation;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Path;

public class WallClimberNavigation extends GroundPathNavigation {
  private BlockPos pathToPosition;
  
  public WallClimberNavigation(Mob mob, Level level) {
    super(mob, level);
  }
  
  public Path createPath(BlockPos pos, int reachRange) {
    this.pathToPosition = pos;
    return super.createPath(pos, reachRange);
  }
  
  public Path createPath(Entity target, int reachRange) {
    this.pathToPosition = target.blockPosition();
    return super.createPath(target, reachRange);
  }
  
  public boolean moveTo(Entity target, double speedModifier) {
    Path newPath = createPath(target, 0);
    if (newPath != null)
      return moveTo(newPath, speedModifier); 
    this.pathToPosition = target.blockPosition();
    this.speedModifier = speedModifier;
    return true;
  }
  
  public void tick() {
    if (isDone()) {
      if (this.pathToPosition != null)
        if (this.pathToPosition.closerToCenterThan(this.mob.position(), (double)this.mob.getBbWidth()) || (this.mob.getY() > (double)this.pathToPosition.getY() && BlockPos.containing((double)this.pathToPosition.getX(), this.mob.getY(), (double)this.pathToPosition.getZ()).closerToCenterThan(this.mob.position(), (double)this.mob.getBbWidth()))) {
          this.pathToPosition = null;
        } else {
          this.mob.getMoveControl().setWantedPosition((double)this.pathToPosition.getX(), (double)this.pathToPosition.getY(), (double)this.pathToPosition.getZ(), this.speedModifier);
        }  
      return;
    } 
    super.tick();
  }
}
