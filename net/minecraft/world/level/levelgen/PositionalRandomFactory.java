package net.minecraft.world.level.levelgen;

import com.google.common.annotations.VisibleForTesting;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;

public interface PositionalRandomFactory {
  default RandomSource at(BlockPos pos) {
    return at(pos.getX(), pos.getY(), pos.getZ());
  }
  
  default RandomSource fromHashOf(Identifier name) {
    return fromHashOf(name.toString());
  }
  
  RandomSource fromHashOf(String paramString);
  
  RandomSource fromSeed(long paramLong);
  
  RandomSource at(int paramInt1, int paramInt2, int paramInt3);
  
  @VisibleForTesting
  void parityConfigString(StringBuilder paramStringBuilder);
}
