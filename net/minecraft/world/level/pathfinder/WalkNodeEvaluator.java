package net.minecraft.world.level.pathfinder;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2BooleanMap;
import it.unimi.dsi.fastutil.objects.Object2BooleanOpenHashMap;
import java.util.EnumSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.PathNavigationRegion;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

public class WalkNodeEvaluator extends NodeEvaluator {
  public static final double SPACE_BETWEEN_WALL_POSTS = 0.5D;
  
  private static final double DEFAULT_MOB_JUMP_HEIGHT = 1.125D;
  
  private final Long2ObjectMap<PathType> pathTypesByPosCacheByMob = new Long2ObjectOpenHashMap();
  
  private final Object2BooleanMap<AABB> collisionCache = new Object2BooleanOpenHashMap();
  
  private final Node[] reusableNeighbors = new Node[Direction.Plane.HORIZONTAL.length()];
  
  public void prepare(PathNavigationRegion level, Mob entity) {
    super.prepare(level, entity);
    entity.onPathfindingStart();
  }
  
  public void done() {
    this.mob.onPathfindingDone();
    this.pathTypesByPosCacheByMob.clear();
    this.collisionCache.clear();
    super.done();
  }
  
  public Node getStart() {
    BlockPos.MutableBlockPos reusablePos = new BlockPos.MutableBlockPos();
    int startY = this.mob.getBlockY();
    BlockState blockState = this.currentContext.getBlockState(reusablePos.set(this.mob.getX(), (double)startY, this.mob.getZ()));
    if (this.mob.canStandOnFluid(blockState.getFluidState())) {
      while (this.mob.canStandOnFluid(blockState.getFluidState())) {
        startY++;
        blockState = this.currentContext.getBlockState(reusablePos.set(this.mob.getX(), (double)startY, this.mob.getZ()));
      } 
      startY--;
    } else if (canFloat() && this.mob.isInWater()) {
      while (blockState.is(Blocks.WATER) || blockState.getFluidState() == Fluids.WATER.getSource(false)) {
        startY++;
        blockState = this.currentContext.getBlockState(reusablePos.set(this.mob.getX(), (double)startY, this.mob.getZ()));
      } 
      startY--;
    } else if (this.mob.onGround()) {
      startY = Mth.floor(this.mob.getY() + 0.5D);
    } else {
      reusablePos.set(this.mob.getX(), this.mob.getY() + 1.0D, this.mob.getZ());
      while (reusablePos.getY() > this.currentContext.level().getMinY()) {
        startY = reusablePos.getY();
        reusablePos.setY(reusablePos.getY() - 1);
        BlockState belowBlockState = this.currentContext.getBlockState(reusablePos);
        if (!belowBlockState.isAir() && !belowBlockState.isPathfindable(PathComputationType.LAND))
          break; 
      } 
    } 
    BlockPos startPos = this.mob.blockPosition();
    if (!canStartAt(reusablePos.set(startPos.getX(), startY, startPos.getZ()))) {
      AABB mobBB = this.mob.getBoundingBox();
      if (canStartAt(reusablePos.set(mobBB.minX, (double)startY, mobBB.minZ)) || 
        canStartAt(reusablePos.set(mobBB.minX, (double)startY, mobBB.maxZ)) || 
        canStartAt(reusablePos.set(mobBB.maxX, (double)startY, mobBB.minZ)) || 
        canStartAt(reusablePos.set(mobBB.maxX, (double)startY, mobBB.maxZ)))
        return getStartNode(reusablePos); 
    } 
    return getStartNode(new BlockPos(startPos.getX(), startY, startPos.getZ()));
  }
  
  protected Node getStartNode(BlockPos pos) {
    Node node = getNode(pos);
    node.type = getCachedPathType(node.x, node.y, node.z);
    node.costMalus = this.mob.getPathfindingMalus(node.type);
    return node;
  }
  
  protected boolean canStartAt(BlockPos pos) {
    PathType blockPathType = getCachedPathType(pos.getX(), pos.getY(), pos.getZ());
    return (blockPathType != PathType.OPEN && this.mob.getPathfindingMalus(blockPathType) >= 0.0F);
  }
  
  public Target getTarget(double x, double y, double z) {
    return getTargetNodeAt(x, y, z);
  }
  
  public int getNeighbors(Node[] neighbors, Node pos) {
    int p = 0;
    int jumpSize = 0;
    PathType blockPathTypeAbove = getCachedPathType(pos.x, pos.y + 1, pos.z);
    PathType blockPathTypeCurrent = getCachedPathType(pos.x, pos.y, pos.z);
    if (this.mob.getPathfindingMalus(blockPathTypeAbove) >= 0.0F && blockPathTypeCurrent != PathType.STICKY_HONEY)
      jumpSize = Mth.floor(Math.max(1.0F, this.mob.maxUpStep())); 
    double posHeight = getFloorLevel(new BlockPos(pos.x, pos.y, pos.z));
    for (Direction direction : (Iterable<Direction>)Direction.Plane.HORIZONTAL) {
      Node node = findAcceptedNode(pos.x + direction.getStepX(), pos.y, pos.z + direction.getStepZ(), jumpSize, posHeight, direction, blockPathTypeCurrent);
      this.reusableNeighbors[direction.get2DDataValue()] = node;
      if (isNeighborValid(node, pos))
        neighbors[p++] = node; 
    } 
    for (Direction direction : (Iterable<Direction>)Direction.Plane.HORIZONTAL) {
      Direction secondDirection = direction.getClockWise();
      if (isDiagonalValid(pos, this.reusableNeighbors[direction.get2DDataValue()], this.reusableNeighbors[secondDirection.get2DDataValue()])) {
        Node diagonalNode = findAcceptedNode(pos.x + direction.getStepX() + secondDirection.getStepX(), pos.y, pos.z + direction.getStepZ() + secondDirection.getStepZ(), jumpSize, posHeight, direction, blockPathTypeCurrent);
        if (isDiagonalValid(diagonalNode))
          neighbors[p++] = diagonalNode; 
      } 
    } 
    return p;
  }
  
  protected boolean isNeighborValid(Node neighbor, Node current) {
    return (neighbor != null && !neighbor.closed && (neighbor.costMalus >= 0.0F || current.costMalus < 0.0F));
  }
  
  protected boolean isDiagonalValid(Node pos, Node ew, Node ns) {
    if (ns == null || ew == null || ns.y > pos.y || ew.y > pos.y)
      return false; 
    if (ew.type == PathType.WALKABLE_DOOR || ns.type == PathType.WALKABLE_DOOR)
      return false; 
    if (this.mob.getBbWidth() > 1.0F && (ew.costMalus > 0.0F || ns.costMalus > 0.0F))
      return false; 
    boolean canPassBetweenPosts = (ns.type == PathType.FENCE && ew.type == PathType.FENCE && (double)this.mob.getBbWidth() < 0.5D);
    return ((ns.y < pos.y || ns.costMalus >= 0.0F || canPassBetweenPosts) && (ew.y < pos.y || ew.costMalus >= 0.0F || canPassBetweenPosts));
  }
  
  protected boolean isDiagonalValid(Node diagonal) {
    if (diagonal == null || diagonal.closed)
      return false; 
    if (diagonal.type == PathType.WALKABLE_DOOR)
      return false; 
    return (diagonal.costMalus >= 0.0F);
  }
  
  private static boolean doesBlockHavePartialCollision(PathType type) {
    return (type == PathType.FENCE || type == PathType.DOOR_WOOD_CLOSED || type == PathType.DOOR_IRON_CLOSED);
  }
  
  private boolean canReachWithoutCollision(Node posTo) {
    AABB bb = this.mob.getBoundingBox();
    Vec3 delta = new Vec3((double)posTo.x - 
        this.mob.getX() + bb.getXsize() / 2.0D, (double)posTo.y - 
        this.mob.getY() + bb.getYsize() / 2.0D, (double)posTo.z - 
        this.mob.getZ() + bb.getZsize() / 2.0D);
    int steps = Mth.ceil(delta.length() / bb.getSize());
    delta = delta.scale((double)(1.0F / (float)steps));
    for (int i = 1; i <= steps; i++) {
      bb = bb.move(delta);
      if (hasCollisions(bb))
        return false; 
    } 
    return true;
  }
  
  protected double getFloorLevel(BlockPos pos) {
    BlockGetter level = this.currentContext.level();
    if ((canFloat() || isAmphibious()) && level.getFluidState(pos).is(FluidTags.WATER))
      return (double)pos.getY() + 0.5D; 
    return getFloorLevel(level, pos);
  }
  
  public static double getFloorLevel(BlockGetter level, BlockPos pos) {
    BlockPos target = pos.below();
    VoxelShape shape = level.getBlockState(target).getCollisionShape(level, target);
    return (double)target.getY() + (shape.isEmpty() ? 0.0D : shape.max(Direction.Axis.Y));
  }
  
  protected boolean isAmphibious() {
    return false;
  }
  
  protected Node findAcceptedNode(int x, int y, int z, int jumpSize, double nodeHeight, Direction travelDirection, PathType blockPathTypeCurrent) {
    Node best = null;
    BlockPos.MutableBlockPos reusablePos = new BlockPos.MutableBlockPos();
    double maxYTarget = getFloorLevel(reusablePos.set(x, y, z));
    if (maxYTarget - nodeHeight > getMobJumpHeight())
      return null; 
    PathType pathType = getCachedPathType(x, y, z);
    float pathCost = this.mob.getPathfindingMalus(pathType);
    if (pathCost >= 0.0F)
      best = getNodeAndUpdateCostToMax(x, y, z, pathType, pathCost); 
    if (doesBlockHavePartialCollision(blockPathTypeCurrent) && best != null && best.costMalus >= 0.0F && !canReachWithoutCollision(best))
      best = null; 
    if (pathType == PathType.WALKABLE || (isAmphibious() && pathType == PathType.WATER))
      return best; 
    if ((best == null || best.costMalus < 0.0F) && jumpSize > 0 && (pathType != PathType.FENCE || canWalkOverFences()) && pathType != PathType.UNPASSABLE_RAIL && pathType != PathType.TRAPDOOR && pathType != PathType.POWDER_SNOW) {
      best = tryJumpOn(x, y, z, jumpSize, nodeHeight, travelDirection, blockPathTypeCurrent, reusablePos);
    } else if (!isAmphibious() && pathType == PathType.WATER && !canFloat()) {
      best = tryFindFirstNonWaterBelow(x, y, z, best);
    } else if (pathType == PathType.OPEN) {
      best = tryFindFirstGroundNodeBelow(x, y, z);
    } else if (doesBlockHavePartialCollision(pathType) && best == null) {
      best = getClosedNode(x, y, z, pathType);
    } 
    return best;
  }
  
  private double getMobJumpHeight() {
    return Math.max(1.125D, (double)this.mob.maxUpStep());
  }
  
  private Node getNodeAndUpdateCostToMax(int x, int y, int z, PathType pathType, float cost) {
    Node node = getNode(x, y, z);
    node.type = pathType;
    node.costMalus = Math.max(node.costMalus, cost);
    return node;
  }
  
  private Node getBlockedNode(int x, int y, int z) {
    Node node = getNode(x, y, z);
    node.type = PathType.BLOCKED;
    node.costMalus = -1.0F;
    return node;
  }
  
  private Node getClosedNode(int x, int y, int z, PathType pathType) {
    Node node = getNode(x, y, z);
    node.closed = true;
    node.type = pathType;
    node.costMalus = pathType.getMalus();
    return node;
  }
  
  private Node tryJumpOn(int x, int y, int z, int jumpSize, double nodeHeight, Direction travelDirection, PathType blockPathTypeCurrent, BlockPos.MutableBlockPos reusablePos) {
    Node nodeAbove = findAcceptedNode(x, y + 1, z, jumpSize - 1, nodeHeight, travelDirection, blockPathTypeCurrent);
    if (nodeAbove == null)
      return null; 
    if (this.mob.getBbWidth() >= 1.0F)
      return nodeAbove; 
    if (nodeAbove.type != PathType.OPEN && nodeAbove.type != PathType.WALKABLE)
      return nodeAbove; 
    double centerX = (double)(x - travelDirection.getStepX()) + 0.5D;
    double centerZ = (double)(z - travelDirection.getStepZ()) + 0.5D;
    double halfWidth = (double)this.mob.getBbWidth() / 2.0D;
    AABB grow = new AABB(centerX - halfWidth, 
        
        getFloorLevel(reusablePos.set(centerX, (double)(y + 1), centerZ)) + 0.001D, centerZ - halfWidth, centerX + halfWidth, 

        
        (double)this.mob.getBbHeight() + getFloorLevel(reusablePos.set((double)nodeAbove.x, (double)nodeAbove.y, (double)nodeAbove.z)) - 0.002D, centerZ + halfWidth);
    return hasCollisions(grow) ? null : nodeAbove;
  }
  
  private Node tryFindFirstNonWaterBelow(int x, int y, int z, Node best) {
    for (; --y > this.mob.level().getMinY(); y--) {
      PathType pathTypeLocal = getCachedPathType(x, y, z);
      if (pathTypeLocal == PathType.WATER) {
        best = getNodeAndUpdateCostToMax(x, y, z, pathTypeLocal, this.mob.getPathfindingMalus(pathTypeLocal));
      } else {
        return best;
      } 
    } 
    return best;
  }
  
  private Node tryFindFirstGroundNodeBelow(int x, int y, int z) {
    for (int currentY = y - 1; currentY >= this.mob.level().getMinY(); currentY--) {
      if (y - currentY > this.mob.getMaxFallDistance())
        return getBlockedNode(x, currentY, z); 
      PathType pathType = getCachedPathType(x, currentY, z);
      float pathCost = this.mob.getPathfindingMalus(pathType);
      if (pathType != PathType.OPEN) {
        if (pathCost >= 0.0F)
          return getNodeAndUpdateCostToMax(x, currentY, z, pathType, pathCost); 
        return getBlockedNode(x, currentY, z);
      } 
    } 
    return getBlockedNode(x, y, z);
  }
  
  private boolean hasCollisions(AABB aabb) {
    return this.collisionCache.computeIfAbsent(aabb, bb -> !this.currentContext.level().noCollision(this.mob, aabb));
  }
  
  protected PathType getCachedPathType(int x, int y, int z) {
    return (PathType)this.pathTypesByPosCacheByMob.computeIfAbsent(BlockPos.asLong(x, y, z), k -> getPathTypeOfMob(this.currentContext, x, y, z, this.mob));
  }
  
  public PathType getPathTypeOfMob(PathfindingContext context, int x, int y, int z, Mob mob) {
    Set<PathType> blockTypes = getPathTypeWithinMobBB(context, x, y, z);
    if (blockTypes.size() == 1)
      return blockTypes.iterator().next(); 
    if (blockTypes.contains(PathType.FENCE))
      return PathType.FENCE; 
    if (blockTypes.contains(PathType.UNPASSABLE_RAIL))
      return PathType.UNPASSABLE_RAIL; 
    PathType highestMalusPathTypeWithinBB = PathType.BLOCKED;
    float highestMalusWithinBB = mob.getPathfindingMalus(highestMalusPathTypeWithinBB);
    for (PathType pathType : blockTypes) {
      float malusForPathType = mob.getPathfindingMalus(pathType);
      if (malusForPathType < 0.0F)
        return pathType; 
      if (malusForPathType >= highestMalusWithinBB) {
        highestMalusWithinBB = malusForPathType;
        highestMalusPathTypeWithinBB = pathType;
      } 
    } 
    PathType currentNodePathType = getPathType(context, x, y, z);
    boolean isLargeMob = (this.entityWidth > 1);
    if (isLargeMob) {
      boolean isCurrentNodeCheaper = (mob.getPathfindingMalus(currentNodePathType) < highestMalusWithinBB);
      boolean capMalusDueToCheapNode = (isCurrentNodeCheaper && mob.getPathfindingMalus(PathType.BIG_MOBS_CLOSE_TO_DANGER) < highestMalusWithinBB);
      if (capMalusDueToCheapNode)
        return PathType.BIG_MOBS_CLOSE_TO_DANGER; 
      return highestMalusPathTypeWithinBB;
    } 
    if (currentNodePathType == PathType.OPEN && highestMalusPathTypeWithinBB != PathType.OPEN && highestMalusWithinBB == 0.0F)
      return PathType.OPEN; 
    return highestMalusPathTypeWithinBB;
  }
  
  public Set<PathType> getPathTypeWithinMobBB(PathfindingContext context, int x, int y, int z) {
    EnumSet<PathType> blockTypes = EnumSet.noneOf(PathType.class);
    for (int dx = 0; dx < this.entityWidth; dx++) {
      for (int dy = 0; dy < this.entityHeight; dy++) {
        for (int dz = 0; dz < this.entityDepth; dz++) {
          int xx = dx + x;
          int yy = dy + y;
          int zz = dz + z;
          PathType blockType = getPathType(context, xx, yy, zz);
          BlockPos mobPosition = this.mob.blockPosition();
          boolean canPassDoors = canPassDoors();
          if (blockType == PathType.DOOR_WOOD_CLOSED && canOpenDoors() && canPassDoors)
            blockType = PathType.WALKABLE_DOOR; 
          if (blockType == PathType.DOOR_OPEN && !canPassDoors)
            blockType = PathType.BLOCKED; 
          if (blockType == PathType.RAIL && getPathType(context, mobPosition.getX(), mobPosition.getY(), mobPosition.getZ()) != PathType.RAIL && getPathType(context, mobPosition.getX(), mobPosition.getY() - 1, mobPosition.getZ()) != PathType.RAIL)
            blockType = PathType.UNPASSABLE_RAIL; 
          blockTypes.add(blockType);
        } 
      } 
    } 
    return blockTypes;
  }
  
  public PathType getPathType(PathfindingContext context, int x, int y, int z) {
    return getPathTypeStatic(context, new BlockPos.MutableBlockPos(x, y, z));
  }
  
  public static PathType getPathTypeStatic(Mob mob, BlockPos pos) {
    return getPathTypeStatic(new PathfindingContext(mob.level(), mob), pos.mutable());
  }
  
  public static PathType getPathTypeStatic(PathfindingContext context, BlockPos.MutableBlockPos pos) {
    int x = pos.getX();
    int y = pos.getY();
    int z = pos.getZ();
    PathType blockPathType = context.getPathTypeFromState(x, y, z);
    if (blockPathType != PathType.OPEN || y < context.level().getMinY() + 1)
      return blockPathType; 
    switch (context.getPathTypeFromState(x, y - 1, z)) {
      case OPEN:
      case WATER:
      case LAVA:
      case WALKABLE:
      
      case FIRE:
      
      case DAMAGING:
      
      case STICKY_HONEY:
      
      case POWDER_SNOW:
      
      case DAMAGE_CAUTIOUS:
      
      case TRAPDOOR:
      
      default:
        break;
    } 
    return 








      
      checkNeighbourBlocks(context, x, y, z, PathType.WALKABLE);
  }
  
  public static PathType checkNeighbourBlocks(PathfindingContext context, int x, int y, int z, PathType blockPathType) {
    for (int dx = -1; dx <= 1; dx++) {
      for (int dy = -1; dy <= 1; dy++) {
        for (int dz = -1; dz <= 1; dz++) {
          if (dx != 0 || dz != 0) {
            PathType pathType = context.getPathTypeFromState(x + dx, y + dy, z + dz);
            if (pathType == PathType.DAMAGING)
              return PathType.DAMAGING_IN_NEIGHBOR; 
            if (pathType == PathType.FIRE || pathType == PathType.LAVA)
              return PathType.FIRE_IN_NEIGHBOR; 
            if (pathType == PathType.WATER)
              return PathType.WATER_BORDER; 
            if (pathType == PathType.DAMAGE_CAUTIOUS)
              return PathType.DAMAGE_CAUTIOUS; 
          } 
        } 
      } 
    } 
    return blockPathType;
  }
  
  protected static PathType getPathTypeFromState(BlockGetter level, BlockPos pos) {
    BlockState blockState = level.getBlockState(pos);
    Block block = blockState.getBlock();
    if (blockState.isAir())
      return PathType.OPEN; 
    if (blockState.is(BlockTags.TRAPDOORS) || blockState.is(Blocks.LILY_PAD) || blockState.is(Blocks.BIG_DRIPLEAF))
      return PathType.TRAPDOOR; 
    if (blockState.is(Blocks.POWDER_SNOW))
      return PathType.POWDER_SNOW; 
    if (blockState.is(Blocks.CACTUS) || blockState.is(Blocks.SWEET_BERRY_BUSH))
      return PathType.DAMAGING; 
    if (blockState.is(Blocks.HONEY_BLOCK))
      return PathType.STICKY_HONEY; 
    if (blockState.is(Blocks.COCOA))
      return PathType.COCOA; 
    if (blockState.is(Blocks.WITHER_ROSE) || blockState.is(BlockTags.SPELEOTHEMS))
      return PathType.DAMAGE_CAUTIOUS; 
    FluidState fluidState = blockState.getFluidState();
    if (fluidState.is(FluidTags.LAVA))
      return PathType.LAVA; 
    if (isBurningBlock(blockState))
      return PathType.FIRE; 
    if (block instanceof DoorBlock) {
      DoorBlock door = (DoorBlock)block;
      if ((Boolean)blockState.getValue(DoorBlock.OPEN))
        return PathType.DOOR_OPEN; 
      return door.type().canOpenByHand() ? PathType.DOOR_WOOD_CLOSED : PathType.DOOR_IRON_CLOSED;
    } 
    if (block instanceof net.minecraft.world.level.block.BaseRailBlock)
      return PathType.RAIL; 
    if (block instanceof net.minecraft.world.level.block.LeavesBlock)
      return PathType.LEAVES; 
    if (blockState.is(BlockTags.FENCES) || blockState.is(BlockTags.WALLS) || (block instanceof FenceGateBlock && !((Boolean)blockState.getValue(FenceGateBlock.OPEN))))
      return PathType.FENCE; 
    if (!blockState.isPathfindable(PathComputationType.LAND))
      return PathType.BLOCKED; 
    if (fluidState.is(FluidTags.WATER))
      return PathType.WATER; 
    return PathType.OPEN;
  }
}
