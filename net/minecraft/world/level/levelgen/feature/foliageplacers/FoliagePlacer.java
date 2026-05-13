package net.minecraft.world.level.levelgen.feature.foliageplacers;

import com.mojang.datafixers.Products;
import com.mojang.datafixers.kinds.App;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.util.valueproviders.IntProviders;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.feature.TreeFeature;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;

public abstract class FoliagePlacer {
  public static final Codec<FoliagePlacer> CODEC = BuiltInRegistries.FOLIAGE_PLACER_TYPE.byNameCodec().dispatch(FoliagePlacer::type, FoliagePlacerType::codec);
  
  protected final IntProvider radius;
  
  protected final IntProvider offset;
  
  protected static <P extends FoliagePlacer> Products.P2<RecordCodecBuilder.Mu<P>, IntProvider, IntProvider> foliagePlacerParts(RecordCodecBuilder.Instance<P> instance) {
    return instance.group(
        (App)IntProviders.codec(0, 16).fieldOf("radius").forGetter(p -> p.radius), 
        (App)IntProviders.codec(0, 16).fieldOf("offset").forGetter(p -> p.offset));
  }
  
  public FoliagePlacer(IntProvider radius, IntProvider offset) {
    this.radius = radius;
    this.offset = offset;
  }
  
  public void createFoliage(WorldGenLevel level, FoliageSetter foliageSetter, RandomSource random, TreeConfiguration config, int treeHeight, FoliageAttachment foliageAttachment, int foliageHeight, int leafRadius) {
    createFoliage(level, foliageSetter, random, config, treeHeight, foliageAttachment, foliageHeight, leafRadius, offset(random));
  }
  
  public int foliageRadius(RandomSource random, int trunkHeight) {
    return this.radius.sample(random);
  }
  
  private int offset(RandomSource random) {
    return this.offset.sample(random);
  }
  
  protected boolean shouldSkipLocationSigned(RandomSource random, int dx, int y, int dz, int currentRadius, boolean doubleTrunk) {
    int minDx, minDz;
    if (doubleTrunk) {
      minDx = Math.min(Math.abs(dx), Math.abs(dx - 1));
      minDz = Math.min(Math.abs(dz), Math.abs(dz - 1));
    } else {
      minDx = Math.abs(dx);
      minDz = Math.abs(dz);
    } 
    return shouldSkipLocation(random, minDx, y, minDz, currentRadius, doubleTrunk);
  }
  
  protected void placeLeavesRow(WorldGenLevel level, FoliageSetter foliageSetter, RandomSource random, TreeConfiguration config, BlockPos origin, int currentRadius, int y, boolean doubleTrunk) {
    int offset = doubleTrunk ? 1 : 0;
    BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
    for (int dx = -currentRadius; dx <= currentRadius + offset; dx++) {
      for (int dz = -currentRadius; dz <= currentRadius + offset; dz++) {
        if (!shouldSkipLocationSigned(random, dx, y, dz, currentRadius, doubleTrunk)) {
          pos.setWithOffset(origin, dx, y, dz);
          tryPlaceLeaf(level, foliageSetter, random, config, pos);
        } 
      } 
    } 
  }
  
  protected final void placeLeavesRowWithHangingLeavesBelow(WorldGenLevel level, FoliageSetter foliageSetter, RandomSource random, TreeConfiguration config, BlockPos origin, int currentRadius, int y, boolean doubleTrunk, float hangingLeavesChance, float hangingLeavesExtensionChance) {
    placeLeavesRow(level, foliageSetter, random, config, origin, currentRadius, y, doubleTrunk);
    int offset = doubleTrunk ? 1 : 0;
    BlockPos logPos = origin.below();
    BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
    for (Direction alongEdge : (Iterable<Direction>)Direction.Plane.HORIZONTAL) {
      Direction toEdge = alongEdge.getClockWise();
      int offsetToEdge = (toEdge.getAxisDirection() == Direction.AxisDirection.POSITIVE) ? (currentRadius + offset) : currentRadius;
      pos.setWithOffset(origin, 0, y - 1, 0)
        .move(toEdge, offsetToEdge)
        .move(alongEdge, -currentRadius);
      for (int offsetAlongEdge = -currentRadius; offsetAlongEdge < currentRadius + offset; offsetAlongEdge++, pos.move(alongEdge)) {
        boolean leavesAbove = foliageSetter.isSet(pos.move(Direction.UP));
        pos.move(Direction.DOWN);
        if (leavesAbove)
          if (tryPlaceExtension(level, foliageSetter, random, config, hangingLeavesChance, logPos, pos)) {
            pos.move(Direction.DOWN);
            tryPlaceExtension(level, foliageSetter, random, config, hangingLeavesExtensionChance, logPos, pos);
            pos.move(Direction.UP);
          }  
      } 
    } 
  }
  
  private static boolean tryPlaceExtension(WorldGenLevel level, FoliageSetter foliageSetter, RandomSource random, TreeConfiguration config, float chance, BlockPos logPos, BlockPos.MutableBlockPos pos) {
    if (pos.distManhattan(logPos) >= 7)
      return false; 
    if (random.nextFloat() > chance)
      return false; 
    return tryPlaceLeaf(level, foliageSetter, random, config, pos);
  }
  
  protected static boolean tryPlaceLeaf(WorldGenLevel level, FoliageSetter foliageSetter, RandomSource random, TreeConfiguration config, BlockPos pos) {
    boolean isPersistent = level.isStateAtPosition(pos, state -> (Boolean)state.getValueOrElse(BlockStateProperties.PERSISTENT, Boolean.valueOf(false)));
    if (isPersistent || !TreeFeature.validTreePos(level, pos))
      return false; 
    BlockState foliageState = config.foliageProvider.getState(level, random, pos);
    if (foliageState.hasProperty(BlockStateProperties.WATERLOGGED))
      foliageState = foliageState.setValue(BlockStateProperties.WATERLOGGED, Boolean.valueOf(level.isFluidAtPosition(pos, fluidState -> fluidState.isSourceOfType(Fluids.WATER)))); 
    foliageSetter.set(pos, foliageState);
    return true;
  }
  
  protected abstract FoliagePlacerType<?> type();
  
  protected abstract void createFoliage(WorldGenLevel paramWorldGenLevel, FoliageSetter paramFoliageSetter, RandomSource paramRandomSource, TreeConfiguration paramTreeConfiguration, int paramInt1, FoliageAttachment paramFoliageAttachment, int paramInt2, int paramInt3, int paramInt4);
  
  public abstract int foliageHeight(RandomSource paramRandomSource, int paramInt, TreeConfiguration paramTreeConfiguration);
  
  protected abstract boolean shouldSkipLocation(RandomSource paramRandomSource, int paramInt1, int paramInt2, int paramInt3, int paramInt4, boolean paramBoolean);
  
  public static interface FoliageSetter {
    void set(BlockPos param1BlockPos, BlockState param1BlockState);
    
    boolean isSet(BlockPos param1BlockPos);
  }
  
  public static final class FoliageAttachment {
    private final BlockPos pos;
    
    private final int radiusOffset;
    
    private final boolean doubleTrunk;
    
    public FoliageAttachment(BlockPos pos, int radiusOffset, boolean doubleTrunk) {
      this.pos = pos;
      this.radiusOffset = radiusOffset;
      this.doubleTrunk = doubleTrunk;
    }
    
    public BlockPos pos() {
      return this.pos;
    }
    
    public int radiusOffset() {
      return this.radiusOffset;
    }
    
    public boolean doubleTrunk() {
      return this.doubleTrunk;
    }
  }
}
