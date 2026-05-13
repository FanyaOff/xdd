package net.minecraft.world.level.levelgen.feature.foliageplacers;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.datafixers.util.Function3;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;

public class MegaJungleFoliagePlacer extends FoliagePlacer {
  public static final MapCodec<MegaJungleFoliagePlacer> CODEC = RecordCodecBuilder.mapCodec(i -> foliagePlacerParts(i).and(
        (App)Codec.intRange(0, 16).fieldOf("height").forGetter(p -> p.height))
      .apply((Applicative)i, MegaJungleFoliagePlacer::new));
  
  protected final int height;
  
  public MegaJungleFoliagePlacer(IntProvider radius, IntProvider offset, int height) {
    super(radius, offset);
    this.height = height;
  }
  
  protected FoliagePlacerType<?> type() {
    return FoliagePlacerType.MEGA_JUNGLE_FOLIAGE_PLACER;
  }
  
  protected void createFoliage(WorldGenLevel level, FoliagePlacer.FoliageSetter foliageSetter, RandomSource random, TreeConfiguration config, int treeHeight, FoliagePlacer.FoliageAttachment foliageAttachment, int foliageHeight, int leafRadius, int offset) {
    int leafHeight = foliageAttachment.doubleTrunk() ? foliageHeight : (1 + random.nextInt(2));
    for (int yo = offset; yo >= offset - leafHeight; yo--) {
      int currentRadius = leafRadius + foliageAttachment.radiusOffset() + 1 - yo;
      placeLeavesRow(level, foliageSetter, random, config, foliageAttachment.pos(), currentRadius, yo, foliageAttachment.doubleTrunk());
    } 
  }
  
  public int foliageHeight(RandomSource random, int treeHeight, TreeConfiguration config) {
    return this.height;
  }
  
  protected boolean shouldSkipLocation(RandomSource random, int dx, int y, int dz, int currentRadius, boolean doubleTrunk) {
    if (dx + dz >= 7)
      return true; 
    return (dx * dx + dz * dz > currentRadius * currentRadius);
  }
}
