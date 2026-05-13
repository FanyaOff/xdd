package net.minecraft.world.level.levelgen.structure.pools.alias;

import com.google.common.collect.ImmutableMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;

@FunctionalInterface
public interface PoolAliasLookup {
  public static final PoolAliasLookup EMPTY = key -> key;
  
  static PoolAliasLookup create(List<PoolAliasBinding> poolAliasBindings, BlockPos pos, long seed) {
    if (poolAliasBindings.isEmpty())
      return EMPTY; 
    RandomSource random = RandomSource.create(seed).forkPositional().at(pos);
    ImmutableMap.Builder<ResourceKey<StructureTemplatePool>, ResourceKey<StructureTemplatePool>> builder = ImmutableMap.builder();
    poolAliasBindings.forEach(binding -> {
          Objects.requireNonNull(builder);
          binding.forEachResolved(random, builder::put);
        });
    ImmutableMap immutableMap = builder.build();
    return resourceKey -> Objects.<ResourceKey>requireNonNull((ResourceKey)aliasMappings.getOrDefault(resourceKey, resourceKey), () -> "alias " + String.valueOf(resourceKey.identifier()) + " was mapped to null value");
  }
  
  ResourceKey<StructureTemplatePool> lookup(ResourceKey<StructureTemplatePool> paramResourceKey);
}
