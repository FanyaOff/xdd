package net.minecraft.world.level.levelgen.structure.templatesystem;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public class TagMatchTest extends RuleTest {
  public static final MapCodec<TagMatchTest> CODEC = TagKey.codec((ResourceKey)Registries.BLOCK).fieldOf("tag").xmap(TagMatchTest::new, t -> t.tag);
  
  private final TagKey<Block> tag;
  
  public TagMatchTest(TagKey<Block> tag) {
    this.tag = tag;
  }
  
  public boolean test(BlockState blockState, RandomSource random) {
    return blockState.is(this.tag);
  }
  
  protected RuleTestType<?> getType() {
    return RuleTestType.TAG_TEST;
  }
}
