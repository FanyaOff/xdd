package net.minecraft.world.level.levelgen;

import net.minecraft.util.RandomSource;

public interface BitRandomSource extends RandomSource {
  public static final float FLOAT_MULTIPLIER = 5.9604645E-8F;
  
  public static final double DOUBLE_MULTIPLIER = 1.1102230246251565E-16D;
  
  int next(int paramInt);
  
  default int nextInt() {
    return next(32);
  }
  
  default int nextInt(int bound) {
    if (bound <= 0)
      throw new IllegalArgumentException("Bound must be positive"); 
    if ((bound & bound - 1) == 0)
      return (int)((long)bound * (long)next(31) >> 31L); 
    while (true) {
      int sample = next(31);
      int modulo = sample % bound;
      if (sample - modulo + bound - 1 >= 0)
        return modulo; 
    } 
  }
  
  default long nextLong() {
    int upper = next(32);
    int lower = next(32);
    long shifted = (long)upper << 32L;
    return shifted + (long)lower;
  }
  
  default boolean nextBoolean() {
    return (next(1) != 0);
  }
  
  default float nextFloat() {
    return (float)next(24) * 5.9604645E-8F;
  }
  
  default double nextDouble() {
    int upper = next(26);
    int lower = next(27);
    long combined = ((long)upper << 27L) + (long)lower;
    return (double)combined * 1.1102230246251565E-16D;
  }
}
