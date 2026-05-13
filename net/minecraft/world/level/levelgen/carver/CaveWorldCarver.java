package net.minecraft.world.level.levelgen.carver;

import com.mojang.serialization.Codec;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.CarvingMask;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Aquifer;

public class CaveWorldCarver extends WorldCarver<CaveCarverConfiguration> {
  public CaveWorldCarver(Codec<CaveCarverConfiguration> configurationFactory) {
    super(configurationFactory);
  }
  
  public boolean isStartChunk(CaveCarverConfiguration configuration, RandomSource random) {
    return (random.nextFloat() <= configuration.probability);
  }
  
  public boolean carve(CarvingContext context, CaveCarverConfiguration configuration, ChunkAccess chunk, Function<BlockPos, Holder<Biome>> biomeGetter, RandomSource random, Aquifer aquifer, ChunkPos sourceChunkPos, CarvingMask mask) {
    int maxDistance = SectionPos.sectionToBlockCoord(getRange() * 2 - 1);
    int caveCount = random.nextInt(random.nextInt(random.nextInt(getCaveBound()) + 1) + 1);
    for (int cave = 0; cave < caveCount; cave++) {
      double x = (double)sourceChunkPos.getBlockX(random.nextInt(16));
      double y = (double)configuration.y.sample(random, context);
      double z = (double)sourceChunkPos.getBlockZ(random.nextInt(16));
      double horizontalRadiusMultiplier = (double)configuration.horizontalRadiusMultiplier.sample(random);
      double verticalRadiusMultiplier = (double)configuration.verticalRadiusMultiplier.sample(random);
      double floorLevel = (double)configuration.floorLevel.sample(random);
      WorldCarver.CarveSkipChecker skipChecker = (c, xd, yd, zd, worldY) -> shouldSkip(xd, yd, zd, floorLevel);
      int tunnels = 1;
      if (random.nextInt(4) == 0) {
        double yScale = (double)configuration.yScale.sample(random);
        float thickness = 1.0F + random.nextFloat() * 6.0F;
        createRoom(context, configuration, chunk, biomeGetter, aquifer, x, y, z, thickness, yScale, mask, skipChecker);
        tunnels += random.nextInt(4);
      } 
      for (int i = 0; i < tunnels; i++) {
        float horizontalRotation = random.nextFloat() * 6.2831855F;
        float verticalRotation = (random.nextFloat() - 0.5F) / 4.0F;
        float thickness = getThickness(random);
        int distance = maxDistance - random.nextInt(maxDistance / 4);
        int initialStep = 0;
        createTunnel(context, configuration, chunk, biomeGetter, random.nextLong(), aquifer, x, y, z, horizontalRadiusMultiplier, verticalRadiusMultiplier, thickness, horizontalRotation, verticalRotation, 0, distance, getYScale(), mask, skipChecker);
      } 
    } 
    return true;
  }
  
  protected int getCaveBound() {
    return 15;
  }
  
  protected float getThickness(RandomSource random) {
    float thickness = random.nextFloat() * 2.0F + random.nextFloat();
    if (random.nextInt(10) == 0)
      thickness *= random.nextFloat() * random.nextFloat() * 3.0F + 1.0F; 
    return thickness;
  }
  
  protected double getYScale() {
    return 1.0D;
  }
  
  protected void createRoom(CarvingContext context, CaveCarverConfiguration configuration, ChunkAccess chunk, Function<BlockPos, Holder<Biome>> biomeGetter, Aquifer aquifer, double x, double y, double z, float thickness, double yScale, CarvingMask mask, WorldCarver.CarveSkipChecker skipChecker) {
    double horizontalRadius = 1.5D + (double)(Mth.sin(1.5707963705062866D) * thickness);
    double verticalRadius = horizontalRadius * yScale;
    carveEllipsoid(context, configuration, chunk, biomeGetter, aquifer, x + 1.0D, y, z, horizontalRadius, verticalRadius, mask, skipChecker);
  }
  
  protected void createTunnel(CarvingContext context, CaveCarverConfiguration configuration, ChunkAccess chunk, Function<BlockPos, Holder<Biome>> biomeGetter, long tunnelSeed, Aquifer aquifer, double x, double y, double z, double horizontalRadiusMultiplier, double verticalRadiusMultiplier, float thickness, float horizontalRotation, float verticalRotation, int step, int dist, double yScale, CarvingMask mask, WorldCarver.CarveSkipChecker skipChecker) {
    RandomSource random = RandomSource.createThreadLocalInstance(tunnelSeed);
    int splitPoint = random.nextInt(dist / 2) + dist / 4;
    boolean steep = (random.nextInt(6) == 0);
    float yRota = 0.0F;
    float xRota = 0.0F;
    for (int currentStep = step; currentStep < dist; currentStep++) {
      double horizontalRadius = 1.5D + (double)(Mth.sin((double)(3.1415927F * (float)currentStep / (float)dist)) * thickness);
      double verticalRadius = horizontalRadius * yScale;
      float cosX = Mth.cos((double)verticalRotation);
      x += (double)(Mth.cos((double)horizontalRotation) * cosX);
      y += (double)Mth.sin((double)verticalRotation);
      z += (double)(Mth.sin((double)horizontalRotation) * cosX);
      verticalRotation *= steep ? 0.92F : 0.7F;
      verticalRotation += xRota * 0.1F;
      horizontalRotation += yRota * 0.1F;
      xRota *= 0.9F;
      yRota *= 0.75F;
      xRota += (random.nextFloat() - random.nextFloat()) * random.nextFloat() * 2.0F;
      yRota += (random.nextFloat() - random.nextFloat()) * random.nextFloat() * 4.0F;
      if (currentStep == splitPoint && thickness > 1.0F) {
        createTunnel(context, configuration, chunk, biomeGetter, random.nextLong(), aquifer, x, y, z, horizontalRadiusMultiplier, verticalRadiusMultiplier, random.nextFloat() * 0.5F + 0.5F, horizontalRotation - 1.5707964F, verticalRotation / 3.0F, currentStep, dist, 1.0D, mask, skipChecker);
        createTunnel(context, configuration, chunk, biomeGetter, random.nextLong(), aquifer, x, y, z, horizontalRadiusMultiplier, verticalRadiusMultiplier, random.nextFloat() * 0.5F + 0.5F, horizontalRotation + 1.5707964F, verticalRotation / 3.0F, currentStep, dist, 1.0D, mask, skipChecker);
        return;
      } 
      if (random.nextInt(4) != 0) {
        if (!canReach(chunk.getPos(), x, z, currentStep, dist, thickness))
          return; 
        carveEllipsoid(context, configuration, chunk, biomeGetter, aquifer, x, y, z, horizontalRadius * horizontalRadiusMultiplier, verticalRadius * verticalRadiusMultiplier, mask, skipChecker);
      } 
    } 
  }
  
  private static boolean shouldSkip(double xd, double yd, double zd, double floorLevel) {
    if (yd <= floorLevel)
      return true; 
    return (xd * xd + yd * yd + zd * zd >= 1.0D);
  }
}
