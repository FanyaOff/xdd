package net.minecraft.util;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public class SpawnUtil {
  public static <T extends net.minecraft.world.entity.Mob> Optional<T> trySpawnMob(EntityType<T> entityType, EntitySpawnReason spawnReason, ServerLevel level, BlockPos start, int spawnAttempts, int spawnRangeXZ, int spawnRangeY, Strategy strategy, boolean checkCollisions) {
    BlockPos.MutableBlockPos searchPos = start.mutable();
    RandomSource random = level.getRandom();
    for (int i = 0; i < spawnAttempts; i++) {
      int dx = Mth.randomBetweenInclusive(random, -spawnRangeXZ, spawnRangeXZ);
      int dz = Mth.randomBetweenInclusive(random, -spawnRangeXZ, spawnRangeXZ);
      searchPos.setWithOffset(start, dx, spawnRangeY, dz);
      if (level.getWorldBorder().isWithinBounds(searchPos) && moveToPossibleSpawnPosition(level, spawnRangeY, searchPos, strategy))
        if (!checkCollisions || level.noCollision(entityType.getSpawnAABB((double)searchPos.getX() + 0.5D, (double)searchPos.getY(), (double)searchPos.getZ() + 0.5D))) {
          T mob = entityType.create(level, null, searchPos, spawnReason, false, false);
          if (mob != null) {
            if (mob.checkSpawnRules(level, spawnReason) && mob.checkSpawnObstruction(level)) {
              level.addFreshEntityWithPassengers((Entity)mob);
              mob.playAmbientSound();
              return Optional.of(mob);
            } 
            mob.discard();
          } 
        }  
    } 
    return Optional.empty();
  }
  
  public static interface Strategy {
    @Deprecated
    public static final Strategy LEGACY_IRON_GOLEM = (level, pos, blockState, abovePos, aboveState) -> {
        if (blockState.is(Blocks.COBWEB) || 
          blockState.is(Blocks.CACTUS) || 
          blockState.is(Blocks.GLASS_PANE) || 
          blockState.getBlock() instanceof net.minecraft.world.level.block.StainedGlassPaneBlock || 
          blockState.getBlock() instanceof net.minecraft.world.level.block.StainedGlassBlock || 
          blockState.getBlock() instanceof net.minecraft.world.level.block.LeavesBlock || 
          blockState.is(Blocks.CONDUIT) || 
          blockState.is(Blocks.ICE) || 
          blockState.is(Blocks.TNT) || 
          blockState.is(Blocks.GLOWSTONE) || 
          blockState.is(Blocks.BEACON) || 
          blockState.is(Blocks.SEA_LANTERN) || 
          blockState.is(Blocks.FROSTED_ICE) || 
          blockState.is(Blocks.TINTED_GLASS) || 
          blockState.is(Blocks.GLASS))
          return false; 
        return ((aboveState.isAir() || aboveState.liquid()) && (blockState.isSolid() || blockState.is(Blocks.POWDER_SNOW)));
      };
    
    public static final Strategy ON_TOP_OF_COLLIDER = (level, pos, blockState, abovePos, aboveState) -> (aboveState.getCollisionShape(level, abovePos).isEmpty() && Block.isFaceFull(blockState.getCollisionShape(level, pos), Direction.UP));
    
    public static final Strategy ON_TOP_OF_COLLIDER_NO_LEAVES = (level, pos, blockState, abovePos, aboveState) -> (aboveState.getCollisionShape(level, abovePos).isEmpty() && !blockState.is(BlockTags.LEAVES) && Block.isFaceFull(blockState.getCollisionShape(level, pos), Direction.UP));
    
    boolean canSpawnOn(ServerLevel param1ServerLevel, BlockPos param1BlockPos1, BlockState param1BlockState1, BlockPos param1BlockPos2, BlockState param1BlockState2);
  }
  
  private static boolean moveToPossibleSpawnPosition(ServerLevel level, int spawnRangeY, BlockPos.MutableBlockPos searchPos, Strategy strategy) {
    BlockPos.MutableBlockPos abovePos = new BlockPos.MutableBlockPos().set(searchPos);
    BlockState aboveState = level.getBlockState(abovePos);
    for (int y = spawnRangeY; y >= -spawnRangeY; y--) {
      searchPos.move(Direction.DOWN);
      abovePos.setWithOffset(searchPos, Direction.UP);
      BlockState currentState = level.getBlockState(searchPos);
      if (strategy.canSpawnOn(level, searchPos, currentState, abovePos, aboveState)) {
        searchPos.move(Direction.UP);
        return true;
      } 
      aboveState = currentState;
    } 
    return false;
  }
}
