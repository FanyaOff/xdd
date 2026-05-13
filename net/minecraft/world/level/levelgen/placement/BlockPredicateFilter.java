package net.minecraft.world.level.levelgen.placement;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate;

public class BlockPredicateFilter extends PlacementFilter {
  public static final MapCodec<BlockPredicateFilter> CODEC = RecordCodecBuilder.mapCodec(i -> i.group((App)
        BlockPredicate.CODEC.fieldOf("predicate").forGetter(c -> c.predicate))
      .apply((Applicative)i, BlockPredicateFilter::new));
  
  private final BlockPredicate predicate;
  
  private BlockPredicateFilter(BlockPredicate predicate) {
    this.predicate = predicate;
  }
  
  public static BlockPredicateFilter forPredicate(BlockPredicate predicate) {
    return new BlockPredicateFilter(predicate);
  }
  
  protected boolean shouldPlace(PlacementContext context, RandomSource random, BlockPos origin) {
    return this.predicate.test(context.getLevel(), origin);
  }
  
  public PlacementModifierType<?> type() {
    return PlacementModifierType.BLOCK_PREDICATE_FILTER;
  }
}
