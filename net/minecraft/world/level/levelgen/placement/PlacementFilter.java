package net.minecraft.world.level.levelgen.placement;

import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;

public abstract class PlacementFilter extends PlacementModifier {
  public final Stream<BlockPos> getPositions(PlacementContext context, RandomSource random, BlockPos origin) {
    if (shouldPlace(context, random, origin))
      return Stream.of(origin); 
    return Stream.of();
  }
  
  protected abstract boolean shouldPlace(PlacementContext paramPlacementContext, RandomSource paramRandomSource, BlockPos paramBlockPos);
}
