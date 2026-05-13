package net.minecraft.world.level.block;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.ParticleUtils;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;

public class TintedParticleLeavesBlock extends LeavesBlock {
  public static final MapCodec<TintedParticleLeavesBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        (App)ExtraCodecs.floatRange(0.0F, 1.0F).fieldOf("leaf_particle_chance").forGetter(e -> e.leafParticleChance), 
        (App)propertiesCodec())
      .apply((Applicative)i, TintedParticleLeavesBlock::new));
  
  public TintedParticleLeavesBlock(float leafParticleChance, BlockBehaviour.Properties properties) {
    super(leafParticleChance, properties);
  }
  
  protected void spawnFallingLeavesParticle(Level level, BlockPos pos, RandomSource random) {
    ColorParticleOption particle = ColorParticleOption.create(ParticleTypes.TINTED_LEAVES, level.getClientLeafTintColor(pos));
    ParticleUtils.spawnParticleBelow(level, pos, random, particle);
  }
  
  public MapCodec<? extends TintedParticleLeavesBlock> codec() {
    return CODEC;
  }
}
