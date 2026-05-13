package net.minecraft.world.level.levelgen.feature.configurations;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.datafixers.util.Function5;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.FluidState;

public class SpringConfiguration implements FeatureConfiguration {
  public static final Codec<SpringConfiguration> CODEC = RecordCodecBuilder.create(i -> i.group((App)
        FluidState.CODEC.fieldOf("state").forGetter(c -> c.state), (App)
        Codec.BOOL.optionalFieldOf("requires_block_below", Boolean.valueOf(true)).forGetter(c -> c.requiresBlockBelow), (App)
        Codec.INT.optionalFieldOf("rock_count", Integer.valueOf(4)).forGetter(c -> c.rockCount), (App)
        Codec.INT.optionalFieldOf("hole_count", Integer.valueOf(1)).forGetter(c -> c.holeCount), 
        (App)RegistryCodecs.homogeneousList((ResourceKey)Registries.BLOCK).fieldOf("valid_blocks").forGetter(c -> c.validBlocks))
      .apply((Applicative)i, SpringConfiguration::new));
  
  public final FluidState state;
  
  public final boolean requiresBlockBelow;
  
  public final int rockCount;
  
  public final int holeCount;
  
  public final HolderSet<Block> validBlocks;
  
  public SpringConfiguration(FluidState state, boolean requiresBlockBelow, int rockCount, int holeCount, HolderSet<Block> validBlocks) {
    this.state = state;
    this.requiresBlockBelow = requiresBlockBelow;
    this.rockCount = rockCount;
    this.holeCount = holeCount;
    this.validBlocks = validBlocks;
  }
}
