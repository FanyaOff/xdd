package net.minecraft.world.level.levelgen.blockpredicates;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;

public class MatchingBiomesPredicate implements BlockPredicate {
  public static final MapCodec<MatchingBiomesPredicate> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        (App)RegistryCodecs.homogeneousList((ResourceKey)Registries.BIOME).fieldOf("biomes").forGetter(c -> c.biomes))
      .apply((Applicative)i, MatchingBiomesPredicate::new));
  
  private final HolderSet<Biome> biomes;
  
  public MatchingBiomesPredicate(HolderSet<Biome> biomes) {
    this.biomes = biomes;
  }
  
  public boolean test(WorldGenLevel worldGenLevel, BlockPos blockPos) {
    return this.biomes.contains(worldGenLevel.getBiome(blockPos));
  }
  
  public BlockPredicateType<?> type() {
    return BlockPredicateType.MATCHING_BIOMES;
  }
}
