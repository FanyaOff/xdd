package net.minecraft.world.level;

import com.google.common.collect.Iterables;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public interface CollisionGetter extends BlockGetter {
  default boolean isUnobstructed(Entity source, VoxelShape shape) {
    return true;
  }
  
  default boolean isUnobstructed(BlockState state, BlockPos pos, CollisionContext context) {
    VoxelShape shape = state.getCollisionShape(this, pos, context);
    return (shape.isEmpty() || isUnobstructed(null, shape.move(pos)));
  }
  
  default boolean isUnobstructed(Entity ignore) {
    return isUnobstructed(ignore, Shapes.create(ignore.getBoundingBox()));
  }
  
  default boolean noCollision(AABB aabb) {
    return noCollision(null, aabb);
  }
  
  default boolean noCollision(Entity source) {
    return noCollision(source, source.getBoundingBox());
  }
  
  default boolean noCollision(Entity entity, AABB aabb) {
    return noCollision(entity, aabb, false);
  }
  
  default boolean noCollision(Entity entity, AABB aabb, boolean alwaysCollideWithFluids) {
    return (noBlockCollision(entity, aabb, alwaysCollideWithFluids) && noEntityCollision(entity, aabb) && noBorderCollision(entity, aabb));
  }
  
  default boolean noBlockCollision(Entity entity, AABB aabb) {
    return noBlockCollision(entity, aabb, false);
  }
  
  default boolean noBlockCollision(Entity entity, AABB aabb, boolean alwaysCollideWithFluids) {
    Iterable<VoxelShape> blockCollisions = alwaysCollideWithFluids ? getBlockAndLiquidCollisions(entity, aabb) : getBlockCollisions(entity, aabb);
    for (VoxelShape blockCollision : blockCollisions) {
      if (!blockCollision.isEmpty())
        return false; 
    } 
    return true;
  }
  
  default boolean noEntityCollision(Entity entity, AABB aabb) {
    return getEntityCollisions(entity, aabb).isEmpty();
  }
  
  default boolean noBorderCollision(Entity entity, AABB aabb) {
    if (entity != null) {
      VoxelShape borderShape = borderCollision(entity, aabb);
      return (borderShape == null || !Shapes.joinIsNotEmpty(borderShape, Shapes.create(aabb), BooleanOp.AND));
    } 
    return true;
  }
  
  default Iterable<VoxelShape> getCollisions(Entity source, AABB box) {
    List<VoxelShape> entityCollisions = getEntityCollisions(source, box);
    Iterable<VoxelShape> blockCollisions = getBlockCollisions(source, box);
    return entityCollisions.isEmpty() ? blockCollisions : Iterables.concat(entityCollisions, blockCollisions);
  }
  
  default Iterable<VoxelShape> getPreMoveCollisions(Entity source, AABB box, Vec3 oldPos) {
    List<VoxelShape> entityCollisions = getEntityCollisions(source, box);
    Iterable<VoxelShape> blockCollisions = getBlockCollisionsFromContext(CollisionContext.withPosition(source, oldPos.y), box);
    return entityCollisions.isEmpty() ? blockCollisions : Iterables.concat(entityCollisions, blockCollisions);
  }
  
  default Iterable<VoxelShape> getBlockCollisions(Entity source, AABB box) {
    return getBlockCollisionsFromContext((source == null) ? CollisionContext.empty() : CollisionContext.of(source), box);
  }
  
  default Iterable<VoxelShape> getBlockAndLiquidCollisions(Entity source, AABB box) {
    return getBlockCollisionsFromContext((source == null) ? CollisionContext.emptyWithFluidCollisions() : CollisionContext.of(source, true), box);
  }
  
  default Iterable<VoxelShape> getBlockCollisionsFromContext(CollisionContext source, AABB box) {
    return () -> new BlockCollisions(this, source, box, false, (p, shape) -> shape);
  }
  
  private VoxelShape borderCollision(Entity source, AABB box) {
    WorldBorder worldBorder = getWorldBorder();
    return worldBorder.isInsideCloseToBorder(source, box) ? worldBorder.getCollisionShape() : null;
  }
  
  default BlockHitResult clipIncludingBorder(ClipContext c) {
    BlockHitResult hitResult = clip(c);
    WorldBorder worldBorder = getWorldBorder();
    if (worldBorder.isWithinBounds(c.getFrom()) && !worldBorder.isWithinBounds(hitResult.getLocation())) {
      Vec3 delta = hitResult.getLocation().subtract(c.getFrom());
      Direction deltaDirection = Direction.getApproximateNearest(delta.x, delta.y, delta.z);
      Vec3 hit = worldBorder.clampVec3ToBound(hitResult.getLocation());
      return new BlockHitResult(hit, deltaDirection, BlockPos.containing(hit), false, true);
    } 
    return hitResult;
  }
  
  default boolean collidesWithSuffocatingBlock(Entity source, AABB box) {
    BlockCollisions<VoxelShape> blockCollisions = new BlockCollisions<>(this, source, box, true, (p, shape) -> shape);
    while (blockCollisions.hasNext()) {
      if (!((VoxelShape)blockCollisions.next()).isEmpty())
        return true; 
    } 
    return false;
  }
  
  default Optional<BlockPos> findSupportingBlock(Entity source, AABB box) {
    BlockPos mainSupport = null;
    double mainSupportDistance = Double.MAX_VALUE;
    BlockCollisions<BlockPos> blockCollisions = new BlockCollisions<>(this, source, box, false, (pos, shape) -> pos);
    while (blockCollisions.hasNext()) {
      BlockPos pos = (BlockPos)blockCollisions.next();
      double distance = pos.distToCenterSqr(source.position());
      if (distance < mainSupportDistance || (distance == mainSupportDistance && (mainSupport == null || mainSupport.compareTo(pos) < 0))) {
        mainSupport = pos.immutable();
        mainSupportDistance = distance;
      } 
    } 
    return Optional.ofNullable(mainSupport);
  }
  
  default Optional<Vec3> findFreePosition(Entity source, VoxelShape allowedCenters, Vec3 preferredCenter, double sizeX, double sizeY, double sizeZ) {
    if (allowedCenters.isEmpty())
      return Optional.empty(); 
    AABB searchArea = allowedCenters.bounds().inflate(sizeX, sizeY, sizeZ);
    VoxelShape expandedCollisions = StreamSupport.stream(getBlockCollisions(source, searchArea).spliterator(), false)
      .filter(shape -> (getWorldBorder() == null || getWorldBorder().isWithinBounds(shape.bounds())))
      .flatMap(shape -> shape.toAabbs().stream())
      
      .map(aabb -> aabb.inflate(sizeX / 2.0D, sizeY / 2.0D, sizeZ / 2.0D))
      .map(Shapes::create).reduce(Shapes.empty(), Shapes::or);
    VoxelShape freeSpots = Shapes.join(allowedCenters, expandedCollisions, BooleanOp.ONLY_FIRST);
    return freeSpots.closestPointTo(preferredCenter);
  }
  
  WorldBorder getWorldBorder();
  
  BlockGetter getChunkForCollisions(int paramInt1, int paramInt2);
  
  List<VoxelShape> getEntityCollisions(Entity paramEntity, AABB paramAABB);
}
