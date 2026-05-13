package net.minecraft.world.level.block;

import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;

public interface BonemealableBlock {
  boolean isValidBonemealTarget(LevelReader paramLevelReader, BlockPos paramBlockPos, BlockState paramBlockState);
  
  boolean isBonemealSuccess(Level paramLevel, RandomSource paramRandomSource, BlockPos paramBlockPos, BlockState paramBlockState);
  
  void performBonemeal(ServerLevel paramServerLevel, RandomSource paramRandomSource, BlockPos paramBlockPos, BlockState paramBlockState);
  
  static boolean hasSpreadableNeighbourPos(LevelReader level, BlockPos pos, BlockState blockToPlace) {
    return getSpreadableNeighbourPos(Direction.Plane.HORIZONTAL.stream().toList(), level, pos, blockToPlace).isPresent();
  }
  
  static Optional<BlockPos> findSpreadableNeighbourPos(Level level, BlockPos pos, BlockState blockToPlace) {
    return getSpreadableNeighbourPos(Direction.Plane.HORIZONTAL.shuffledCopy(level.getRandom()), level, pos, blockToPlace);
  }
  
  private static Optional<BlockPos> getSpreadableNeighbourPos(List<Direction> directions, LevelReader level, BlockPos pos, BlockState blockToPlace) {
    for (Direction direction : directions) {
      BlockPos neighbourPos = pos.relative(direction);
      if (level.isEmptyBlock(neighbourPos) && blockToPlace.canSurvive(level, neighbourPos))
        return Optional.of(neighbourPos); 
    } 
    return Optional.empty();
  }
  
  default BlockPos getParticlePos(BlockPos blockPos) {
    switch (getType().ordinal()) {
      default:
        throw new MatchException(null, null);
      case 0:
      
      case 1:
        break;
    } 
    return 
      
      blockPos;
  }
  
  default Type getType() {
    return Type.GROWER;
  }
  
  public enum Type {
    NEIGHBOR_SPREADER, GROWER;
  }
}
