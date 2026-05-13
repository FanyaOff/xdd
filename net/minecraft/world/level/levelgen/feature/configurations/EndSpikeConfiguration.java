package net.minecraft.world.level.levelgen.feature.configurations;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.datafixers.util.Function3;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.feature.EndSpikeFeature;

public class EndSpikeConfiguration implements FeatureConfiguration {
  public static final Codec<EndSpikeConfiguration> CODEC = RecordCodecBuilder.create(i -> i.group((App)
        Codec.BOOL.optionalFieldOf("crystal_invulnerable", Boolean.valueOf(false)).forGetter(c -> c.crystalInvulnerable), (App)
        EndSpikeFeature.EndSpike.CODEC.listOf().fieldOf("spikes").forGetter(c -> c.spikes), (App)
        BlockPos.CODEC.optionalFieldOf("crystal_beam_target").forGetter(c -> Optional.ofNullable(c.crystalBeamTarget)))
      .apply((Applicative)i, EndSpikeConfiguration::new));
  
  private final boolean crystalInvulnerable;
  
  private final List<EndSpikeFeature.EndSpike> spikes;
  
  private final BlockPos crystalBeamTarget;
  
  public EndSpikeConfiguration(boolean crystalInvulnerable, List<EndSpikeFeature.EndSpike> spikes, BlockPos crystalBeamTarget) {
    this(crystalInvulnerable, spikes, Optional.ofNullable(crystalBeamTarget));
  }
  
  private EndSpikeConfiguration(boolean crystalInvulnerable, List<EndSpikeFeature.EndSpike> spikes, Optional<BlockPos> crystalBeamTarget) {
    this.crystalInvulnerable = crystalInvulnerable;
    this.spikes = spikes;
    this.crystalBeamTarget = crystalBeamTarget.orElse(null);
  }
  
  public boolean isCrystalInvulnerable() {
    return this.crystalInvulnerable;
  }
  
  public List<EndSpikeFeature.EndSpike> getSpikes() {
    return this.spikes;
  }
  
  public BlockPos getCrystalBeamTarget() {
    return this.crystalBeamTarget;
  }
}
