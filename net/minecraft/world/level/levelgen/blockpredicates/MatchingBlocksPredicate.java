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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public class MatchingBlocksPredicate extends StateTestingPredicate {
  public static final MapCodec<MatchingBlocksPredicate> CODEC = RecordCodecBuilder.mapCodec(i -> stateTestingCodec(i).and(
        (App)RegistryCodecs.homogeneousList((ResourceKey)Registries.BLOCK).fieldOf("blocks").forGetter(c -> c.blocks))
      .apply((Applicative)i, MatchingBlocksPredicate::new));
  
  private final HolderSet<Block> blocks;
  
  public MatchingBlocksPredicate(Vec3i offset, HolderSet<Block> blocks) {
    super(offset);
    this.blocks = blocks;
  }
  
  protected boolean test(BlockState state) {
    return state.is(this.blocks);
  }
  
  public BlockPredicateType<?> type() {
    return BlockPredicateType.MATCHING_BLOCKS;
  }
}
