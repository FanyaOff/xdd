package net.minecraft.world.level.pathfinder;

import com.google.common.collect.Maps;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.PathNavigationRegion;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;

public class SwimNodeEvaluator extends NodeEvaluator {
  private final boolean allowBreaching;
  
  private final Long2ObjectMap<PathType> pathTypesByPosCache = new Long2ObjectOpenHashMap();
  
  public SwimNodeEvaluator(boolean allowBreaching) {
    this.allowBreaching = allowBreaching;
  }
  
  public void prepare(PathNavigationRegion level, Mob entity) {
    super.prepare(level, entity);
    this.pathTypesByPosCache.clear();
  }
  
  public void done() {
    super.done();
    this.pathTypesByPosCache.clear();
  }
  
  public Node getStart() {
    return getNode(Mth.floor((this.mob.getBoundingBox()).minX), Mth.floor((this.mob.getBoundingBox()).minY + 0.5D), Mth.floor((this.mob.getBoundingBox()).minZ));
  }
  
  public Target getTarget(double x, double y, double z) {
    return getTargetNodeAt(x, y, z);
  }
  
  public int getNeighbors(Node[] neighbors, Node pos) {
    int count = 0;
    Map<Direction, Node> nodes = Maps.newEnumMap(Direction.class);
    for (Direction direction : Direction.values()) {
      Node node = findAcceptedNode(pos.x + direction.getStepX(), pos.y + direction.getStepY(), pos.z + direction.getStepZ());
      nodes.put(direction, node);
      if (isNodeValid(node))
        neighbors[count++] = node; 
    } 
    for (Direction direction : (Iterable<Direction>)Direction.Plane.HORIZONTAL) {
      Direction secondDirection = direction.getClockWise();
      if (hasMalus(nodes.get(direction)) && hasMalus(nodes.get(secondDirection))) {
        Node diagonalNode = findAcceptedNode(pos.x + direction.getStepX() + secondDirection.getStepX(), pos.y, pos.z + direction.getStepZ() + secondDirection.getStepZ());
        if (isNodeValid(diagonalNode))
          neighbors[count++] = diagonalNode; 
      } 
    } 
    return count;
  }
  
  protected boolean isNodeValid(Node node) {
    return (node != null && !node.closed);
  }
  
  private static boolean hasMalus(Node node) {
    return (node != null && node.costMalus >= 0.0F);
  }
  
  protected Node findAcceptedNode(int x, int y, int z) {
    Node best = null;
    PathType pathType = getCachedBlockType(x, y, z);
    if ((this.allowBreaching && pathType == PathType.BREACH) || pathType == PathType.WATER) {
      float pathCost = this.mob.getPathfindingMalus(pathType);
      best = getNode(x, y, z);
      best.type = pathType;
      best.costMalus = Math.max(best.costMalus, pathCost);
      if (pathCost >= 0.0F && this.currentContext.level().getFluidState(new BlockPos(x, y, z)).isEmpty())
        best.costMalus += 8.0F; 
    } 
    return best;
  }
  
  protected PathType getCachedBlockType(int x, int y, int z) {
    return (PathType)this.pathTypesByPosCache.computeIfAbsent(BlockPos.asLong(x, y, z), k -> getPathType(this.currentContext, x, y, z));
  }
  
  public PathType getPathType(PathfindingContext context, int x, int y, int z) {
    return getPathTypeOfMob(context, x, y, z, this.mob);
  }
  
  public PathType getPathTypeOfMob(PathfindingContext context, int x, int y, int z, Mob mob) {
    BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
    for (int xx = x; xx < x + this.entityWidth; xx++) {
      for (int yy = y; yy < y + this.entityHeight; yy++) {
        for (int zz = z; zz < z + this.entityDepth; zz++) {
          BlockState blockState1 = context.getBlockState(pos.set(xx, yy, zz));
          FluidState fluidState = blockState1.getFluidState();
          BlockState belowState = context.getBlockState(pos.below());
          if (fluidState.isEmpty() && belowState.isPathfindable(PathComputationType.WATER) && blockState1.isAir())
            return PathType.BREACH; 
          if (!fluidState.is(FluidTags.WATER))
            return PathType.BLOCKED; 
        } 
      } 
    } 
    BlockState blockState = context.getBlockState(pos);
    if (blockState.isPathfindable(PathComputationType.WATER))
      return PathType.WATER; 
    return PathType.BLOCKED;
  }
}
