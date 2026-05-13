package net.minecraft.world.level.block;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

public interface ChangeOverTimeBlock<T extends Enum<T>> {
  public static final int SCAN_DISTANCE = 4;
  
  default void changeOverTime(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
    float eachBlockOncePerDayChance = 0.05688889F;
    if (random.nextFloat() < 0.05688889F)
      getNextState(state, level, pos, random).ifPresent(weatheredState -> level.setBlockAndUpdate(pos, weatheredState)); 
  }
  
  default Optional<BlockState> getNextState(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
    int ownAge = getAge().ordinal();
    int sameAgeCount = 0;
    int olderCount = 0;
    for (BlockPos blockPos : BlockPos.withinManhattan(pos, 4, 4, 4)) {
      int manhattanDistance = blockPos.distManhattan(pos);
      if (manhattanDistance > 4)
        break; 
      if (blockPos.equals(pos))
        continue; 
      Block block = level.getBlockState(blockPos).getBlock();
      if (block instanceof ChangeOverTimeBlock) {
        ChangeOverTimeBlock<?> neighborBlock = (ChangeOverTimeBlock)block;
        Enum<?> neighborAge = neighborBlock.getAge();
        if (getAge().getClass() != neighborAge.getClass())
          continue; 
        int foundAge = neighborAge.ordinal();
        if (foundAge < ownAge)
          return Optional.empty(); 
        if (foundAge > ownAge) {
          olderCount++;
          continue;
        } 
        sameAgeCount++;
      } 
    } 
    float chance = (float)(olderCount + 1) / (float)(olderCount + sameAgeCount + 1);
    float actualChance = chance * chance * getChanceModifier();
    if (random.nextFloat() < actualChance)
      return getNext(state); 
    return Optional.empty();
  }
  
  Optional<BlockState> getNext(BlockState paramBlockState);
  
  float getChanceModifier();
  
  T getAge();
}
