package net.minecraft.world.level.block;

import java.util.Collection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;

public interface SculkBehaviour {
  default byte getSculkSpreadDelay() {
    return 1;
  }
  
  default void onDischarged(LevelAccessor level, BlockState state, BlockPos pos, RandomSource random) {}
  
  default boolean depositCharge(LevelAccessor level, BlockPos pos, RandomSource random) {
    return false;
  }
  
  default boolean attemptSpreadVein(LevelAccessor level, BlockPos pos, BlockState state, Collection<Direction> facings, boolean postProcess) {
    return (((MultifaceSpreadeableBlock)Blocks.SCULK_VEIN).getSpreader().spreadAll(state, level, pos, postProcess) > 0L);
  }
  
  default boolean canChangeBlockStateOnSpread() {
    return true;
  }
  
  default int updateDecayDelay(int age) {
    return 1;
  }
  
  public static final SculkBehaviour DEFAULT = new SculkBehaviour() {
      public boolean attemptSpreadVein(LevelAccessor level, BlockPos pos, BlockState state, Collection<Direction> facings, boolean postProcess) {
        if (facings == null)
          return (((SculkVeinBlock)Blocks.SCULK_VEIN).getSameSpaceSpreader().spreadAll(level.getBlockState(pos), level, pos, postProcess) > 0L); 
        if (!facings.isEmpty()) {
          if (state.isAir() || state.getFluidState().is(Fluids.WATER))
            return SculkVeinBlock.regrow(level, pos, state, facings); 
          return false;
        } 
        return SculkBehaviour.super.attemptSpreadVein(level, pos, state, facings, postProcess);
      }
      
      public int attemptUseCharge(SculkSpreader.ChargeCursor cursor, LevelAccessor level, BlockPos originPos, RandomSource random, SculkSpreader spreader, boolean spreadVeins) {
        return (cursor.getDecayDelay() > 0) ? cursor.getCharge() : 0;
      }
      
      public int updateDecayDelay(int age) {
        return Math.max(age - 1, 0);
      }
    };
  
  int attemptUseCharge(SculkSpreader.ChargeCursor paramChargeCursor, LevelAccessor paramLevelAccessor, BlockPos paramBlockPos, RandomSource paramRandomSource, SculkSpreader paramSculkSpreader, boolean paramBoolean);
}
