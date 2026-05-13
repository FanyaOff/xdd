package net.minecraft.world.level.levelgen.feature.trunkplacers;

import com.google.common.collect.Lists;
import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.datafixers.util.Function3;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacer;

public class FancyTrunkPlacer extends TrunkPlacer {
  public static final MapCodec<FancyTrunkPlacer> CODEC = RecordCodecBuilder.mapCodec(i -> trunkPlacerParts(i).apply((Applicative)i, FancyTrunkPlacer::new));
  
  private static final double TRUNK_HEIGHT_SCALE = 0.618D;
  
  private static final double CLUSTER_DENSITY_MAGIC = 1.382D;
  
  private static final double BRANCH_SLOPE = 0.381D;
  
  private static final double BRANCH_LENGTH_MAGIC = 0.328D;
  
  public FancyTrunkPlacer(int baseHeight, int heightRandA, int heightRandB) {
    super(baseHeight, heightRandA, heightRandB);
  }
  
  protected TrunkPlacerType<?> type() {
    return TrunkPlacerType.FANCY_TRUNK_PLACER;
  }
  
  public List<FoliagePlacer.FoliageAttachment> placeTrunk(WorldGenLevel level, BiConsumer<BlockPos, BlockState> trunkSetter, RandomSource random, int treeHeight, BlockPos origin, TreeConfiguration config) {
    int assumedFoliageHeight = 5;
    int height = treeHeight + 2;
    int trunkHeight = Mth.floor((double)height * 0.618D);
    placeBelowTrunkBlock(level, trunkSetter, random, origin.below(), config);
    double foliageDensity = 1.0D;
    int clustersPerY = Math.min(1, Mth.floor(1.382D + Math.pow(1.0D * (double)height / 13.0D, 2.0D)));
    int trunkTop = origin.getY() + trunkHeight;
    int relativeY = height - 5;
    List<FoliageCoords> foliageCoords = Lists.newArrayList();
    foliageCoords.add(new FoliageCoords(origin.above(relativeY), trunkTop));
    for (; relativeY >= 0; relativeY--) {
      float treeShape = treeShape(height, relativeY);
      if (treeShape >= 0.0F)
        for (int i = 0; i < clustersPerY; i++) {
          double widthScale = 1.0D;
          double radius = 1.0D * (double)treeShape * ((double)random.nextFloat() + 0.328D);
          double angle = (double)(random.nextFloat() * 2.0F) * Math.PI;
          double x = radius * Math.sin(angle) + 0.5D;
          double z = radius * Math.cos(angle) + 0.5D;
          BlockPos checkStart = origin.offset(Mth.floor(x), relativeY - 1, Mth.floor(z));
          BlockPos checkEnd = checkStart.above(5);
          if (makeLimb(level, trunkSetter, random, checkStart, checkEnd, false, config)) {
            int dx = origin.getX() - checkStart.getX();
            int dz = origin.getZ() - checkStart.getZ();
            double branchHeight = (double)checkStart.getY() - Math.sqrt((double)(dx * dx + dz * dz)) * 0.381D;
            int branchTop = (branchHeight > (double)trunkTop) ? trunkTop : (int)branchHeight;
            BlockPos checkBranchBase = new BlockPos(origin.getX(), branchTop, origin.getZ());
            if (makeLimb(level, trunkSetter, random, checkBranchBase, checkStart, false, config))
              foliageCoords.add(new FoliageCoords(checkStart, checkBranchBase.getY())); 
          } 
        }  
    } 
    makeLimb(level, trunkSetter, random, origin, origin.above(trunkHeight), true, config);
    makeBranches(level, trunkSetter, random, height, origin, foliageCoords, config);
    List<FoliagePlacer.FoliageAttachment> attachments = Lists.newArrayList();
    for (FoliageCoords foliageCoord : foliageCoords) {
      if (trimBranches(height, foliageCoord.getBranchBase() - origin.getY()))
        attachments.add(foliageCoord.attachment); 
    } 
    return attachments;
  }
  
  private boolean makeLimb(WorldGenLevel level, BiConsumer<BlockPos, BlockState> trunkSetter, RandomSource random, BlockPos startPos, BlockPos endPos, boolean doPlace, TreeConfiguration config) {
    if (!doPlace && Objects.equals(startPos, endPos))
      return true; 
    BlockPos delta = endPos.offset(-startPos.getX(), -startPos.getY(), -startPos.getZ());
    int steps = getSteps(delta);
    float dx = (float)delta.getX() / (float)steps;
    float dy = (float)delta.getY() / (float)steps;
    float dz = (float)delta.getZ() / (float)steps;
    for (int i = 0; i <= steps; i++) {
      BlockPos blockPos = startPos.offset(Mth.floor(0.5F + (float)i * dx), Mth.floor(0.5F + (float)i * dy), Mth.floor(0.5F + (float)i * dz));
      if (doPlace) {
        placeLog(level, trunkSetter, random, blockPos, config, state -> state.trySetValue(RotatedPillarBlock.AXIS, getLogAxis(startPos, blockPos)));
      } else if (!isFree(level, blockPos)) {
        return false;
      } 
    } 
    return true;
  }
  
  private int getSteps(BlockPos pos) {
    int absX = Mth.abs(pos.getX());
    int absY = Mth.abs(pos.getY());
    int absZ = Mth.abs(pos.getZ());
    return Math.max(absX, Math.max(absY, absZ));
  }
  
  private Direction.Axis getLogAxis(BlockPos startPos, BlockPos blockPos) {
    Direction.Axis axis = Direction.Axis.Y;
    int xdiff = Math.abs(blockPos.getX() - startPos.getX());
    int zdiff = Math.abs(blockPos.getZ() - startPos.getZ());
    int maxdiff = Math.max(xdiff, zdiff);
    if (maxdiff > 0)
      if (xdiff == maxdiff) {
        axis = Direction.Axis.X;
      } else {
        axis = Direction.Axis.Z;
      }  
    return axis;
  }
  
  private boolean trimBranches(int height, int localY) {
    return ((double)localY >= (double)height * 0.2D);
  }
  
  private void makeBranches(WorldGenLevel level, BiConsumer<BlockPos, BlockState> trunkSetter, RandomSource random, int height, BlockPos origin, List<FoliageCoords> foliageCoords, TreeConfiguration config) {
    for (FoliageCoords endCoord : foliageCoords) {
      int branchBase = endCoord.getBranchBase();
      BlockPos baseCoord = new BlockPos(origin.getX(), branchBase, origin.getZ());
      if (!baseCoord.equals(endCoord.attachment.pos()) && trimBranches(height, branchBase - origin.getY()))
        makeLimb(level, trunkSetter, random, baseCoord, endCoord.attachment.pos(), true, config); 
    } 
  }
  
  private static float treeShape(int height, int y) {
    if ((float)y < (float)height * 0.3F)
      return -1.0F; 
    float radius = (float)height / 2.0F;
    float adjacent = radius - (float)y;
    float distance = Mth.sqrt(radius * radius - adjacent * adjacent);
    if (adjacent == 0.0F) {
      distance = radius;
    } else if (Math.abs(adjacent) >= radius) {
      return 0.0F;
    } 
    return distance * 0.5F;
  }
  
  private static class FoliageCoords {
    private final FoliagePlacer.FoliageAttachment attachment;
    
    private final int branchBase;
    
    public FoliageCoords(BlockPos pos, int branchBase) {
      this.attachment = new FoliagePlacer.FoliageAttachment(pos, 0, false);
      this.branchBase = branchBase;
    }
    
    public int getBranchBase() {
      return this.branchBase;
    }
  }
}
