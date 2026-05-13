package net.minecraft.world.level.pathfinder;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.PathNavigationRegion;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public class FlyNodeEvaluator extends WalkNodeEvaluator {
  private final Long2ObjectMap<PathType> pathTypeByPosCache = new Long2ObjectOpenHashMap();
  
  private static final float SMALL_MOB_SIZE = 1.0F;
  
  private static final float SMALL_MOB_INFLATED_START_NODE_BOUNDING_BOX = 1.1F;
  
  private static final int MAX_START_NODE_CANDIDATES = 10;
  
  public void prepare(PathNavigationRegion level, Mob entity) {
    super.prepare(level, entity);
    this.pathTypeByPosCache.clear();
    entity.onPathfindingStart();
  }
  
  public void done() {
    this.mob.onPathfindingDone();
    this.pathTypeByPosCache.clear();
    super.done();
  }
  
  public Node getStart() {
    int startY;
    if (canFloat() && this.mob.isInWater()) {
      startY = this.mob.getBlockY();
      BlockPos.MutableBlockPos reusableBlockPos = new BlockPos.MutableBlockPos(this.mob.getX(), (double)startY, this.mob.getZ());
      BlockState state = this.currentContext.getBlockState(reusableBlockPos);
      while (state.is(Blocks.WATER)) {
        startY++;
        reusableBlockPos.set(this.mob.getX(), (double)startY, this.mob.getZ());
        state = this.currentContext.getBlockState(reusableBlockPos);
      } 
    } else {
      startY = Mth.floor(this.mob.getY() + 0.5D);
    } 
    BlockPos startPos = BlockPos.containing(this.mob.getX(), (double)startY, this.mob.getZ());
    if (!canStartAt(startPos))
      for (BlockPos testedPosition : iteratePathfindingStartNodeCandidatePositions(this.mob)) {
        if (canStartAt(testedPosition))
          return getStartNode(testedPosition); 
      }  
    return getStartNode(startPos);
  }
  
  protected boolean canStartAt(BlockPos pos) {
    PathType blockPathType = getCachedPathType(pos.getX(), pos.getY(), pos.getZ());
    return (this.mob.getPathfindingMalus(blockPathType) >= 0.0F);
  }
  
  public Target getTarget(double x, double y, double z) {
    return getTargetNodeAt(x, y, z);
  }
  
  public int getNeighbors(Node[] neighbors, Node pos) {
    int count = 0;
    Node south = findAcceptedNode(pos.x, pos.y, pos.z + 1);
    if (isOpen(south))
      neighbors[count++] = south; 
    Node west = findAcceptedNode(pos.x - 1, pos.y, pos.z);
    if (isOpen(west))
      neighbors[count++] = west; 
    Node east = findAcceptedNode(pos.x + 1, pos.y, pos.z);
    if (isOpen(east))
      neighbors[count++] = east; 
    Node north = findAcceptedNode(pos.x, pos.y, pos.z - 1);
    if (isOpen(north))
      neighbors[count++] = north; 
    Node up = findAcceptedNode(pos.x, pos.y + 1, pos.z);
    if (isOpen(up))
      neighbors[count++] = up; 
    Node down = findAcceptedNode(pos.x, pos.y - 1, pos.z);
    if (isOpen(down))
      neighbors[count++] = down; 
    Node southUp = findAcceptedNode(pos.x, pos.y + 1, pos.z + 1);
    if (isOpen(southUp) && hasMalus(south) && hasMalus(up))
      neighbors[count++] = southUp; 
    Node westUp = findAcceptedNode(pos.x - 1, pos.y + 1, pos.z);
    if (isOpen(westUp) && hasMalus(west) && hasMalus(up))
      neighbors[count++] = westUp; 
    Node eastUp = findAcceptedNode(pos.x + 1, pos.y + 1, pos.z);
    if (isOpen(eastUp) && hasMalus(east) && hasMalus(up))
      neighbors[count++] = eastUp; 
    Node northUp = findAcceptedNode(pos.x, pos.y + 1, pos.z - 1);
    if (isOpen(northUp) && hasMalus(north) && hasMalus(up))
      neighbors[count++] = northUp; 
    Node southDown = findAcceptedNode(pos.x, pos.y - 1, pos.z + 1);
    if (isOpen(southDown) && hasMalus(south) && hasMalus(down))
      neighbors[count++] = southDown; 
    Node westDown = findAcceptedNode(pos.x - 1, pos.y - 1, pos.z);
    if (isOpen(westDown) && hasMalus(west) && hasMalus(down))
      neighbors[count++] = westDown; 
    Node eastDown = findAcceptedNode(pos.x + 1, pos.y - 1, pos.z);
    if (isOpen(eastDown) && hasMalus(east) && hasMalus(down))
      neighbors[count++] = eastDown; 
    Node northDown = findAcceptedNode(pos.x, pos.y - 1, pos.z - 1);
    if (isOpen(northDown) && hasMalus(north) && hasMalus(down))
      neighbors[count++] = northDown; 
    Node northEast = findAcceptedNode(pos.x + 1, pos.y, pos.z - 1);
    if (isOpen(northEast) && hasMalus(north) && hasMalus(east))
      neighbors[count++] = northEast; 
    Node southEast = findAcceptedNode(pos.x + 1, pos.y, pos.z + 1);
    if (isOpen(southEast) && hasMalus(south) && hasMalus(east))
      neighbors[count++] = southEast; 
    Node northWest = findAcceptedNode(pos.x - 1, pos.y, pos.z - 1);
    if (isOpen(northWest) && hasMalus(north) && hasMalus(west))
      neighbors[count++] = northWest; 
    Node southWest = findAcceptedNode(pos.x - 1, pos.y, pos.z + 1);
    if (isOpen(southWest) && hasMalus(south) && hasMalus(west))
      neighbors[count++] = southWest; 
    Node northEastUp = findAcceptedNode(pos.x + 1, pos.y + 1, pos.z - 1);
    if (isOpen(northEastUp) && hasMalus(northEast) && hasMalus(north) && hasMalus(east) && hasMalus(up) && hasMalus(northUp) && hasMalus(eastUp))
      neighbors[count++] = northEastUp; 
    Node southEastUp = findAcceptedNode(pos.x + 1, pos.y + 1, pos.z + 1);
    if (isOpen(southEastUp) && hasMalus(southEast) && hasMalus(south) && hasMalus(east) && hasMalus(up) && hasMalus(southUp) && hasMalus(eastUp))
      neighbors[count++] = southEastUp; 
    Node northWestUp = findAcceptedNode(pos.x - 1, pos.y + 1, pos.z - 1);
    if (isOpen(northWestUp) && hasMalus(northWest) && hasMalus(north) && hasMalus(west) && hasMalus(up) && hasMalus(northUp) && hasMalus(westUp))
      neighbors[count++] = northWestUp; 
    Node southWestUp = findAcceptedNode(pos.x - 1, pos.y + 1, pos.z + 1);
    if (isOpen(southWestUp) && hasMalus(southWest) && hasMalus(south) && hasMalus(west) && hasMalus(up) && hasMalus(southUp) && hasMalus(westUp))
      neighbors[count++] = southWestUp; 
    Node northEastDown = findAcceptedNode(pos.x + 1, pos.y - 1, pos.z - 1);
    if (isOpen(northEastDown) && hasMalus(northEast) && hasMalus(north) && hasMalus(east) && hasMalus(down) && hasMalus(northDown) && hasMalus(eastDown))
      neighbors[count++] = northEastDown; 
    Node southEastDown = findAcceptedNode(pos.x + 1, pos.y - 1, pos.z + 1);
    if (isOpen(southEastDown) && hasMalus(southEast) && hasMalus(south) && hasMalus(east) && hasMalus(down) && hasMalus(southDown) && hasMalus(eastDown))
      neighbors[count++] = southEastDown; 
    Node northWestDown = findAcceptedNode(pos.x - 1, pos.y - 1, pos.z - 1);
    if (isOpen(northWestDown) && hasMalus(northWest) && hasMalus(north) && hasMalus(west) && hasMalus(down) && hasMalus(northDown) && hasMalus(westDown))
      neighbors[count++] = northWestDown; 
    Node southWestDown = findAcceptedNode(pos.x - 1, pos.y - 1, pos.z + 1);
    if (isOpen(southWestDown) && hasMalus(southWest) && hasMalus(south) && hasMalus(west) && hasMalus(down) && hasMalus(southDown) && hasMalus(westDown))
      neighbors[count++] = southWestDown; 
    return count;
  }
  
  private boolean hasMalus(Node node) {
    return (node != null && node.costMalus >= 0.0F);
  }
  
  private boolean isOpen(Node node) {
    return (node != null && !node.closed);
  }
  
  protected Node findAcceptedNode(int x, int y, int z) {
    Node best = null;
    PathType pathType = getCachedPathType(x, y, z);
    float pathCost = this.mob.getPathfindingMalus(pathType);
    if (pathCost >= 0.0F) {
      best = getNode(x, y, z);
      best.type = pathType;
      best.costMalus = Math.max(best.costMalus, pathCost);
      if (pathType == PathType.WALKABLE)
        best.costMalus++; 
    } 
    return best;
  }
  
  protected PathType getCachedPathType(int x, int y, int z) {
    return (PathType)this.pathTypeByPosCache.computeIfAbsent(BlockPos.asLong(x, y, z), key -> getPathTypeOfMob(this.currentContext, x, y, z, this.mob));
  }
  
  public PathType getPathType(PathfindingContext context, int x, int y, int z) {
    PathType blockPathType = context.getPathTypeFromState(x, y, z);
    if (blockPathType == PathType.OPEN && y >= context.level().getMinY() + 1) {
      BlockPos belowPos = new BlockPos(x, y - 1, z);
      PathType belowType = context.getPathTypeFromState(belowPos.getX(), belowPos.getY(), belowPos.getZ());
      if (belowType == PathType.FIRE || belowType == PathType.LAVA) {
        blockPathType = PathType.FIRE;
      } else if (belowType == PathType.DAMAGING) {
        blockPathType = PathType.DAMAGING;
      } else if (belowType == PathType.COCOA) {
        blockPathType = PathType.COCOA;
      } else if (belowType == PathType.FENCE) {
        if (!belowPos.equals(context.mobPosition()))
          blockPathType = PathType.FENCE; 
      } else {
        blockPathType = (belowType == PathType.WALKABLE || belowType == PathType.OPEN || belowType == PathType.WATER) ? PathType.OPEN : PathType.WALKABLE;
      } 
    } 
    if (blockPathType == PathType.WALKABLE || blockPathType == PathType.OPEN)
      blockPathType = checkNeighbourBlocks(context, x, y, z, blockPathType); 
    return blockPathType;
  }
  
  private Iterable<BlockPos> iteratePathfindingStartNodeCandidatePositions(Mob mob) {
    AABB boundingBox = mob.getBoundingBox();
    boolean isSmallMob = (boundingBox.getSize() < 1.0D);
    if (!isSmallMob)
      return List.of(
          BlockPos.containing(boundingBox.minX, (double)mob.getBlockY(), boundingBox.minZ), 
          BlockPos.containing(boundingBox.minX, (double)mob.getBlockY(), boundingBox.maxZ), 
          BlockPos.containing(boundingBox.maxX, (double)mob.getBlockY(), boundingBox.minZ), 
          BlockPos.containing(boundingBox.maxX, (double)mob.getBlockY(), boundingBox.maxZ)); 
    double zPadding = Math.max(0.0D, 1.100000023841858D - boundingBox.getZsize());
    double xPadding = Math.max(0.0D, 1.100000023841858D - boundingBox.getXsize());
    double yPadding = Math.max(0.0D, 1.100000023841858D - boundingBox.getYsize());
    AABB inflatedBoundingBox = boundingBox.inflate(xPadding, yPadding, zPadding);
    return BlockPos.randomBetweenClosed(mob.getRandom(), 10, 
        Mth.floor(inflatedBoundingBox.minX), Mth.floor(inflatedBoundingBox.minY), Mth.floor(inflatedBoundingBox.minZ), 
        Mth.floor(inflatedBoundingBox.maxX), Mth.floor(inflatedBoundingBox.maxY), Mth.floor(inflatedBoundingBox.maxZ));
  }
}
