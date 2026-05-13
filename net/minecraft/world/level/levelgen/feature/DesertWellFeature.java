package net.minecraft.world.level.levelgen.feature;

import com.mojang.serialization.Codec;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.predicate.BlockStatePredicate;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;

public class DesertWellFeature extends Feature<NoneFeatureConfiguration> {
  private static final BlockStatePredicate IS_SAND = BlockStatePredicate.forBlock(Blocks.SAND);
  
  private final BlockState sand = Blocks.SAND.defaultBlockState();
  
  private final BlockState sandSlab = Blocks.SANDSTONE_SLAB.defaultBlockState();
  
  private final BlockState sandstone = Blocks.SANDSTONE.defaultBlockState();
  
  private final BlockState water = Blocks.WATER.defaultBlockState();
  
  public DesertWellFeature(Codec<NoneFeatureConfiguration> codec) {
    super(codec);
  }
  
  public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
    WorldGenLevel level = context.level();
    BlockPos origin = context.origin();
    origin = origin.above();
    while (level.isEmptyBlock(origin) && origin.getY() > level.getMinY() + 2)
      origin = origin.below(); 
    if (!IS_SAND.test(level.getBlockState(origin)))
      return false; 
    for (int ox = -2; ox <= 2; ox++) {
      for (int oz = -2; oz <= 2; oz++) {
        if (level.isEmptyBlock(origin.offset(ox, -1, oz)) && level.isEmptyBlock(origin.offset(ox, -2, oz)))
          return false; 
      } 
    } 
    for (int oy = -2; oy <= 0; oy++) {
      for (int m = -2; m <= 2; m++) {
        for (int oz = -2; oz <= 2; oz++)
          level.setBlock(origin.offset(m, oy, oz), this.sandstone, 2); 
      } 
    } 
    level.setBlock(origin, this.water, 2);
    for (Direction direction : (Iterable<Direction>)Direction.Plane.HORIZONTAL)
      level.setBlock(origin.relative(direction), this.water, 2); 
    BlockPos sandCenter = origin.below();
    level.setBlock(sandCenter, this.sand, 2);
    for (Direction direction : (Iterable<Direction>)Direction.Plane.HORIZONTAL)
      level.setBlock(sandCenter.relative(direction), this.sand, 2); 
    for (int k = -2; k <= 2; k++) {
      for (int oz = -2; oz <= 2; oz++) {
        if (k == -2 || k == 2 || oz == -2 || oz == 2)
          level.setBlock(origin.offset(k, 1, oz), this.sandstone, 2); 
      } 
    } 
    level.setBlock(origin.offset(2, 1, 0), this.sandSlab, 2);
    level.setBlock(origin.offset(-2, 1, 0), this.sandSlab, 2);
    level.setBlock(origin.offset(0, 1, 2), this.sandSlab, 2);
    level.setBlock(origin.offset(0, 1, -2), this.sandSlab, 2);
    for (int i = -1; i <= 1; i++) {
      for (int oz = -1; oz <= 1; oz++) {
        if (i == 0 && oz == 0) {
          level.setBlock(origin.offset(i, 4, oz), this.sandstone, 2);
        } else {
          level.setBlock(origin.offset(i, 4, oz), this.sandSlab, 2);
        } 
      } 
    } 
    for (int j = 1; j <= 3; j++) {
      level.setBlock(origin.offset(-1, j, -1), this.sandstone, 2);
      level.setBlock(origin.offset(-1, j, 1), this.sandstone, 2);
      level.setBlock(origin.offset(1, j, -1), this.sandstone, 2);
      level.setBlock(origin.offset(1, j, 1), this.sandstone, 2);
    } 
    BlockPos waterCenter = origin;
    List<BlockPos> waterPositions = List.of(waterCenter, waterCenter.east(), waterCenter.south(), waterCenter.west(), waterCenter.north());
    RandomSource random = context.random();
    placeSusSand(level, Util.<BlockPos>getRandom(waterPositions, random).below(1));
    placeSusSand(level, Util.<BlockPos>getRandom(waterPositions, random).below(2));
    return true;
  }
  
  private static void placeSusSand(WorldGenLevel level, BlockPos pos) {
    level.setBlock(pos, Blocks.SUSPICIOUS_SAND.defaultBlockState(), 3);
    level.<BrushableBlockEntity>getBlockEntity(pos, BlockEntityTypes.BRUSHABLE_BLOCK).ifPresent(e -> e.setLootTable(BuiltInLootTables.DESERT_WELL_ARCHAEOLOGY, pos.asLong()));
  }
}
