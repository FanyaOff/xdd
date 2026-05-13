package net.minecraft.world.level.levelgen.feature;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

public class BasaltPillarFeature extends Feature<NoneFeatureConfiguration> {
  public BasaltPillarFeature(Codec<NoneFeatureConfiguration> codec) {
    super(codec);
  }
  
  public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
    BlockPos origin = context.origin();
    WorldGenLevel level = context.level();
    RandomSource random = context.random();
    if (!level.isEmptyBlock(origin) || level.isEmptyBlock(origin.above()))
      return false; 
    BlockPos.MutableBlockPos pos = origin.mutable();
    BlockPos.MutableBlockPos tmpPos = origin.mutable();
    boolean placeNorthHangoff = true;
    boolean placeSouthHangoff = true;
    boolean placeWestHangoff = true;
    boolean placeEastHangoff = true;
    while (level.isEmptyBlock(pos)) {
      if (level.isOutsideBuildHeight(pos))
        return true; 
      level.setBlock(pos, Blocks.BASALT.defaultBlockState(), 2);
      placeNorthHangoff = (placeNorthHangoff && placeHangOff(level, random, tmpPos.setWithOffset(pos, Direction.NORTH)));
      placeSouthHangoff = (placeSouthHangoff && placeHangOff(level, random, tmpPos.setWithOffset(pos, Direction.SOUTH)));
      placeWestHangoff = (placeWestHangoff && placeHangOff(level, random, tmpPos.setWithOffset(pos, Direction.WEST)));
      placeEastHangoff = (placeEastHangoff && placeHangOff(level, random, tmpPos.setWithOffset(pos, Direction.EAST)));
      pos.move(Direction.DOWN);
    } 
    pos.move(Direction.UP);
    placeBaseHangOff(level, random, tmpPos.setWithOffset(pos, Direction.NORTH));
    placeBaseHangOff(level, random, tmpPos.setWithOffset(pos, Direction.SOUTH));
    placeBaseHangOff(level, random, tmpPos.setWithOffset(pos, Direction.WEST));
    placeBaseHangOff(level, random, tmpPos.setWithOffset(pos, Direction.EAST));
    pos.move(Direction.DOWN);
    BlockPos.MutableBlockPos basePos = new BlockPos.MutableBlockPos();
    for (int dx = -3; dx < 4; dx++) {
      for (int dz = -3; dz < 4; dz++) {
        int probability = Mth.abs(dx) * Mth.abs(dz);
        if (random.nextInt(10) < 10 - probability) {
          basePos.set(pos.offset(dx, 0, dz));
          int maxDrop = 3;
          while (level.isEmptyBlock(tmpPos.setWithOffset(basePos, Direction.DOWN))) {
            basePos.move(Direction.DOWN);
            maxDrop--;
            if (maxDrop <= 0)
              break; 
          } 
          if (!level.isEmptyBlock(tmpPos.setWithOffset(basePos, Direction.DOWN)))
            level.setBlock(basePos, Blocks.BASALT.defaultBlockState(), 2); 
        } 
      } 
    } 
    return true;
  }
  
  private void placeBaseHangOff(LevelAccessor level, RandomSource random, BlockPos pos) {
    if (random.nextBoolean())
      level.setBlock(pos, Blocks.BASALT.defaultBlockState(), 2); 
  }
  
  private boolean placeHangOff(LevelAccessor level, RandomSource random, BlockPos hangOffPos) {
    if (random.nextInt(10) != 0) {
      level.setBlock(hangOffPos, Blocks.BASALT.defaultBlockState(), 2);
      return true;
    } 
    return false;
  }
}
