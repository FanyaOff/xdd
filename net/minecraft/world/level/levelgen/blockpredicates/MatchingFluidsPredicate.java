package net.minecraft.world.level.levelgen.blockpredicates;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.function.BiFunction;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;

public class MatchingFluidsPredicate extends StateTestingPredicate {
  public static final MapCodec<MatchingFluidsPredicate> CODEC = RecordCodecBuilder.mapCodec(i -> stateTestingCodec(i).and(
        (App)RegistryCodecs.homogeneousList((ResourceKey)Registries.FLUID).fieldOf("fluids").forGetter(c -> c.fluids))
      .apply((Applicative)i, MatchingFluidsPredicate::new));
  
  private final HolderSet<Fluid> fluids;
  
  public MatchingFluidsPredicate(Vec3i offset, HolderSet<Fluid> fluids) {
    super(offset);
    this.fluids = fluids;
  }
  
  protected boolean test(BlockState state) {
    return state.getFluidState().is(this.fluids);
  }
  
  public BlockPredicateType<?> type() {
    return BlockPredicateType.MATCHING_FLUIDS;
  }
}
