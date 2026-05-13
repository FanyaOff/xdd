package net.minecraft.world.level.levelgen.feature.foliageplacers;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.datafixers.util.Function3;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;

public class FancyFoliagePlacer extends BlobFoliagePlacer {
  public static final MapCodec<FancyFoliagePlacer> CODEC = RecordCodecBuilder.mapCodec(i -> blobParts(i).apply((Applicative)i, FancyFoliagePlacer::new));
  
  public FancyFoliagePlacer(IntProvider radius, IntProvider offset, int height) {
    super(radius, offset, height);
  }
  
  protected FoliagePlacerType<?> type() {
    return FoliagePlacerType.FANCY_FOLIAGE_PLACER;
  }
  
  protected void createFoliage(WorldGenLevel level, FoliagePlacer.FoliageSetter foliageSetter, RandomSource random, TreeConfiguration config, int treeHeight, FoliagePlacer.FoliageAttachment foliageAttachment, int foliageHeight, int leafRadius, int offset) {
    for (int yo = offset; yo >= offset - foliageHeight; yo--) {
      int currentRadius = leafRadius + ((yo == offset || yo == offset - foliageHeight) ? 0 : 1);
      placeLeavesRow(level, foliageSetter, random, config, foliageAttachment.pos(), currentRadius, yo, foliageAttachment.doubleTrunk());
    } 
  }
  
  protected boolean shouldSkipLocation(RandomSource random, int dx, int y, int dz, int currentRadius, boolean doubleTrunk) {
    return (Mth.square((float)dx + 0.5F) + Mth.square((float)dz + 0.5F) > (float)(currentRadius * currentRadius));
  }
}
