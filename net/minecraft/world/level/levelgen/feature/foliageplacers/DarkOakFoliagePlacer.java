package net.minecraft.world.level.levelgen.feature.foliageplacers;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;

public class DarkOakFoliagePlacer extends FoliagePlacer {
  public static final MapCodec<DarkOakFoliagePlacer> CODEC = RecordCodecBuilder.mapCodec(i -> foliagePlacerParts(i).apply((Applicative)i, DarkOakFoliagePlacer::new));
  
  public DarkOakFoliagePlacer(IntProvider radius, IntProvider offset) {
    super(radius, offset);
  }
  
  protected FoliagePlacerType<?> type() {
    return FoliagePlacerType.DARK_OAK_FOLIAGE_PLACER;
  }
  
  protected void createFoliage(WorldGenLevel level, FoliagePlacer.FoliageSetter foliageSetter, RandomSource random, TreeConfiguration config, int treeHeight, FoliagePlacer.FoliageAttachment foliageAttachment, int foliageHeight, int leafRadius, int offset) {
    BlockPos pos = foliageAttachment.pos().above(offset);
    boolean doubleTrunk = foliageAttachment.doubleTrunk();
    if (doubleTrunk) {
      placeLeavesRow(level, foliageSetter, random, config, pos, leafRadius + 2, -1, doubleTrunk);
      placeLeavesRow(level, foliageSetter, random, config, pos, leafRadius + 3, 0, doubleTrunk);
      placeLeavesRow(level, foliageSetter, random, config, pos, leafRadius + 2, 1, doubleTrunk);
      if (random.nextBoolean())
        placeLeavesRow(level, foliageSetter, random, config, pos, leafRadius, 2, doubleTrunk); 
    } else {
      placeLeavesRow(level, foliageSetter, random, config, pos, leafRadius + 2, -1, doubleTrunk);
      placeLeavesRow(level, foliageSetter, random, config, pos, leafRadius + 1, 0, doubleTrunk);
    } 
  }
  
  public int foliageHeight(RandomSource random, int treeHeight, TreeConfiguration config) {
    return 4;
  }
  
  protected boolean shouldSkipLocationSigned(RandomSource random, int dx, int y, int dz, int currentRadius, boolean doubleTrunk) {
    if (y == 0 && doubleTrunk && (
      dx == -currentRadius || dx >= currentRadius) && (dz == -currentRadius || dz >= currentRadius))
      return true; 
    return super.shouldSkipLocationSigned(random, dx, y, dz, currentRadius, doubleTrunk);
  }
  
  protected boolean shouldSkipLocation(RandomSource random, int dx, int y, int dz, int currentRadius, boolean doubleTrunk) {
    if (y == -1 && !doubleTrunk)
      return (dx == currentRadius && dz == currentRadius); 
    if (y == 1)
      return (dx + dz > currentRadius * 2 - 2); 
    return false;
  }
}
