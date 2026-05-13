package net.minecraft.world.level.levelgen.blockpredicates;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.function.Function;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.block.state.BlockState;

public class ReplaceablePredicate extends StateTestingPredicate {
  public static final MapCodec<ReplaceablePredicate> CODEC = RecordCodecBuilder.mapCodec(i -> stateTestingCodec(i).apply((Applicative)i, ReplaceablePredicate::new));
  
  public ReplaceablePredicate(Vec3i offset) {
    super(offset);
  }
  
  protected boolean test(BlockState state) {
    return state.canBeReplaced();
  }
  
  public BlockPredicateType<?> type() {
    return BlockPredicateType.REPLACEABLE;
  }
}
