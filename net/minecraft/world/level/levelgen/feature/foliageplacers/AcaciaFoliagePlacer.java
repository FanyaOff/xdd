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

public class AcaciaFoliagePlacer extends FoliagePlacer {
  public static final MapCodec<AcaciaFoliagePlacer> CODEC = RecordCodecBuilder.mapCodec(i -> foliagePlacerParts(i).apply((Applicative)i, AcaciaFoliagePlacer::new));
  
  public AcaciaFoliagePlacer(IntProvider radius, IntProvider offset) {
    super(radius, offset);
  }
  
  protected FoliagePlacerType<?> type() {
    return FoliagePlacerType.ACACIA_FOLIAGE_PLACER;
  }
  
  protected void createFoliage(WorldGenLevel level, FoliagePlacer.FoliageSetter foliageSetter, RandomSource random, TreeConfiguration config, int treeHeight, FoliagePlacer.FoliageAttachment foliageAttachment, int foliageHeight, int leafRadius, int offset) {
    boolean doubleTrunk = foliageAttachment.doubleTrunk();
    BlockPos foliagePos = foliageAttachment.pos().above(offset);
    placeLeavesRow(level, foliageSetter, random, config, foliagePos, leafRadius + foliageAttachment.radiusOffset(), -1 - foliageHeight, doubleTrunk);
    placeLeavesRow(level, foliageSetter, random, config, foliagePos, leafRadius - 1, -foliageHeight, doubleTrunk);
    placeLeavesRow(level, foliageSetter, random, config, foliagePos, leafRadius + foliageAttachment.radiusOffset() - 1, 0, doubleTrunk);
  }
  
  public int foliageHeight(RandomSource random, int treeHeight, TreeConfiguration config) {
    return 0;
  }
  
  protected boolean shouldSkipLocation(RandomSource random, int dx, int y, int dz, int currentRadius, boolean doubleTrunk) {
    if (y == 0)
      return ((dx > 1 || dz > 1) && dx != 0 && dz != 0); 
    return (dx == currentRadius && dz == currentRadius && currentRadius > 0);
  }
}
