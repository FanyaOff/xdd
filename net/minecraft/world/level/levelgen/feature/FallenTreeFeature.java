package net.minecraft.world.level.levelgen.feature;

import com.mojang.serialization.Codec;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.configurations.FallenTreeConfiguration;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecorator;

public class FallenTreeFeature extends Feature<FallenTreeConfiguration> {
  private static final int STUMP_HEIGHT = 1;
  
  private static final int STUMP_HEIGHT_PLUS_EMPTY_SPACE = 2;
  
  private static final int FALLEN_LOG_MAX_FALL_HEIGHT_TO_GROUND = 5;
  
  private static final int FALLEN_LOG_MAX_GROUND_GAP = 2;
  
  private static final int FALLEN_LOG_MAX_SPACE_FROM_STUMP = 2;
  
  public FallenTreeFeature(Codec<FallenTreeConfiguration> codec) {
    super(codec);
  }
  
  public boolean place(FeaturePlaceContext<FallenTreeConfiguration> context) {
    placeFallenTree(context.config(), context.origin(), context.level(), context.random());
    return true;
  }
  
  private void placeFallenTree(FallenTreeConfiguration config, BlockPos origin, WorldGenLevel level, RandomSource random) {
    placeStump(config, level, random, origin.mutable());
    Direction direction = Direction.Plane.HORIZONTAL.getRandomDirection(random);
    int logLength = config.logLength.sample(random) - 2;
    BlockPos.MutableBlockPos logStartPos = origin.relative(direction, 2 + random.nextInt(2)).mutable();
    setGroundHeightForFallenLogStartPos(level, logStartPos);
    if (canPlaceEntireFallenLog(level, logLength, logStartPos, direction))
      placeFallenLog(config, level, random, logLength, logStartPos, direction); 
  }
  
  private void setGroundHeightForFallenLogStartPos(WorldGenLevel level, BlockPos.MutableBlockPos logStartPos) {
    logStartPos.move(Direction.UP, 1);
    for (int i = 0; i < 6; i++) {
      if (mayPlaceOn(level, logStartPos))
        return; 
      logStartPos.move(Direction.DOWN);
    } 
  }
  
  private void placeStump(FallenTreeConfiguration config, WorldGenLevel level, RandomSource random, BlockPos.MutableBlockPos stumpPos) {
    BlockPos stump = placeLogBlock(config, level, random, stumpPos, Function.identity());
    decorateLogs(level, random, Set.of(stump), config.stumpDecorators);
  }
  
  private boolean canPlaceEntireFallenLog(WorldGenLevel level, int logLength, BlockPos.MutableBlockPos logStartPos, Direction direction) {
    int gapInGround = 0;
    for (int i = 0; i < logLength; i++) {
      if (!TreeFeature.validTreePos(level, logStartPos))
        return false; 
      if (!isOverSolidGround(level, logStartPos)) {
        gapInGround++;
        if (gapInGround > 2)
          return false; 
      } else {
        gapInGround = 0;
      } 
      logStartPos.move(direction);
    } 
    logStartPos.move(direction.getOpposite(), logLength);
    return true;
  }
  
  private void placeFallenLog(FallenTreeConfiguration config, WorldGenLevel level, RandomSource random, int logLength, BlockPos.MutableBlockPos logStartPos, Direction direction) {
    Set<BlockPos> fallenLog = new HashSet<>();
    for (int i = 0; i < logLength; i++) {
      fallenLog.add(placeLogBlock(config, level, random, logStartPos, getSidewaysStateModifier(direction)));
      logStartPos.move(direction);
    } 
    decorateLogs(level, random, fallenLog, config.logDecorators);
  }
  
  private boolean mayPlaceOn(LevelAccessor level, BlockPos blockPos) {
    return (TreeFeature.validTreePos(level, blockPos) && isOverSolidGround(level, blockPos));
  }
  
  private boolean isOverSolidGround(LevelAccessor level, BlockPos blockPos) {
    return level.getBlockState(blockPos.below()).isFaceSturdy(level, blockPos, Direction.UP);
  }
  
  private BlockPos placeLogBlock(FallenTreeConfiguration config, WorldGenLevel level, RandomSource random, BlockPos.MutableBlockPos blockPos, Function<BlockState, BlockState> sidewaysStateModifier) {
    level.setBlock(blockPos, sidewaysStateModifier.apply(config.trunkProvider.getState(level, random, blockPos)), 3);
    markAboveForPostProcessing(level, blockPos);
    return blockPos.immutable();
  }
  
  private void decorateLogs(WorldGenLevel level, RandomSource random, Set<BlockPos> logs, List<TreeDecorator> decorators) {
    if (!decorators.isEmpty()) {
      TreeDecorator.Context decoratorContext = new TreeDecorator.Context(level, getDecorationSetter(level), random, logs, Set.of(), Set.of());
      decorators.forEach(decorator -> decorator.place(decoratorContext));
    } 
  }
  
  private BiConsumer<BlockPos, BlockState> getDecorationSetter(WorldGenLevel level) {
    return (pos, state) -> level.setBlock(pos, state, 19);
  }
  
  private static Function<BlockState, BlockState> getSidewaysStateModifier(Direction direction) {
    return state -> state.trySetValue(RotatedPillarBlock.AXIS, direction.getAxis());
  }
}
