package net.minecraft.world.level.levelgen.feature.foliageplacers;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.datafixers.util.Function3;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.util.valueproviders.IntProviders;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;

public class MegaPineFoliagePlacer extends FoliagePlacer {
  public static final MapCodec<MegaPineFoliagePlacer> CODEC = RecordCodecBuilder.mapCodec(i -> foliagePlacerParts(i).and(
        (App)IntProviders.codec(0, 24).fieldOf("crown_height").forGetter(p -> p.crownHeight))
      .apply((Applicative)i, MegaPineFoliagePlacer::new));
  
  private final IntProvider crownHeight;
  
  public MegaPineFoliagePlacer(IntProvider radius, IntProvider offset, IntProvider crownHeight) {
    super(radius, offset);
    this.crownHeight = crownHeight;
  }
  
  protected FoliagePlacerType<?> type() {
    return FoliagePlacerType.MEGA_PINE_FOLIAGE_PLACER;
  }
  
  protected void createFoliage(WorldGenLevel level, FoliagePlacer.FoliageSetter foliageSetter, RandomSource random, TreeConfiguration config, int treeHeight, FoliagePlacer.FoliageAttachment foliageAttachment, int foliageHeight, int leafRadius, int offset) {
    BlockPos foliagePos = foliageAttachment.pos();
    int prevRadius = 0;
    for (int yy = foliagePos.getY() - foliageHeight + offset; yy <= foliagePos.getY() + offset; yy++) {
      int jaggedRadius;
      int yo = foliagePos.getY() - yy;
      int smoothRadius = leafRadius + foliageAttachment.radiusOffset() + Mth.floor((float)yo / (float)foliageHeight * 3.5F);
      if (yo > 0 && smoothRadius == prevRadius && (yy & 0x1) == 0) {
        jaggedRadius = smoothRadius + 1;
      } else {
        jaggedRadius = smoothRadius;
      } 
      placeLeavesRow(level, foliageSetter, random, config, new BlockPos(foliagePos.getX(), yy, foliagePos.getZ()), jaggedRadius, 0, foliageAttachment.doubleTrunk());
      prevRadius = smoothRadius;
    } 
  }
  
  public int foliageHeight(RandomSource random, int treeHeight, TreeConfiguration config) {
    return this.crownHeight.sample(random);
  }
  
  protected boolean shouldSkipLocation(RandomSource random, int dx, int y, int dz, int currentRadius, boolean doubleTrunk) {
    if (dx + dz >= 7)
      return true; 
    return (dx * dx + dz * dz > currentRadius * currentRadius);
  }
}
