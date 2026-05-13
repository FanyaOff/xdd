package net.minecraft.world.level.levelgen;

import net.minecraft.util.RandomSource;

public class SingleThreadedRandomSource implements BitRandomSource {
  private static final int MODULUS_BITS = 48;
  
  private static final long MODULUS_MASK = 281474976710655L;
  
  private static final long MULTIPLIER = 25214903917L;
  
  private static final long INCREMENT = 11L;
  
  private long seed;
  
  private MarsagliaPolarGaussian gaussianSource;
  
  public SingleThreadedRandomSource(long seed) {
    setSeed(seed);
  }
  
  public RandomSource fork() {
    return new SingleThreadedRandomSource(nextLong());
  }
  
  public PositionalRandomFactory forkPositional() {
    return new LegacyRandomSource.LegacyPositionalRandomFactory(nextLong());
  }
  
  public void setSeed(long seed) {
    this.seed = (seed ^ 0x5DEECE66DL) & 0xFFFFFFFFFFFFL;
    if (this.gaussianSource != null)
      this.gaussianSource.reset(); 
  }
  
  public int next(int bits) {
    long newSeed = this.seed * 25214903917L + 11L & 0xFFFFFFFFFFFFL;
    this.seed = newSeed;
    return (int)(newSeed >> 48 - bits);
  }
  
  public double nextGaussian() {
    if (this.gaussianSource == null)
      this.gaussianSource = new MarsagliaPolarGaussian(this); 
    return this.gaussianSource.nextGaussian();
  }
}
