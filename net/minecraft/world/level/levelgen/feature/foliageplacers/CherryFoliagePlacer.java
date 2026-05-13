package net.minecraft.world.level.levelgen.feature.foliageplacers;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.datafixers.util.Function7;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.util.valueproviders.IntProviders;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;

public class CherryFoliagePlacer extends FoliagePlacer {
  public static final MapCodec<CherryFoliagePlacer> CODEC = RecordCodecBuilder.mapCodec(i -> foliagePlacerParts(i).and(i.group(
          (App)IntProviders.codec(4, 16).fieldOf("height").forGetter(p -> p.height), 
          (App)Codec.floatRange(0.0F, 1.0F).fieldOf("wide_bottom_layer_hole_chance").forGetter(p -> p.wideBottomLayerHoleChance), 
          (App)Codec.floatRange(0.0F, 1.0F).fieldOf("corner_hole_chance").forGetter(p -> p.wideBottomLayerHoleChance), 
          (App)Codec.floatRange(0.0F, 1.0F).fieldOf("hanging_leaves_chance").forGetter(p -> p.hangingLeavesChance), 
          (App)Codec.floatRange(0.0F, 1.0F).fieldOf("hanging_leaves_extension_chance").forGetter(p -> p.hangingLeavesExtensionChance)))
      .apply((Applicative)i, CherryFoliagePlacer::new));
  
  private final IntProvider height;
  
  private final float wideBottomLayerHoleChance;
  
  private final float cornerHoleChance;
  
  private final float hangingLeavesChance;
  
  private final float hangingLeavesExtensionChance;
  
  public CherryFoliagePlacer(IntProvider radius, IntProvider offset, IntProvider height, float wideBottomLayerHoleChance, float cornerHoleChance, float hangingLeavesChance, float hangingLeavesExtensionChance) {
    super(radius, offset);
    this.height = height;
    this.wideBottomLayerHoleChance = wideBottomLayerHoleChance;
    this.cornerHoleChance = cornerHoleChance;
    this.hangingLeavesChance = hangingLeavesChance;
    this.hangingLeavesExtensionChance = hangingLeavesExtensionChance;
  }
  
  protected FoliagePlacerType<?> type() {
    return FoliagePlacerType.CHERRY_FOLIAGE_PLACER;
  }
  
  protected void createFoliage(WorldGenLevel level, FoliagePlacer.FoliageSetter foliageSetter, RandomSource random, TreeConfiguration config, int treeHeight, FoliagePlacer.FoliageAttachment foliageAttachment, int foliageHeight, int leafRadius, int offset) {
    boolean doubleTrunk = foliageAttachment.doubleTrunk();
    BlockPos foliagePos = foliageAttachment.pos().above(offset);
    int currentRadius = leafRadius + foliageAttachment.radiusOffset() - 1;
    placeLeavesRow(level, foliageSetter, random, config, foliagePos, currentRadius - 2, foliageHeight - 3, doubleTrunk);
    placeLeavesRow(level, foliageSetter, random, config, foliagePos, currentRadius - 1, foliageHeight - 4, doubleTrunk);
    for (int y = foliageHeight - 5; y >= 0; y--)
      placeLeavesRow(level, foliageSetter, random, config, foliagePos, currentRadius, y, doubleTrunk); 
    placeLeavesRowWithHangingLeavesBelow(level, foliageSetter, random, config, foliagePos, currentRadius, -1, doubleTrunk, this.hangingLeavesChance, this.hangingLeavesExtensionChance);
    placeLeavesRowWithHangingLeavesBelow(level, foliageSetter, random, config, foliagePos, currentRadius - 1, -2, doubleTrunk, this.hangingLeavesChance, this.hangingLeavesExtensionChance);
  }
  
  public int foliageHeight(RandomSource random, int treeHeight, TreeConfiguration config) {
    return this.height.sample(random);
  }
  
  protected boolean shouldSkipLocation(RandomSource random, int dx, int y, int dz, int currentRadius, boolean doubleTrunk) {
    if (y == -1 && (dx == currentRadius || dz == currentRadius) && random.nextFloat() < this.wideBottomLayerHoleChance)
      return true; 
    boolean corner = (dx == currentRadius && dz == currentRadius);
    boolean wideLayer = (currentRadius > 2);
    if (wideLayer)
      return (corner || (dx + dz > currentRadius * 2 - 2 && random.nextFloat() < this.cornerHoleChance)); 
    return (corner && random.nextFloat() < this.cornerHoleChance);
  }
}
