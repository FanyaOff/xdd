package net.minecraft.advancements.predicates.entity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public interface EntitySubPredicate {
  public static final EntitySubPredicate ALWAYS_TRUE = (paramEntity, paramServerLevel, paramVec3) -> true;
  
  default EntitySubPredicate and(EntitySubPredicate other) {
    return (entity, level, position) -> (matches(entity, level, position) && other.matches(entity, level, position));
  }
  
  boolean matches(Entity paramEntity, ServerLevel paramServerLevel, Vec3 paramVec3);
}
