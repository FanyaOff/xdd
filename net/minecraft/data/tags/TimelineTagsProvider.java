package net.minecraft.data.tags;

import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TimelineTags;
import net.minecraft.world.timeline.Timeline;
import net.minecraft.world.timeline.Timelines;

public class TimelineTagsProvider extends TagsProvider<Timeline> {
  public TimelineTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider) {
    super(output, Registries.TIMELINE, lookupProvider);
  }
  
  protected void addTags(HolderLookup.Provider registries) {
    tag(TimelineTags.UNIVERSAL).add(Timelines.VILLAGER_SCHEDULE);
    tag(TimelineTags.IN_OVERWORLD).addTag(TimelineTags.UNIVERSAL).add(new ResourceKey[] { Timelines.OVERWORLD_DAY, Timelines.MOON, Timelines.EARLY_GAME });
    tag(TimelineTags.IN_NETHER).addTag(TimelineTags.UNIVERSAL);
    tag(TimelineTags.IN_END).addTag(TimelineTags.UNIVERSAL);
  }
}
