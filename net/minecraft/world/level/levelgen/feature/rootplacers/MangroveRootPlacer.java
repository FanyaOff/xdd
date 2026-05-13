package net.minecraft.world.level.levelgen.feature.rootplacers;

import com.google.common.collect.Lists;
import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.datafixers.util.Function4;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.LevelSimulatedReader;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;

public class MangroveRootPlacer extends RootPlacer {
  public static final int ROOT_WIDTH_LIMIT = 8;
  
  public static final int ROOT_LENGTH_LIMIT = 15;
  
  public static final MapCodec<MangroveRootPlacer> CODEC = RecordCodecBuilder.mapCodec(i -> rootPlacerParts(i).and((App)
        MangroveRootPlacement.CODEC.fieldOf("mangrove_root_placement").forGetter(c -> c.mangroveRootPlacement))
      .apply((Applicative)i, MangroveRootPlacer::new));
  
  private final MangroveRootPlacement mangroveRootPlacement;
  
  public MangroveRootPlacer(IntProvider trunkOffsetY, BlockStateProvider rootProvider, Optional<AboveRootPlacement> aboveRootPlacement, MangroveRootPlacement mangroveRootPlacement) {
    super(trunkOffsetY, rootProvider, aboveRootPlacement);
    this.mangroveRootPlacement = mangroveRootPlacement;
  }
  
  public boolean placeRoots(WorldGenLevel level, BiConsumer<BlockPos, BlockState> rootSetter, RandomSource random, BlockPos origin, BlockPos trunkOrigin, TreeConfiguration config) {
    List<BlockPos> rootPositions = Lists.newArrayList();
    BlockPos.MutableBlockPos columnPos = origin.mutable();
    while (columnPos.getY() < trunkOrigin.getY()) {
      if (!canPlaceRoot(level, columnPos))
        return false; 
      columnPos.move(Direction.UP);
    } 
    rootPositions.add(trunkOrigin.below());
    for (Direction dir : (Iterable<Direction>)Direction.Plane.HORIZONTAL) {
      BlockPos pos = trunkOrigin.relative(dir);
      List<BlockPos> positionsInDirection = Lists.newArrayList();
      if (!simulateRoots(level, random, pos, dir, trunkOrigin, positionsInDirection, 0))
        return false; 
      rootPositions.addAll(positionsInDirection);
      rootPositions.add(trunkOrigin.relative(dir));
    } 
    for (BlockPos rootPos : rootPositions)
      placeRoot(level, rootSetter, random, rootPos, config); 
    return true;
  }
  
  private boolean simulateRoots(LevelSimulatedReader level, RandomSource random, BlockPos rootPos, Direction dir, BlockPos rootOrigin, List<BlockPos> rootPositions, int layer) {
    int maxRootLength = this.mangroveRootPlacement.maxRootLength();
    if (layer == maxRootLength || rootPositions.size() > maxRootLength)
      return false; 
    List<BlockPos> potentialRootPositions = potentialRootPositions(rootPos, dir, random, rootOrigin);
    for (BlockPos pos : potentialRootPositions) {
      if (canPlaceRoot(level, pos)) {
        rootPositions.add(pos);
        if (!simulateRoots(level, random, pos, dir, rootOrigin, rootPositions, layer + 1))
          return false; 
      } 
    } 
    return true;
  }
  
  protected List<BlockPos> potentialRootPositions(BlockPos pos, Direction prevDir, RandomSource random, BlockPos rootOrigin) {
    BlockPos below = pos.below();
    BlockPos nextTo = pos.relative(prevDir);
    int width = pos.distManhattan(rootOrigin);
    int maxRootWidth = this.mangroveRootPlacement.maxRootWidth();
    float randomSkewChance = this.mangroveRootPlacement.randomSkewChance();
    if (width > maxRootWidth - 3 && width <= maxRootWidth)
      return (random.nextFloat() < randomSkewChance) ? List.<BlockPos>of(below, nextTo.below()) : List.<BlockPos>of(below); 
    if (width > maxRootWidth)
      return List.of(below); 
    if (random.nextFloat() < randomSkewChance)
      return List.of(below); 
    return random.nextBoolean() ? List.<BlockPos>of(nextTo) : List.<BlockPos>of(below);
  }
  
  protected boolean canPlaceRoot(LevelSimulatedReader level, BlockPos pos) {
    return (super.canPlaceRoot(level, pos) || level.isStateAtPosition(pos, state -> state.is(this.mangroveRootPlacement.canGrowThrough())));
  }
  
  protected void placeRoot(WorldGenLevel level, BiConsumer<BlockPos, BlockState> rootSetter, RandomSource random, BlockPos pos, TreeConfiguration config) {
    if (level.isStateAtPosition(pos, s -> s.is(this.mangroveRootPlacement.muddyRootsIn()))) {
      BlockState muddyRoots = this.mangroveRootPlacement.muddyRootsProvider().getState(level, random, pos);
      rootSetter.accept(pos, getPotentiallyWaterloggedState(level, pos, muddyRoots));
    } else {
      super.placeRoot(level, rootSetter, random, pos, config);
    } 
  }
  
  protected RootPlacerType<?> type() {
    return RootPlacerType.MANGROVE_ROOT_PLACER;
  }
}
