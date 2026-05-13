package net.minecraft.world.entity.boss.enderdragon.phases;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.EndPodiumFeature;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

public class DragonTakeoffPhase extends AbstractDragonPhaseInstance {
  private boolean firstTick;
  
  private Path currentPath;
  
  private Vec3 targetLocation;
  
  public DragonTakeoffPhase(EnderDragon dragon) {
    super(dragon);
  }
  
  public void doServerTick(ServerLevel level) {
    if (this.firstTick || this.currentPath == null) {
      this.firstTick = false;
      findNewTarget();
    } else {
      BlockPos egg = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, EndPodiumFeature.getLocation(this.dragon.getFightOrigin()));
      if (!egg.closerToCenterThan(this.dragon.position(), 10.0D))
        this.dragon.getPhaseManager().setPhase(EnderDragonPhase.HOLDING_PATTERN); 
    } 
  }
  
  public void begin() {
    this.firstTick = true;
    this.currentPath = null;
    this.targetLocation = null;
  }
  
  private void findNewTarget() {
    int currentNodeIndex = this.dragon.findClosestNode();
    Vec3 lookVector = this.dragon.getHeadLookVector(1.0F);
    int targetNodeIndex = this.dragon.findClosestNode(-lookVector.x * 40.0D, 105.0D, -lookVector.z * 40.0D);
    if (this.dragon.getDragonFight() == null || this.dragon.getDragonFight().aliveCrystals() <= 0) {
      targetNodeIndex -= 12;
      targetNodeIndex &= 0x7;
      targetNodeIndex += 12;
    } else {
      targetNodeIndex %= 12;
      if (targetNodeIndex < 0)
        targetNodeIndex += 12; 
    } 
    this.currentPath = this.dragon.findPath(currentNodeIndex, targetNodeIndex, null);
    navigateToNextPathNode();
  }
  
  private void navigateToNextPathNode() {
    if (this.currentPath != null) {
      this.currentPath.advance();
      if (!this.currentPath.isDone()) {
        double yTarget;
        Vec3i current = this.currentPath.getNextNodePos();
        this.currentPath.advance();
        do {
          yTarget = (double)((float)current.getY() + this.dragon.getRandom().nextFloat() * 20.0F);
        } while (yTarget < (double)current.getY());
        this.targetLocation = new Vec3((double)current.getX(), yTarget, (double)current.getZ());
      } 
    } 
  }
  
  public Vec3 getFlyTargetLocation() {
    return this.targetLocation;
  }
  
  public EnderDragonPhase<DragonTakeoffPhase> getPhase() {
    return EnderDragonPhase.TAKEOFF;
  }
}
