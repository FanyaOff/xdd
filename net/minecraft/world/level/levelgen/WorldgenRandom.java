package net.minecraft.world.level.levelgen;

import java.util.function.LongFunction;
import net.minecraft.util.RandomSource;

public class WorldgenRandom extends LegacyRandomSource {
  private final RandomSource randomSource;
  
  private int count;
  
  public WorldgenRandom(RandomSource randomSource) {
    super(0L);
    this.randomSource = randomSource;
  }
  
  public int getCount() {
    return this.count;
  }
  
  public RandomSource fork() {
    return this.randomSource.fork();
  }
  
  public PositionalRandomFactory forkPositional() {
    return this.randomSource.forkPositional();
  }
  
  public int next(int bits) {
    this.count++;
    RandomSource randomSource = this.randomSource;
    if (randomSource instanceof LegacyRandomSource) {
      LegacyRandomSource legacyRandomSource = (LegacyRandomSource)randomSource;
      return legacyRandomSource.next(bits);
    } 
    return (int)(this.randomSource.nextLong() >>> 64 - bits);
  }
  
  public synchronized void setSeed(long seed) {
    if (this.randomSource == null)
      return; 
    this.randomSource.setSeed(seed);
  }
  
  public long setDecorationSeed(long seed, int chunkX, int chunkZ) {
    setSeed(seed);
    long xScale = nextLong() | 0x1L;
    long zScale = nextLong() | 0x1L;
    long result = (long)chunkX * xScale + (long)chunkZ * zScale ^ seed;
    setSeed(result);
    return result;
  }
  
  public void setFeatureSeed(long seed, int index, int step) {
    long result = seed + (long)index + (long)(10000 * step);
    setSeed(result);
  }
  
  public void setLargeFeatureSeed(long seed, int chunkX, int chunkZ) {
    setSeed(seed);
    long xScale = nextLong();
    long zScale = nextLong();
    long result = (long)chunkX * xScale ^ (long)chunkZ * zScale ^ seed;
    setSeed(result);
  }
  
  public void setLargeFeatureWithSalt(long seed, int x, int z, int blend) {
    long result = (long)x * 341873128712L + (long)z * 132897987541L + seed + (long)blend;
    setSeed(result);
  }
  
  public static RandomSource seedSlimeChunk(int x, int z, long seed, long salt) {
    return RandomSource.createThreadLocalInstance(seed + (long)(x * x * 4987142) + (long)(x * 5947611) + (long)(z * z) * 4392871L + (long)(z * 389711) ^ salt);
  }
  
  public enum Algorithm {
    LEGACY(LegacyRandomSource::new),
    XOROSHIRO(XoroshiroRandomSource::new);
    
    private final LongFunction<RandomSource> constructor;
    
    Algorithm(LongFunction<RandomSource> constructor) {
      this.constructor = constructor;
    }
    
    public RandomSource newInstance(long seed) {
      return this.constructor.apply(seed);
    }
  }
}
