package net.minecraft.world.level.levelgen.blockpredicates;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.function.Function;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.block.state.BlockState;

@Deprecated
public class SolidPredicate extends StateTestingPredicate {
  public static final MapCodec<SolidPredicate> CODEC = RecordCodecBuilder.mapCodec(i -> stateTestingCodec(i).apply((Applicative)i, SolidPredicate::new));
  
  public SolidPredicate(Vec3i offset) {
    super(offset);
  }
  
  protected boolean test(BlockState state) {
    return state.isSolid();
  }
  
  public BlockPredicateType<?> type() {
    return BlockPredicateType.SOLID;
  }
}
