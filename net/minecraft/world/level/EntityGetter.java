package net.minecraft.world.level;

import com.google.common.collect.ImmutableList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public interface EntityGetter {
  List<Entity> getEntities(Entity paramEntity, AABB paramAABB, Predicate<? super Entity> paramPredicate);
  
  <T extends Entity> List<T> getEntities(EntityTypeTest<Entity, T> paramEntityTypeTest, AABB paramAABB, Predicate<? super T> paramPredicate);
  
  default <T extends Entity> List<T> getEntitiesOfClass(Class<T> baseClass, AABB bb, Predicate<? super T> selector) {
    return getEntities((EntityTypeTest)EntityTypeTest.forClass(baseClass), bb, selector);
  }
  
  List<? extends Player> players();
  
  default List<Entity> getEntities(Entity except, AABB bb) {
    return getEntities(except, bb, EntitySelector.NO_SPECTATORS);
  }
  
  default boolean isUnobstructed(Entity source, VoxelShape shape) {
    if (shape.isEmpty())
      return true; 
    for (Entity entity : getEntities(source, shape.bounds())) {
      if (!entity.isRemoved() && entity.blocksBuilding && (source == null || !entity.isPassengerOfSameVehicle(source)) && 
        Shapes.joinIsNotEmpty(shape, Shapes.create(entity.getBoundingBox()), BooleanOp.AND))
        return false; 
    } 
    return true;
  }
  
  default <T extends Entity> List<T> getEntitiesOfClass(Class<T> baseClass, AABB bb) {
    return getEntitiesOfClass(baseClass, bb, EntitySelector.NO_SPECTATORS);
  }
  
  default List<VoxelShape> getEntityCollisions(Entity source, AABB testArea) {
    if (testArea.getSize() < 1.0E-7D)
      return List.of(); 
    Objects.requireNonNull(source);
    Predicate<Entity> canCollide = (source == null) ? EntitySelector.CAN_BE_COLLIDED_WITH : EntitySelector.NO_SPECTATORS.and(source::canCollideWith);
    List<Entity> collidingEntities = getEntities(source, testArea.inflate(1.0E-7D), canCollide);
    if (collidingEntities.isEmpty())
      return List.of(); 
    ImmutableList.Builder<VoxelShape> shapes = ImmutableList.builderWithExpectedSize(collidingEntities.size());
    for (Entity entity : collidingEntities)
      shapes.add(Shapes.create(entity.getBoundingBox())); 
    return (List<VoxelShape>)shapes.build();
  }
  
  default Player getNearestPlayer(double x, double y, double z, double range, Predicate<Entity> predicate) {
    double best = -1.0D;
    Player result = null;
    for (Player player : players()) {
      if (predicate != null && !predicate.test(player))
        continue; 
      double dist = player.distanceToSqr(x, y, z);
      if ((range < 0.0D || dist < range * range) && (best == -1.0D || dist < best)) {
        best = dist;
        result = player;
      } 
    } 
    return result;
  }
  
  default Player getNearestPlayer(Entity source, double maxDist) {
    return getNearestPlayer(source.getX(), source.getY(), source.getZ(), maxDist, false);
  }
  
  default Player getNearestPlayer(double x, double y, double z, double maxDist, boolean filterOutCreative) {
    Predicate<Entity> predicate = filterOutCreative ? EntitySelector.NO_CREATIVE_OR_SPECTATOR : EntitySelector.NO_SPECTATORS;
    return getNearestPlayer(x, y, z, maxDist, predicate);
  }
  
  default boolean hasNearbyAlivePlayer(double x, double y, double z, double range) {
    for (Player player : players()) {
      if (!EntitySelector.NO_SPECTATORS.test(player) || !EntitySelector.LIVING_ENTITY_STILL_ALIVE.test(player))
        continue; 
      double playerDist = player.distanceToSqr(x, y, z);
      if (range < 0.0D || playerDist < range * range)
        return true; 
    } 
    return false;
  }
  
  default Player getPlayerByUUID(UUID uuid) {
    for (int i = 0; i < players().size(); i++) {
      Player player = players().get(i);
      if (uuid.equals(player.getUUID()))
        return player; 
    } 
    return null;
  }
}
