package net.minecraft.world.level.levelgen.feature;

import com.mojang.serialization.Codec;
import java.util.Optional;
import java.util.OptionalInt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.ClampedNormalFloat;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Column;
import net.minecraft.world.level.levelgen.feature.configurations.SpeleothemClusterConfiguration;

public class SpeleothemClusterFeature extends Feature<SpeleothemClusterConfiguration> {
  public SpeleothemClusterFeature(Codec<SpeleothemClusterConfiguration> codec) {
    super(codec);
  }
  
  public boolean place(FeaturePlaceContext<SpeleothemClusterConfiguration> context) {
    WorldGenLevel level = context.level();
    BlockPos origin = context.origin();
    SpeleothemClusterConfiguration config = context.config();
    RandomSource random = context.random();
    if (!SpeleothemUtils.isEmptyOrWater(level, origin))
      return false; 
    int height = config.height().sample(random);
    float wetness = config.wetness().sample(random);
    float density = config.density().sample(random);
    int xRadius = config.radius().sample(random);
    int zRadius = config.radius().sample(random);
    for (int dx = -xRadius; dx <= xRadius; dx++) {
      for (int dz = -zRadius; dz <= zRadius; dz++) {
        double chanceOfStalagmiteOrStalactite = getChanceOfStalagmiteOrStalactite(xRadius, zRadius, dx, dz, config);
        BlockPos pos = origin.offset(dx, 0, dz);
        placeColumn(level, random, pos, dx, dz, wetness, chanceOfStalagmiteOrStalactite, height, density, config);
      } 
    } 
    return true;
  }
  
  private void placeColumn(WorldGenLevel level, RandomSource random, BlockPos pos, int dx, int dz, float chanceOfWater, double chanceOfStalagmiteOrStalactite, int clusterHeight, float density, SpeleothemClusterConfiguration config) {
    Column column;
    int stalactiteHeight, stalagmiteHeight, actualStalactiteHeight, actualStalagmiteHeight;
    Optional<Column> baseColumn = Column.scan(level, pos, config.floorToCeilingSearchRange(), SpeleothemUtils::isEmptyOrWater, SpeleothemUtils::isNeitherEmptyNorWater);
    if (baseColumn.isEmpty())
      return; 
    OptionalInt ceiling = baseColumn.get().getCeiling();
    OptionalInt baseFloor = baseColumn.get().getFloor();
    if (ceiling.isEmpty() && baseFloor.isEmpty())
      return; 
    boolean wantPool = (random.nextFloat() < chanceOfWater);
    if (wantPool && baseFloor.isPresent() && canPlacePool(level, pos.atY(baseFloor.getAsInt()), config)) {
      int baseFloorY = baseFloor.getAsInt();
      column = baseColumn.get().withFloor(OptionalInt.of(baseFloorY - 1));
      level.setBlock(pos.atY(baseFloorY), Blocks.WATER.defaultBlockState(), 2);
    } else {
      column = baseColumn.get();
    } 
    OptionalInt floor = column.getFloor();
    boolean wantStalactite = (random.nextDouble() < chanceOfStalagmiteOrStalactite);
    if (ceiling.isPresent() && wantStalactite && !isLava(level, pos.atY(ceiling.getAsInt()))) {
      int maxHeightForThisColumn;
      int ceilingThickness = config.speleothemBlockLayerThickness().sample(random);
      replaceBlocksWithBaseBlocks(level, pos.atY(ceiling.getAsInt()), ceilingThickness, Direction.UP, config);
      if (floor.isPresent()) {
        maxHeightForThisColumn = Math.min(clusterHeight, ceiling.getAsInt() - floor.getAsInt());
      } else {
        maxHeightForThisColumn = clusterHeight;
      } 
      stalactiteHeight = getSpeleothemHeight(random, dx, dz, density, maxHeightForThisColumn, config);
    } else {
      stalactiteHeight = 0;
    } 
    boolean wantStalagmite = (random.nextDouble() < chanceOfStalagmiteOrStalactite);
    if (floor.isPresent() && wantStalagmite && !isLava(level, pos.atY(floor.getAsInt()))) {
      int floorThickness = config.speleothemBlockLayerThickness().sample(random);
      replaceBlocksWithBaseBlocks(level, pos.atY(floor.getAsInt()), floorThickness, Direction.DOWN, config);
      if (ceiling.isPresent()) {
        stalagmiteHeight = Math.max(0, stalactiteHeight + Mth.randomBetweenInclusive(random, -config.maxStalagmiteStalactiteHeightDiff(), config.maxStalagmiteStalactiteHeightDiff()));
      } else {
        stalagmiteHeight = getSpeleothemHeight(random, dx, dz, density, clusterHeight, config);
      } 
    } else {
      stalagmiteHeight = 0;
    } 
    if (ceiling.isPresent() && floor.isPresent() && ceiling.getAsInt() - stalactiteHeight <= floor.getAsInt() + stalagmiteHeight) {
      int floorY = floor.getAsInt();
      int ceilingY = ceiling.getAsInt();
      int lowestStalactiteBottom = Math.max(ceilingY - stalactiteHeight, floorY + 1);
      int highestStalagmiteTop = Math.min(floorY + stalagmiteHeight, ceilingY - 1);
      int actualStalactiteBottom = Mth.randomBetweenInclusive(random, lowestStalactiteBottom, highestStalagmiteTop + 1);
      int actualStalagmiteTop = actualStalactiteBottom - 1;
      actualStalactiteHeight = ceilingY - actualStalactiteBottom;
      actualStalagmiteHeight = actualStalagmiteTop - floorY;
    } else {
      actualStalactiteHeight = stalactiteHeight;
      actualStalagmiteHeight = stalagmiteHeight;
    } 
    boolean mergeTips = (random.nextBoolean() && actualStalactiteHeight > 0 && actualStalagmiteHeight > 0 && 

      
      column.getHeight().isPresent() && actualStalactiteHeight + actualStalagmiteHeight == 
      column.getHeight().getAsInt());
    if (ceiling.isPresent())
      SpeleothemUtils.growSpeleothem(level, pos.atY(ceiling.getAsInt() - 1), Direction.DOWN, actualStalactiteHeight, mergeTips, config.baseBlock().getBlock(), config.pointedBlock().getBlock(), config.replaceableBlocks()); 
    if (floor.isPresent())
      SpeleothemUtils.growSpeleothem(level, pos.atY(floor.getAsInt() + 1), Direction.UP, actualStalagmiteHeight, mergeTips, config.baseBlock().getBlock(), config.pointedBlock().getBlock(), config.replaceableBlocks()); 
  }
  
  private boolean isLava(LevelReader level, BlockPos pos) {
    return level.getBlockState(pos).is(Blocks.LAVA);
  }
  
  private int getSpeleothemHeight(RandomSource random, int dx, int dz, float density, int maxHeight, SpeleothemClusterConfiguration config) {
    if (random.nextFloat() > density)
      return 0; 
    int distanceFromCenter = Math.abs(dx) + Math.abs(dz);
    float heightMean = (float)Mth.clampedMap((double)distanceFromCenter, 0.0D, (double)config.maxDistanceFromCenterAffectingHeightBias(), (double)maxHeight / 2.0D, 0.0D);
    return (int)randomBetweenBiased(random, 0.0F, (float)maxHeight, heightMean, (float)config.heightDeviation());
  }
  
  private boolean canPlacePool(WorldGenLevel level, BlockPos pos, SpeleothemClusterConfiguration config) {
    BlockState state = level.getBlockState(pos);
    if (state.is(Blocks.WATER) || state.is(config.baseBlock().getBlock()) || state.is(config.pointedBlock().getBlock()))
      return false; 
    if (level.getBlockState(pos.above()).getFluidState().is(FluidTags.WATER))
      return false; 
    for (Direction direction : (Iterable<Direction>)Direction.Plane.HORIZONTAL) {
      if (!canBeAdjacentToWater(level, pos.relative(direction)))
        return false; 
    } 
    return canBeAdjacentToWater(level, pos.below());
  }
  
  private boolean canBeAdjacentToWater(LevelAccessor level, BlockPos pos) {
    BlockState state = level.getBlockState(pos);
    return (state.is(BlockTags.BASE_STONE_OVERWORLD) || state.getFluidState().is(FluidTags.WATER));
  }
  
  private void replaceBlocksWithBaseBlocks(WorldGenLevel level, BlockPos firstPos, int maxCount, Direction direction, SpeleothemClusterConfiguration config) {
    BlockPos.MutableBlockPos pos = firstPos.mutable();
    for (int i = 0; i < maxCount; i++) {
      if (!SpeleothemUtils.placeBaseBlockIfPossible(level, pos, config.baseBlock().getBlock(), config.replaceableBlocks()))
        return; 
      pos.move(direction);
    } 
  }
  
  private double getChanceOfStalagmiteOrStalactite(int xRadius, int zRadius, int dx, int dz, SpeleothemClusterConfiguration config) {
    int xDistanceFromEdge = xRadius - Math.abs(dx);
    int zDistanceFromEdge = zRadius - Math.abs(dz);
    int distanceFromEdge = Math.min(xDistanceFromEdge, zDistanceFromEdge);
    return (double)Mth.clampedMap((float)distanceFromEdge, 0.0F, (float)config.maxDistanceFromEdgeAffectingChanceOfSpeleothem(), config.chanceOfSpeleothemAtMaxDistanceFromCenter(), 1.0F);
  }
  
  private static float randomBetweenBiased(RandomSource random, float min, float maxExclusive, float mean, float deviation) {
    return ClampedNormalFloat.sample(random, mean, deviation, min, maxExclusive);
  }
}
