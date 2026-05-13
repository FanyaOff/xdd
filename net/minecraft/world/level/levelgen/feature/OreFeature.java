package net.minecraft.world.level.levelgen.feature;

import com.mojang.serialization.Codec;
import java.util.BitSet;
import java.util.Objects;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.BulkSectionAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;

public class OreFeature extends Feature<OreConfiguration> {
  public OreFeature(Codec<OreConfiguration> codec) {
    super(codec);
  }
  
  public boolean place(FeaturePlaceContext<OreConfiguration> context) {
    RandomSource random = context.random();
    BlockPos origin = context.origin();
    WorldGenLevel level = context.level();
    OreConfiguration config = context.config();
    float dir = random.nextFloat() * 3.1415927F;
    float spreadXY = (float)config.size / 8.0F;
    int maxRadius = Mth.ceil(((float)config.size / 16.0F * 2.0F + 1.0F) / 2.0F);
    double x0 = (double)origin.getX() + Math.sin((double)dir) * (double)spreadXY;
    double x1 = (double)origin.getX() - Math.sin((double)dir) * (double)spreadXY;
    double z0 = (double)origin.getZ() + Math.cos((double)dir) * (double)spreadXY;
    double z1 = (double)origin.getZ() - Math.cos((double)dir) * (double)spreadXY;
    int spreadY = 2;
    double y0 = (double)(origin.getY() + random.nextInt(3) - 2);
    double y1 = (double)(origin.getY() + random.nextInt(3) - 2);
    int xStart = origin.getX() - Mth.ceil(spreadXY) - maxRadius;
    int yStart = origin.getY() - 2 - maxRadius;
    int zStart = origin.getZ() - Mth.ceil(spreadXY) - maxRadius;
    int sizeXZ = 2 * (Mth.ceil(spreadXY) + maxRadius);
    int sizeY = 2 * (2 + maxRadius);
    for (int xprobe = xStart; xprobe <= xStart + sizeXZ; xprobe++) {
      for (int zprobe = zStart; zprobe <= zStart + sizeXZ; zprobe++) {
        if (yStart <= level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, xprobe, zprobe))
          return doPlace(level, random, config, x0, x1, z0, z1, y0, y1, xStart, yStart, zStart, sizeXZ, sizeY); 
      } 
    } 
    return false;
  }
  
  protected boolean doPlace(WorldGenLevel level, RandomSource random, OreConfiguration config, double x0, double x1, double z0, double z1, double y0, double y1, int xStart, int yStart, int zStart, int sizeXZ, int sizeY) {
    int placed = 0;
    BitSet tested = new BitSet(sizeXZ * sizeY * sizeXZ);
    BlockPos.MutableBlockPos orePos = new BlockPos.MutableBlockPos();
    int size = config.size;
    double[] data = new double[size * 4];
    for (int i = 0; i < size; i++) {
      float step = (float)i / (float)size;
      double xx = Mth.lerp((double)step, x0, x1);
      double yy = Mth.lerp((double)step, y0, y1);
      double zz = Mth.lerp((double)step, z0, z1);
      double ss = random.nextDouble() * (double)size / 16.0D;
      double r = ((double)(Mth.sin((double)(3.1415927F * step)) + 1.0F) * ss + 1.0D) / 2.0D;
      data[i * 4 + 0] = xx;
      data[i * 4 + 1] = yy;
      data[i * 4 + 2] = zz;
      data[i * 4 + 3] = r;
    } 
    for (int i1 = 0; i1 < size - 1; i1++) {
      if (data[i1 * 4 + 3] > 0.0D)
        for (int i2 = i1 + 1; i2 < size; i2++) {
          if (data[i2 * 4 + 3] > 0.0D) {
            double dx = data[i1 * 4 + 0] - data[i2 * 4 + 0];
            double dy = data[i1 * 4 + 1] - data[i2 * 4 + 1];
            double dz = data[i1 * 4 + 2] - data[i2 * 4 + 2];
            double dr = data[i1 * 4 + 3] - data[i2 * 4 + 3];
            if (dr * dr > dx * dx + dy * dy + dz * dz)
              if (dr > 0.0D) {
                data[i2 * 4 + 3] = -1.0D;
              } else {
                data[i1 * 4 + 3] = -1.0D;
              }  
          } 
        }  
    } 
    try (BulkSectionAccess sectionGetter = new BulkSectionAccess(level)) {
      for (int j = 0; j < size; j++) {
        double r = data[j * 4 + 3];
        if (r >= 0.0D) {
          double xx = data[j * 4 + 0];
          double yy = data[j * 4 + 1];
          double zz = data[j * 4 + 2];
          int xMin = Math.max(Mth.floor(xx - r), xStart);
          int yMin = Math.max(Mth.floor(yy - r), yStart);
          int zMin = Math.max(Mth.floor(zz - r), zStart);
          int xMax = Math.max(Mth.floor(xx + r), xMin);
          int yMax = Math.max(Mth.floor(yy + r), yMin);
          int zMax = Math.max(Mth.floor(zz + r), zMin);
          for (int x = xMin; x <= xMax; x++) {
            double xd = ((double)x + 0.5D - xx) / r;
            if (xd * xd < 1.0D)
              for (int y = yMin; y <= yMax; y++) {
                double yd = ((double)y + 0.5D - yy) / r;
                if (xd * xd + yd * yd < 1.0D)
                  for (int z = zMin; z <= zMax; z++) {
                    double zd = ((double)z + 0.5D - zz) / r;
                    if (xd * xd + yd * yd + zd * zd < 1.0D && 
                      !level.isOutsideBuildHeight(y)) {
                      int bitSetIndex = x - xStart + (y - yStart) * sizeXZ + (z - zStart) * sizeXZ * sizeY;
                      if (!tested.get(bitSetIndex)) {
                        tested.set(bitSetIndex);
                        orePos.set(x, y, z);
                        if (level.ensureCanWrite(orePos)) {
                          LevelChunkSection section = sectionGetter.getSection(orePos);
                          if (section != null) {
                            int sectionRelativeX = SectionPos.sectionRelative(x);
                            int sectionRelativeY = SectionPos.sectionRelative(y);
                            int sectionRelativeZ = SectionPos.sectionRelative(z);
                            BlockState blockState = section.getBlockState(sectionRelativeX, sectionRelativeY, sectionRelativeZ);
                            for (OreConfiguration.TargetBlockState targetState : config.targetStates) {
                              Objects.requireNonNull(sectionGetter);
                              if (canPlaceOre(blockState, sectionGetter::getBlockState, random, config, targetState, orePos)) {
                                section.setBlockState(sectionRelativeX, sectionRelativeY, sectionRelativeZ, targetState.state, false);
                                placed++;
                                break;
                              } 
                            } 
                          } 
                        } 
                      } 
                    } 
                  }  
              }  
          } 
        } 
      } 
    } 
    return (placed > 0);
  }
  
  public static boolean canPlaceOre(BlockState orePosState, Function<BlockPos, BlockState> blockGetter, RandomSource random, OreConfiguration config, OreConfiguration.TargetBlockState targetState, BlockPos.MutableBlockPos orePos) {
    if (!targetState.target.test(orePosState, random))
      return false; 
    if (shouldSkipAirCheck(random, config.discardChanceOnAirExposure))
      return true; 
    return !isAdjacentToAir(blockGetter, orePos);
  }
  
  protected static boolean shouldSkipAirCheck(RandomSource random, float discardChanceOnAirExposure) {
    if (discardChanceOnAirExposure <= 0.0F)
      return true; 
    if (discardChanceOnAirExposure >= 1.0F)
      return false; 
    return (random.nextFloat() >= discardChanceOnAirExposure);
  }
}
