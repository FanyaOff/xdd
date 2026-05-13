package net.minecraft.world.level.block;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.function.BiFunction;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

public class SulfurSpikeBlock extends SpeleothemBlock {
  public static final MapCodec<SulfurSpikeBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group((App)
        BlockState.CODEC.fieldOf("block_to_grow_on").forGetter(b -> b.blockToGrowOn), 
        (App)propertiesCodec())
      .apply((Applicative)i, SulfurSpikeBlock::new));
  
  public MapCodec<SulfurSpikeBlock> codec() {
    return CODEC;
  }
  
  public SulfurSpikeBlock(BlockState blockToGrowOn, BlockBehaviour.Properties properties) {
    super(blockToGrowOn, properties);
  }
  
  protected int getStalactiteLandingSound() {
    return 1052;
  }
}
