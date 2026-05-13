package net.minecraft.world.level.pathfinder;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.PathNavigationRegion;

public class AmphibiousNodeEvaluator extends WalkNodeEvaluator {
  private final boolean prefersShallowSwimming;
  
  private float oldWalkableCost;
  
  private float oldWaterBorderCost;
  
  public AmphibiousNodeEvaluator(boolean prefersShallowSwimming) {
    this.prefersShallowSwimming = prefersShallowSwimming;
  }
  
  public void prepare(PathNavigationRegion level, Mob entity) {
    super.prepare(level, entity);
    entity.setPathfindingMalus(PathType.WATER, 0.0F);
    this.oldWalkableCost = entity.getPathfindingMalus(PathType.WALKABLE);
    entity.setPathfindingMalus(PathType.WALKABLE, 6.0F);
    this.oldWaterBorderCost = entity.getPathfindingMalus(PathType.WATER_BORDER);
    entity.setPathfindingMalus(PathType.WATER_BORDER, 4.0F);
  }
  
  public void done() {
    this.mob.setPathfindingMalus(PathType.WALKABLE, this.oldWalkableCost);
    this.mob.setPathfindingMalus(PathType.WATER_BORDER, this.oldWaterBorderCost);
    super.done();
  }
  
  public Node getStart() {
    if (!this.mob.isInWater())
      return super.getStart(); 
    return getStartNode(new BlockPos(Mth.floor((this.mob.getBoundingBox()).minX), Mth.floor((this.mob.getBoundingBox()).minY + 0.5D), Mth.floor((this.mob.getBoundingBox()).minZ)));
  }
  
  public Target getTarget(double x, double y, double z) {
    return getTargetNodeAt(x, y + 0.5D, z);
  }
  
  public int getNeighbors(Node[] neighbors, Node pos) {
    int jumpSize;
    int numValidNeighbors = super.getNeighbors(neighbors, pos);
    PathType blockPathTypeAbove = getCachedPathType(pos.x, pos.y + 1, pos.z);
    PathType blockPathTypeCurrent = getCachedPathType(pos.x, pos.y, pos.z);
    if (this.mob.getPathfindingMalus(blockPathTypeAbove) >= 0.0F && blockPathTypeCurrent != PathType.STICKY_HONEY) {
      jumpSize = Mth.floor(Math.max(1.0F, this.mob.maxUpStep()));
    } else {
      jumpSize = 0;
    } 
    double posHeight = getFloorLevel(new BlockPos(pos.x, pos.y, pos.z));
    Node upNode = findAcceptedNode(pos.x, pos.y + 1, pos.z, Math.max(0, jumpSize - 1), posHeight, Direction.UP, blockPathTypeCurrent);
    Node downNode = findAcceptedNode(pos.x, pos.y - 1, pos.z, jumpSize, posHeight, Direction.DOWN, blockPathTypeCurrent);
    if (isVerticalNeighborValid(upNode, pos))
      neighbors[numValidNeighbors++] = upNode; 
    if (isVerticalNeighborValid(downNode, pos) && blockPathTypeCurrent != PathType.TRAPDOOR)
      neighbors[numValidNeighbors++] = downNode; 
    for (int i = 0; i < numValidNeighbors; i++) {
      Node neighbor = neighbors[i];
      if (neighbor.type == PathType.WATER && this.prefersShallowSwimming && neighbor.y < this.mob.level().getSeaLevel() - 10)
        neighbor.costMalus++; 
    } 
    return numValidNeighbors;
  }
  
  private boolean isVerticalNeighborValid(Node verticalNode, Node pos) {
    return (isNeighborValid(verticalNode, pos) && verticalNode.type == PathType.WATER);
  }
  
  protected boolean isAmphibious() {
    return true;
  }
  
  public PathType getPathType(PathfindingContext context, int x, int y, int z) {
    PathType blockPathType = context.getPathTypeFromState(x, y, z);
    if (blockPathType == PathType.WATER) {
      BlockPos.MutableBlockPos reusablePos = new BlockPos.MutableBlockPos();
      for (Direction direction : Direction.values()) {
        reusablePos.set(x, y, z).move(direction);
        PathType pathType = context.getPathTypeFromState(reusablePos.getX(), reusablePos.getY(), reusablePos.getZ());
        if (pathType == PathType.BLOCKED)
          return PathType.WATER_BORDER; 
      } 
      return PathType.WATER;
    } 
    return super.getPathType(context, x, y, z);
  }
}
