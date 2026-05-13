package net.minecraft.world.level.levelgen.feature;

import com.mojang.serialization.Codec;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

public class CoralClawFeature extends CoralFeature {
  public CoralClawFeature(Codec<NoneFeatureConfiguration> codec) {
    super(codec);
  }
  
  protected boolean placeFeature(LevelAccessor level, RandomSource random, BlockPos origin, BlockState state) {
    if (!placeCoralBlock(level, random, origin, state))
      return false; 
    Direction clawDirection = Direction.Plane.HORIZONTAL.getRandomDirection(random);
    int nBranches = random.nextInt(2) + 2;
    List<Direction> possibleDirections = Util.toShuffledList(Stream.of(clawDirection, clawDirection.getClockWise(), clawDirection.getCounterClockWise()), random);
    List<Direction> branchDirections = possibleDirections.subList(0, nBranches);
    for (Direction branchDirection : branchDirections) {
      int inwayLenth;
      Direction segmentDirection;
      BlockPos.MutableBlockPos mutPos = origin.mutable();
      int sidewayLength = random.nextInt(2) + 1;
      mutPos.move(branchDirection);
      if (branchDirection == clawDirection) {
        segmentDirection = clawDirection;
        inwayLenth = random.nextInt(3) + 2;
      } else {
        mutPos.move(Direction.UP);
        Direction[] segmentPossibleDirections = { branchDirection, Direction.UP };
        segmentDirection = Util.<Direction>getRandom(segmentPossibleDirections, random);
        inwayLenth = random.nextInt(3) + 3;
      } 
      for (int j = 0; j < sidewayLength && 
        placeCoralBlock(level, random, mutPos, state); j++)
        mutPos.move(segmentDirection); 
      mutPos.move(segmentDirection.getOpposite());
      mutPos.move(Direction.UP);
      for (int i = 0; i < inwayLenth; i++) {
        mutPos.move(clawDirection);
        if (!placeCoralBlock(level, random, mutPos, state))
          break; 
        if (random.nextFloat() < 0.25F)
          mutPos.move(Direction.UP); 
      } 
    } 
    return true;
  }
}
