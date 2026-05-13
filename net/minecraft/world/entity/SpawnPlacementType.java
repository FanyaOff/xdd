package net.minecraft.world.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;

public interface SpawnPlacementType {
  boolean isSpawnPositionOk(LevelReader paramLevelReader, BlockPos paramBlockPos, EntityType<?> paramEntityType);
  
  default BlockPos adjustSpawnPosition(LevelReader level, BlockPos candidate) {
    return candidate;
  }
}
