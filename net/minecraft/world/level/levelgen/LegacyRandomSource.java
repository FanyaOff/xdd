package net.minecraft.world.level.levelgen;

import com.google.common.annotations.VisibleForTesting;
import java.util.concurrent.atomic.AtomicLong;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.ThreadingDetector;

public class LegacyRandomSource implements BitRandomSource {
  private static final int MODULUS_BITS = 48;
  
  private static final long MODULUS_MASK = 281474976710655L;
  
  private static final long MULTIPLIER = 25214903917L;
  
  private static final long INCREMENT = 11L;
  
  private final AtomicLong seed = new AtomicLong();
  
  private final MarsagliaPolarGaussian gaussianSource = new MarsagliaPolarGaussian(this);
  
  public LegacyRandomSource(long seed) {
    setSeed(seed);
  }
  
  public RandomSource fork() {
    return new LegacyRandomSource(nextLong());
  }
  
  public PositionalRandomFactory forkPositional() {
    return new LegacyPositionalRandomFactory(nextLong());
  }
  
  public void setSeed(long seed) {
    if (!this.seed.compareAndSet(this.seed.get(), (seed ^ 0x5DEECE66DL) & 0xFFFFFFFFFFFFL))
      throw ThreadingDetector.makeThreadingException("LegacyRandomSource", null); 
    this.gaussianSource.reset();
  }
  
  public int next(int bits) {
    long oldSeed = this.seed.get();
    long newSeed = oldSeed * 25214903917L + 11L & 0xFFFFFFFFFFFFL;
    if (!this.seed.compareAndSet(oldSeed, newSeed))
      throw ThreadingDetector.makeThreadingException("LegacyRandomSource", null); 
    return (int)(newSeed >> 48 - bits);
  }
  
  public double nextGaussian() {
    return this.gaussianSource.nextGaussian();
  }
  
  public static class LegacyPositionalRandomFactory implements PositionalRandomFactory {
    private final long seed;
    
    public LegacyPositionalRandomFactory(long seed) {
      this.seed = seed;
    }
    
    public RandomSource at(int x, int y, int z) {
      long positionalSeed = Mth.getSeed(x, y, z);
      long randomSeed = positionalSeed ^ this.seed;
      return new LegacyRandomSource(randomSeed);
    }
    
    public RandomSource fromHashOf(String name) {
      int positionalSeed = name.hashCode();
      return new LegacyRandomSource((long)positionalSeed ^ this.seed);
    }
    
    public RandomSource fromSeed(long seed) {
      return new LegacyRandomSource(seed);
    }
    
    @VisibleForTesting
    public void parityConfigString(StringBuilder sb) {
      sb.append("LegacyPositionalRandomFactory{").append(this.seed).append("}");
    }
  }
}
