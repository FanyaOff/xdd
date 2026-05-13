package net.minecraft.world.level;

import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;

public interface CommonLevelAccessor extends LevelReader, LevelSimulatedRW, EntityGetter {
  default <T extends net.minecraft.world.level.block.entity.BlockEntity> Optional<T> getBlockEntity(BlockPos pos, BlockEntityType<T> type) {
    return LevelReader.super.getBlockEntity(pos, type);
  }
  
  default List<VoxelShape> getEntityCollisions(Entity source, AABB testArea) {
    return EntityGetter.super.getEntityCollisions(source, testArea);
  }
  
  default boolean isUnobstructed(Entity source, VoxelShape shape) {
    return EntityGetter.super.isUnobstructed(source, shape);
  }
  
  default BlockPos getHeightmapPos(Heightmap.Types type, BlockPos pos) {
    return LevelReader.super.getHeightmapPos(type, pos);
  }
}
