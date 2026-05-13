package net.minecraft.world.level.biome;

import com.google.common.hash.Hashing;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.util.LinearCongruentialGenerator;
import net.minecraft.util.Mth;

public class BiomeManager {
  public static final int CHUNK_CENTER_QUART = QuartPos.fromBlock(8);
  
  private static final int ZOOM_BITS = 2;
  
  private static final int ZOOM = 4;
  
  private static final int ZOOM_MASK = 3;
  
  private final NoiseBiomeSource noiseBiomeSource;
  
  private final long biomeZoomSeed;
  
  public BiomeManager(NoiseBiomeSource noiseBiomeSource, long seed) {
    this.noiseBiomeSource = noiseBiomeSource;
    this.biomeZoomSeed = seed;
  }
  
  public static long obfuscateSeed(long seed) {
    return Hashing.sha256().hashLong(seed).asLong();
  }
  
  public BiomeManager withDifferentSource(NoiseBiomeSource biomeSource) {
    return new BiomeManager(biomeSource, this.biomeZoomSeed);
  }
  
  public Holder<Biome> getBiome(BlockPos pos) {
    int absX = pos.getX() - 2;
    int absY = pos.getY() - 2;
    int absZ = pos.getZ() - 2;
    int parentX = absX >> 2;
    int parentY = absY >> 2;
    int parentZ = absZ >> 2;
    double fractX = (double)(absX & 0x3) / 4.0D;
    double fractY = (double)(absY & 0x3) / 4.0D;
    double fractZ = (double)(absZ & 0x3) / 4.0D;
    int minI = 0;
    double minFiddledDistance = Double.POSITIVE_INFINITY;
    for (int i = 0; i < 8; i++) {
      boolean xEven = ((i & 0x4) == 0);
      boolean yEven = ((i & 0x2) == 0);
      boolean zEven = ((i & 0x1) == 0);
      int cornerX = xEven ? parentX : (parentX + 1);
      int cornerY = yEven ? parentY : (parentY + 1);
      int cornerZ = zEven ? parentZ : (parentZ + 1);
      double distanceX = xEven ? fractX : (fractX - 1.0D);
      double distanceY = yEven ? fractY : (fractY - 1.0D);
      double distanceZ = zEven ? fractZ : (fractZ - 1.0D);
      double next = getFiddledDistance(this.biomeZoomSeed, cornerX, cornerY, cornerZ, distanceX, distanceY, distanceZ);
      if (minFiddledDistance > next) {
        minI = i;
        minFiddledDistance = next;
      } 
    } 
    int biomeX = ((minI & 0x4) == 0) ? parentX : (parentX + 1);
    int biomeY = ((minI & 0x2) == 0) ? parentY : (parentY + 1);
    int biomeZ = ((minI & 0x1) == 0) ? parentZ : (parentZ + 1);
    return this.noiseBiomeSource.getNoiseBiome(biomeX, biomeY, biomeZ);
  }
  
  public Holder<Biome> getNoiseBiomeAtPosition(double x, double y, double z) {
    int quartX = QuartPos.fromBlock(Mth.floor(x));
    int quartY = QuartPos.fromBlock(Mth.floor(y));
    int quartZ = QuartPos.fromBlock(Mth.floor(z));
    return getNoiseBiomeAtQuart(quartX, quartY, quartZ);
  }
  
  public Holder<Biome> getNoiseBiomeAtPosition(BlockPos blockPos) {
    int quartX = QuartPos.fromBlock(blockPos.getX());
    int quartY = QuartPos.fromBlock(blockPos.getY());
    int quartZ = QuartPos.fromBlock(blockPos.getZ());
    return getNoiseBiomeAtQuart(quartX, quartY, quartZ);
  }
  
  public Holder<Biome> getNoiseBiomeAtQuart(int quartX, int quartY, int quartZ) {
    return this.noiseBiomeSource.getNoiseBiome(quartX, quartY, quartZ);
  }
  
  private static double getFiddledDistance(long seed, int xRandom, int yRandom, int zRandom, double distanceX, double distanceY, double distanceZ) {
    long rval = seed;
    rval = LinearCongruentialGenerator.next(rval, (long)xRandom);
    rval = LinearCongruentialGenerator.next(rval, (long)yRandom);
    rval = LinearCongruentialGenerator.next(rval, (long)zRandom);
    rval = LinearCongruentialGenerator.next(rval, (long)xRandom);
    rval = LinearCongruentialGenerator.next(rval, (long)yRandom);
    rval = LinearCongruentialGenerator.next(rval, (long)zRandom);
    double fiddleX = getFiddle(rval);
    rval = LinearCongruentialGenerator.next(rval, seed);
    double fiddleY = getFiddle(rval);
    rval = LinearCongruentialGenerator.next(rval, seed);
    double fiddleZ = getFiddle(rval);
    return Mth.square(distanceZ + fiddleZ) + Mth.square(distanceY + fiddleY) + Mth.square(distanceX + fiddleX);
  }
  
  private static double getFiddle(long rval) {
    double uniform = (double)Math.floorMod(rval >> 24L, 1024) / 1024.0D;
    return (uniform - 0.5D) * 0.9D;
  }
  
  public static interface NoiseBiomeSource {
    Holder<Biome> getNoiseBiome(int param1Int1, int param1Int2, int param1Int3);
  }
}
