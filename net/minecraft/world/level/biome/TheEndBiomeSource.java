package net.minecraft.world.level.biome;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.datafixers.util.Function5;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.QuartPos;
import net.minecraft.core.SectionPos;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.level.levelgen.DensityFunction;

public class TheEndBiomeSource extends BiomeSource {
  public static final MapCodec<TheEndBiomeSource> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        (App)RegistryOps.retrieveElement(Biomes.THE_END), 
        (App)RegistryOps.retrieveElement(Biomes.END_HIGHLANDS), 
        (App)RegistryOps.retrieveElement(Biomes.END_MIDLANDS), 
        (App)RegistryOps.retrieveElement(Biomes.SMALL_END_ISLANDS), 
        (App)RegistryOps.retrieveElement(Biomes.END_BARRENS))
      .apply((Applicative)i, i.stable(TheEndBiomeSource::new)));
  
  private final Holder<Biome> end;
  
  private final Holder<Biome> highlands;
  
  private final Holder<Biome> midlands;
  
  private final Holder<Biome> islands;
  
  private final Holder<Biome> barrens;
  
  public static TheEndBiomeSource create(HolderGetter<Biome> biomes) {
    return new TheEndBiomeSource(
        biomes.getOrThrow(Biomes.THE_END), 
        biomes.getOrThrow(Biomes.END_HIGHLANDS), 
        biomes.getOrThrow(Biomes.END_MIDLANDS), 
        biomes.getOrThrow(Biomes.SMALL_END_ISLANDS), 
        biomes.getOrThrow(Biomes.END_BARRENS));
  }
  
  private TheEndBiomeSource(Holder<Biome> end, Holder<Biome> highlands, Holder<Biome> midlands, Holder<Biome> islands, Holder<Biome> barrens) {
    this.end = end;
    this.highlands = highlands;
    this.midlands = midlands;
    this.islands = islands;
    this.barrens = barrens;
  }
  
  protected Stream<Holder<Biome>> collectPossibleBiomes() {
    return Stream.of(this.end, this.highlands, this.midlands, this.islands, this.barrens);
  }
  
  protected MapCodec<? extends BiomeSource> codec() {
    return CODEC;
  }
  
  public Holder<Biome> getNoiseBiome(int quartX, int quartY, int quartZ, Climate.Sampler sampler) {
    int blockX = QuartPos.toBlock(quartX);
    int blockY = QuartPos.toBlock(quartY);
    int blockZ = QuartPos.toBlock(quartZ);
    int chunkX = SectionPos.blockToSectionCoord(blockX);
    int chunkZ = SectionPos.blockToSectionCoord(blockZ);
    if ((long)chunkX * (long)chunkX + (long)chunkZ * (long)chunkZ <= 4096L)
      return this.end; 
    int weirdBlockX = (SectionPos.blockToSectionCoord(blockX) * 2 + 1) * 8;
    int weirdBlockZ = (SectionPos.blockToSectionCoord(blockZ) * 2 + 1) * 8;
    double heightValue = sampler.erosion().compute(new DensityFunction.SinglePointContext(weirdBlockX, blockY, weirdBlockZ));
    if (heightValue > 0.25D)
      return this.highlands; 
    if (heightValue >= -0.0625D)
      return this.midlands; 
    if (heightValue < -0.21875D)
      return this.islands; 
    return this.barrens;
  }
}
