package net.minecraft.world.level.levelgen.blockpredicates;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;

public class WouldSurvivePredicate implements BlockPredicate {
  public static final MapCodec<WouldSurvivePredicate> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        (App)Vec3i.offsetCodec(16).optionalFieldOf("offset", Vec3i.ZERO).forGetter(c -> c.offset), (App)
        BlockState.CODEC.fieldOf("state").forGetter(c -> c.state))
      .apply((Applicative)i, WouldSurvivePredicate::new));
  
  private final Vec3i offset;
  
  private final BlockState state;
  
  protected WouldSurvivePredicate(Vec3i offset, BlockState state) {
    this.offset = offset;
    this.state = state;
  }
  
  public boolean test(WorldGenLevel level, BlockPos origin) {
    return this.state.canSurvive(level, origin.offset(this.offset));
  }
  
  public BlockPredicateType<?> type() {
    return BlockPredicateType.WOULD_SURVIVE;
  }
}
