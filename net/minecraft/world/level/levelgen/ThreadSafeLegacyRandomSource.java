package net.minecraft.world.level.levelgen;

import java.util.concurrent.atomic.AtomicLong;
import net.minecraft.util.RandomSource;

@Deprecated
public class ThreadSafeLegacyRandomSource implements BitRandomSource {
  private static final int MODULUS_BITS = 48;
  
  private static final long MODULUS_MASK = 281474976710655L;
  
  private static final long MULTIPLIER = 25214903917L;
  
  private static final long INCREMENT = 11L;
  
  private final AtomicLong seed = new AtomicLong();
  
  private final MarsagliaPolarGaussian gaussianSource = new MarsagliaPolarGaussian(this);
  
  public ThreadSafeLegacyRandomSource(long seed) {
    setSeed(seed);
  }
  
  public RandomSource fork() {
    return new ThreadSafeLegacyRandomSource(nextLong());
  }
  
  public PositionalRandomFactory forkPositional() {
    return new LegacyRandomSource.LegacyPositionalRandomFactory(nextLong());
  }
  
  public void setSeed(long seed) {
    this.seed.set((seed ^ 0x5DEECE66DL) & 0xFFFFFFFFFFFFL);
  }
  
  public int next(int bits) {
    while (true) {
      long oldSeed = this.seed.get();
      long nextSeed = oldSeed * 25214903917L + 11L & 0xFFFFFFFFFFFFL;
      if (this.seed.compareAndSet(oldSeed, nextSeed))
        return (int)(nextSeed >>> 48 - bits); 
    } 
  }
  
  public double nextGaussian() {
    return this.gaussianSource.nextGaussian();
  }
}
