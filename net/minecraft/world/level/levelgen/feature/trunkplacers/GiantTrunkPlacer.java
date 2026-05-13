package net.minecraft.world.level.levelgen.feature.trunkplacers;

import com.google.common.collect.ImmutableList;
import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.datafixers.util.Function3;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacer;

public class GiantTrunkPlacer extends TrunkPlacer {
  public static final MapCodec<GiantTrunkPlacer> CODEC = RecordCodecBuilder.mapCodec(i -> trunkPlacerParts(i).apply((Applicative)i, GiantTrunkPlacer::new));
  
  public GiantTrunkPlacer(int baseHeight, int heightRandA, int heightRandB) {
    super(baseHeight, heightRandA, heightRandB);
  }
  
  protected TrunkPlacerType<?> type() {
    return TrunkPlacerType.GIANT_TRUNK_PLACER;
  }
  
  public List<FoliagePlacer.FoliageAttachment> placeTrunk(WorldGenLevel level, BiConsumer<BlockPos, BlockState> trunkSetter, RandomSource random, int treeHeight, BlockPos origin, TreeConfiguration config) {
    BlockPos below = origin.below();
    placeBelowTrunkBlock(level, trunkSetter, random, below, config);
    placeBelowTrunkBlock(level, trunkSetter, random, below.east(), config);
    placeBelowTrunkBlock(level, trunkSetter, random, below.south(), config);
    placeBelowTrunkBlock(level, trunkSetter, random, below.south().east(), config);
    BlockPos.MutableBlockPos trunkPos = new BlockPos.MutableBlockPos();
    for (int hh = 0; hh < treeHeight; hh++) {
      placeLogIfFreeWithOffset(level, trunkSetter, random, trunkPos, config, origin, 0, hh, 0);
      if (hh < treeHeight - 1) {
        placeLogIfFreeWithOffset(level, trunkSetter, random, trunkPos, config, origin, 1, hh, 0);
        placeLogIfFreeWithOffset(level, trunkSetter, random, trunkPos, config, origin, 1, hh, 1);
        placeLogIfFreeWithOffset(level, trunkSetter, random, trunkPos, config, origin, 0, hh, 1);
      } 
    } 
    return (List<FoliagePlacer.FoliageAttachment>)ImmutableList.of(new FoliagePlacer.FoliageAttachment(origin.above(treeHeight), 0, true));
  }
  
  private void placeLogIfFreeWithOffset(WorldGenLevel level, BiConsumer<BlockPos, BlockState> trunkSetter, RandomSource random, BlockPos.MutableBlockPos trunkPos, TreeConfiguration config, BlockPos treePos, int x, int y, int z) {
    trunkPos.setWithOffset(treePos, x, y, z);
    placeLogIfFree(level, trunkSetter, random, trunkPos, config);
  }
}
