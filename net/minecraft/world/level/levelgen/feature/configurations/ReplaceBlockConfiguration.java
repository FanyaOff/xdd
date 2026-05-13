package net.minecraft.world.level.levelgen.feature.configurations;

import com.google.common.collect.ImmutableList;
import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.function.Function;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockStateMatchTest;

public class ReplaceBlockConfiguration implements FeatureConfiguration {
  public static final Codec<ReplaceBlockConfiguration> CODEC = RecordCodecBuilder.create(i -> i.group(
        (App)Codec.list(OreConfiguration.TargetBlockState.CODEC).fieldOf("targets").forGetter(c -> c.targetStates))
      .apply((Applicative)i, ReplaceBlockConfiguration::new));
  
  public final List<OreConfiguration.TargetBlockState> targetStates;
  
  public ReplaceBlockConfiguration(BlockState targetState, BlockState state) {
    this((List<OreConfiguration.TargetBlockState>)ImmutableList.of(OreConfiguration.target(new BlockStateMatchTest(targetState), state)));
  }
  
  public ReplaceBlockConfiguration(List<OreConfiguration.TargetBlockState> targetBlockStates) {
    this.targetStates = targetBlockStates;
  }
}
