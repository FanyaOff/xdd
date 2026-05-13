package net.minecraft.world.level.levelgen.carver;

import com.mojang.serialization.Codec;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.CarvingMask;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Aquifer;

public class CanyonWorldCarver extends WorldCarver<CanyonCarverConfiguration> {
  public CanyonWorldCarver(Codec<CanyonCarverConfiguration> configurationFactory) {
    super(configurationFactory);
  }
  
  public boolean isStartChunk(CanyonCarverConfiguration configuration, RandomSource random) {
    return (random.nextFloat() <= configuration.probability);
  }
  
  public boolean carve(CarvingContext context, CanyonCarverConfiguration configuration, ChunkAccess chunk, Function<BlockPos, Holder<Biome>> biomeGetter, RandomSource random, Aquifer aquifer, ChunkPos sourceChunkPos, CarvingMask mask) {
    int maxDistance = (getRange() * 2 - 1) * 16;
    double x = (double)sourceChunkPos.getBlockX(random.nextInt(16));
    int y = configuration.y.sample(random, context);
    double z = (double)sourceChunkPos.getBlockZ(random.nextInt(16));
    float horizontalRotation = random.nextFloat() * 6.2831855F;
    float verticalRotation = configuration.verticalRotation.sample(random);
    double yScale = (double)configuration.yScale.sample(random);
    float thickness = configuration.shape.thickness.sample(random);
    int distance = (int)((float)maxDistance * configuration.shape.distanceFactor.sample(random));
    int initialStep = 0;
    doCarve(context, configuration, chunk, biomeGetter, random.nextLong(), aquifer, x, (double)y, z, thickness, horizontalRotation, verticalRotation, 0, distance, yScale, mask);
    return true;
  }
  
  private void doCarve(CarvingContext context, CanyonCarverConfiguration configuration, ChunkAccess chunk, Function<BlockPos, Holder<Biome>> biomeGetter, long tunnelSeed, Aquifer aquifer, double x, double y, double z, float thickness, float horizontalRotation, float verticalRotation, int step, int distance, double yScale, CarvingMask mask) {
    RandomSource random = RandomSource.createThreadLocalInstance(tunnelSeed);
    float[] widthFactorPerHeight = initWidthFactors(context, configuration, random);
    float yRota = 0.0F;
    float xRota = 0.0F;
    for (int currentStep = step; currentStep < distance; currentStep++) {
      double horizontalRadius = 1.5D + (double)(Mth.sin((double)((float)currentStep * 3.1415927F / (float)distance)) * thickness);
      double verticalRadius = horizontalRadius * yScale;
      horizontalRadius *= (double)configuration.shape.horizontalRadiusFactor.sample(random);
      verticalRadius = updateVerticalRadius(configuration, random, verticalRadius, (float)distance, (float)currentStep);
      float xc = Mth.cos((double)verticalRotation);
      float xs = Mth.sin((double)verticalRotation);
      x += (double)(Mth.cos((double)horizontalRotation) * xc);
      y += (double)xs;
      z += (double)(Mth.sin((double)horizontalRotation) * xc);
      verticalRotation *= 0.7F;
      verticalRotation += xRota * 0.05F;
      horizontalRotation += yRota * 0.05F;
      xRota *= 0.8F;
      yRota *= 0.5F;
      xRota += (random.nextFloat() - random.nextFloat()) * random.nextFloat() * 2.0F;
      yRota += (random.nextFloat() - random.nextFloat()) * random.nextFloat() * 4.0F;
      if (random.nextInt(4) != 0) {
        if (!canReach(chunk.getPos(), x, z, currentStep, distance, thickness))
          return; 
        carveEllipsoid(context, configuration, chunk, biomeGetter, aquifer, x, y, z, horizontalRadius, verticalRadius, mask, (context1, xd, yd, zd, y1) -> shouldSkip(context1, widthFactorPerHeight, xd, yd, zd, y1));
      } 
    } 
  }
  
  private float[] initWidthFactors(CarvingContext context, CanyonCarverConfiguration configuration, RandomSource random) {
    int depth = context.getGenDepth();
    float[] widthFactorPerHeight = new float[depth];
    float widthFactor = 1.0F;
    for (int yIndex = 0; yIndex < depth; yIndex++) {
      if (yIndex == 0 || random.nextInt(configuration.shape.widthSmoothness) == 0)
        widthFactor = 1.0F + random.nextFloat() * random.nextFloat(); 
      widthFactorPerHeight[yIndex] = widthFactor * widthFactor;
    } 
    return widthFactorPerHeight;
  }
  
  private double updateVerticalRadius(CanyonCarverConfiguration configuration, RandomSource random, double verticalRadius, float distance, float currentStep) {
    float verticalMultiplier = 1.0F - Mth.abs(0.5F - currentStep / distance) * 2.0F;
    float factor = configuration.shape.verticalRadiusDefaultFactor + configuration.shape.verticalRadiusCenterFactor * verticalMultiplier;
    return (double)factor * verticalRadius * (double)Mth.randomBetween(random, 0.75F, 1.0F);
  }
  
  private boolean shouldSkip(CarvingContext context, float[] widthFactorPerHeight, double xd, double yd, double zd, int y) {
    int yIndex = y - context.getMinGenY();
    return ((xd * xd + zd * zd) * (double)widthFactorPerHeight[yIndex - 1] + yd * yd / 6.0D >= 1.0D);
  }
}
