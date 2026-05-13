package net.minecraft.world.level.levelgen.feature.configurations;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.datafixers.util.Function3;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.util.valueproviders.IntProviders;
import net.minecraft.world.level.block.state.BlockState;

public class ReplaceSphereConfiguration implements FeatureConfiguration {
  public static final Codec<ReplaceSphereConfiguration> CODEC = RecordCodecBuilder.create(i -> i.group((App)
        BlockState.CODEC.fieldOf("target").forGetter(c -> c.targetState), (App)
        BlockState.CODEC.fieldOf("state").forGetter(c -> c.replaceState), 
        (App)IntProviders.codec(0, 12).fieldOf("radius").forGetter(c -> c.radius))
      .apply((Applicative)i, ReplaceSphereConfiguration::new));
  
  public final BlockState targetState;
  
  public final BlockState replaceState;
  
  private final IntProvider radius;
  
  public ReplaceSphereConfiguration(BlockState targetState, BlockState replaceState, IntProvider radius) {
    this.targetState = targetState;
    this.replaceState = replaceState;
    this.radius = radius;
  }
  
  public IntProvider radius() {
    return this.radius;
  }
}
