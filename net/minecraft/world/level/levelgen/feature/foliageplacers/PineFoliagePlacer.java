package net.minecraft.world.level.levelgen.feature.foliageplacers;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.datafixers.util.Function3;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.util.valueproviders.IntProviders;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;

public class PineFoliagePlacer extends FoliagePlacer {
  public static final MapCodec<PineFoliagePlacer> CODEC = RecordCodecBuilder.mapCodec(i -> foliagePlacerParts(i).and(
        (App)IntProviders.codec(0, 24).fieldOf("height").forGetter(p -> p.height))
      .apply((Applicative)i, PineFoliagePlacer::new));
  
  private final IntProvider height;
  
  public PineFoliagePlacer(IntProvider radius, IntProvider offset, IntProvider height) {
    super(radius, offset);
    this.height = height;
  }
  
  protected FoliagePlacerType<?> type() {
    return FoliagePlacerType.PINE_FOLIAGE_PLACER;
  }
  
  protected void createFoliage(WorldGenLevel level, FoliagePlacer.FoliageSetter foliageSetter, RandomSource random, TreeConfiguration config, int treeHeight, FoliagePlacer.FoliageAttachment foliageAttachment, int foliageHeight, int leafRadius, int offset) {
    int currentRadius = 0;
    for (int yo = offset; yo >= offset - foliageHeight; yo--) {
      placeLeavesRow(level, foliageSetter, random, config, foliageAttachment.pos(), currentRadius, yo, foliageAttachment.doubleTrunk());
      if (currentRadius >= 1 && yo == offset - foliageHeight + 1) {
        currentRadius--;
      } else if (currentRadius < leafRadius + foliageAttachment.radiusOffset()) {
        currentRadius++;
      } 
    } 
  }
  
  public int foliageRadius(RandomSource random, int trunkHeight) {
    return super.foliageRadius(random, trunkHeight) + random.nextInt(Math.max(trunkHeight + 1, 1));
  }
  
  public int foliageHeight(RandomSource random, int treeHeight, TreeConfiguration config) {
    return this.height.sample(random);
  }
  
  protected boolean shouldSkipLocation(RandomSource random, int dx, int y, int dz, int currentRadius, boolean doubleTrunk) {
    return (dx == currentRadius && dz == currentRadius && currentRadius > 0);
  }
}
