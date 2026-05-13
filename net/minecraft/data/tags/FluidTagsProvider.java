package net.minecraft.data.tags;

import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidIds;

public class FluidTagsProvider extends TagsProvider<Fluid> {
  public FluidTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider) {
    super(output, Registries.FLUID, lookupProvider);
  }
  
  protected void addTags(HolderLookup.Provider registries) {
    tag(FluidTags.WATER).add(new ResourceKey[] { FluidIds.WATER, FluidIds.FLOWING_WATER });
    tag(FluidTags.LAVA).add(new ResourceKey[] { FluidIds.LAVA, FluidIds.FLOWING_LAVA });
    tag(FluidTags.SUPPORTS_SUGAR_CANE_ADJACENTLY).addTag(FluidTags.WATER);
    tag(FluidTags.SUPPORTS_LILY_PAD).add(FluidIds.WATER);
    tag(FluidTags.SUPPORTS_FROGSPAWN).add(FluidIds.WATER);
    tag(FluidTags.BUBBLE_COLUMN_CAN_OCCUPY).add(FluidIds.WATER);
  }
}
