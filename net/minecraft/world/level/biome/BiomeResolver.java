package net.minecraft.world.level.biome;

import net.minecraft.core.Holder;

public interface BiomeResolver {
  Holder<Biome> getNoiseBiome(int paramInt1, int paramInt2, int paramInt3, Climate.Sampler paramSampler);
}
