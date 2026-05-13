package net.minecraft.world.level.levelgen.blockpredicates;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.function.BiFunction;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public class MatchingBlockTagPredicate extends StateTestingPredicate {
  public static final MapCodec<MatchingBlockTagPredicate> CODEC = RecordCodecBuilder.mapCodec(i -> stateTestingCodec(i).and(
        (App)TagKey.codec((ResourceKey)Registries.BLOCK).fieldOf("tag").forGetter(c -> c.tag))
      .apply((Applicative)i, MatchingBlockTagPredicate::new));
  
  private final TagKey<Block> tag;
  
  protected MatchingBlockTagPredicate(Vec3i offset, TagKey<Block> tag) {
    super(offset);
    this.tag = tag;
  }
  
  protected boolean test(BlockState state) {
    return state.is(this.tag);
  }
  
  public BlockPredicateType<?> type() {
    return BlockPredicateType.MATCHING_BLOCK_TAG;
  }
}
