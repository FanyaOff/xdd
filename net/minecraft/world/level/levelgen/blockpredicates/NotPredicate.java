package net.minecraft.world.level.levelgen.blockpredicates;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;

public class NotPredicate implements BlockPredicate {
  public static final MapCodec<NotPredicate> CODEC = RecordCodecBuilder.mapCodec(i -> i.group((App)
        BlockPredicate.CODEC.fieldOf("predicate").forGetter(p -> p.predicate))
      .apply((Applicative)i, NotPredicate::new));
  
  private final BlockPredicate predicate;
  
  public NotPredicate(BlockPredicate predicate) {
    this.predicate = predicate;
  }
  
  public boolean test(WorldGenLevel level, BlockPos origin) {
    return !this.predicate.test(level, origin);
  }
  
  public BlockPredicateType<?> type() {
    return BlockPredicateType.NOT;
  }
}
