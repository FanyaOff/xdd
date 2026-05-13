package net.minecraft.world.level.pathfinder;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public class PathfindingContext {
  private final CollisionGetter level;
  
  private final PathTypeCache cache;
  
  private final BlockPos mobPosition;
  
  private final BlockPos.MutableBlockPos mutablePos = new BlockPos.MutableBlockPos();
  
  public PathfindingContext(CollisionGetter level, Mob mob) {
    this.level = level;
    Level level1 = mob.level();
    if (level1 instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level1;
      this.cache = serverLevel.getPathTypeCache();
    } else {
      this.cache = null;
    } 
    this.mobPosition = mob.blockPosition();
  }
  
  public PathType getPathTypeFromState(int x, int y, int z) {
    BlockPos pos = this.mutablePos.set(x, y, z);
    if (this.cache == null)
      return WalkNodeEvaluator.getPathTypeFromState(this.level, pos); 
    return this.cache.getOrCompute(this.level, pos);
  }
  
  public BlockState getBlockState(BlockPos pos) {
    return this.level.getBlockState(pos);
  }
  
  public CollisionGetter level() {
    return this.level;
  }
  
  public BlockPos mobPosition() {
    return this.mobPosition;
  }
}
