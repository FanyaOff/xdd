package net.minecraft.client.multiplayer;

import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.stream.Collectors;
import net.minecraft.CrashReport;
import net.minecraft.CrashReportCategory;
import net.minecraft.CrashReportDetail;
import net.minecraft.ReportedException;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.LayeredRegistryAccess;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.RegistrySynchronization;
import net.minecraft.core.component.DataComponentInitializers;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryDataLoader;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.packs.resources.ResourceProvider;
import net.minecraft.tags.TagLoader;
import net.minecraft.tags.TagNetworkSerialization;
import net.minecraft.util.Util;
import org.slf4j.Logger;

public class RegistryDataCollector {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  private ContentsCollector contentsCollector;
  
  private TagCollector tagCollector;
  
  public void appendContents(ResourceKey<? extends Registry<?>> registry, List<RegistrySynchronization.PackedRegistryEntry> elementData) {
    if (this.contentsCollector == null)
      this.contentsCollector = new ContentsCollector(); 
    this.contentsCollector.append(registry, elementData);
  }
  
  public void appendTags(Map<ResourceKey<? extends Registry<?>>, TagNetworkSerialization.NetworkPayload> data) {
    if (this.tagCollector == null)
      this.tagCollector = new TagCollector(); 
    Objects.requireNonNull(this.tagCollector);
    data.forEach(this.tagCollector::append);
  }
  
  private static class ContentsCollector {
    private final Map<ResourceKey<? extends Registry<?>>, List<RegistrySynchronization.PackedRegistryEntry>> elements = new HashMap<>();
    
    public void append(ResourceKey<? extends Registry<?>> registry, List<RegistrySynchronization.PackedRegistryEntry> elementData) {
      this.elements.computeIfAbsent(registry, ignore -> new ArrayList()).addAll(elementData);
    }
  }
  
  private static <T> Registry.PendingTags<T> resolveRegistryTags(RegistryAccess.Frozen context, ResourceKey<? extends Registry<? extends T>> registryKey, TagNetworkSerialization.NetworkPayload tags) {
    Registry<T> staticRegistry = context.lookupOrThrow(registryKey);
    return staticRegistry.prepareTagReload(tags.resolve(staticRegistry));
  }
  
  private RegistryAccess loadNewElementsAndTags(ResourceProvider knownDataSource, ContentsCollector contentsCollector, boolean tagsForSynchronizedRegistriesOnly) {
    RegistryAccess.Frozen receivedRegistries;
    LayeredRegistryAccess<ClientRegistryLayer> base = ClientRegistryLayer.createRegistryAccess();
    RegistryAccess.Frozen loadingContext = base.getAccessForLoading(ClientRegistryLayer.REMOTE);
    Map<ResourceKey<? extends Registry<?>>, RegistryDataLoader.NetworkedRegistryData> entriesToLoad = new HashMap<>();
    contentsCollector.elements.forEach((registryKey, elements) -> entriesToLoad.put(registryKey, new RegistryDataLoader.NetworkedRegistryData(elements, TagNetworkSerialization.NetworkPayload.EMPTY)));
    List<Registry.PendingTags<?>> pendingStaticTags = new ArrayList<>();
    if (this.tagCollector != null)
      this.tagCollector.forEach((registryKey, tags) -> {
            if (tags.isEmpty())
              return; 
            if (RegistrySynchronization.isNetworkable(registryKey)) {
              entriesToLoad.compute(registryKey, (key, previousData) -> {
                    List<RegistrySynchronization.PackedRegistryEntry> elements = (previousData != null) ? previousData.elements() : List.<RegistrySynchronization.PackedRegistryEntry>of();
                    return new RegistryDataLoader.NetworkedRegistryData(elements, tags);
                  });
            } else if (!tagsForSynchronizedRegistriesOnly) {
              pendingStaticTags.add(resolveRegistryTags(loadingContext, registryKey, tags));
            } 
          }); 
    List<HolderLookup.RegistryLookup<?>> contextRegistriesWithTags = TagLoader.buildUpdatedLookups(loadingContext, pendingStaticTags);
    try {
      long start = Util.getMillis();
      receivedRegistries = RegistryDataLoader.load(entriesToLoad, knownDataSource, contextRegistriesWithTags, RegistryDataLoader.SYNCHRONIZED_REGISTRIES, Util.backgroundExecutor()).join();
      long end = Util.getMillis();
      LOGGER.debug("Loading network data took {} ms", Long.valueOf(end - start));
    } catch (Exception e) {
      CrashReport report = CrashReport.forThrowable(e, "Network Registry Load");
      addCrashDetails(report, entriesToLoad, pendingStaticTags);
      throw new ReportedException(report);
    } 
    RegistryAccess registries = base.replaceFrom(ClientRegistryLayer.REMOTE, receivedRegistries)
      .compositeAccess();
    pendingStaticTags.forEach(Registry.PendingTags::apply);
    return registries;
  }
  
  private static void addCrashDetails(CrashReport report, Map<ResourceKey<? extends Registry<?>>, RegistryDataLoader.NetworkedRegistryData> dynamicRegistries, List<Registry.PendingTags<?>> staticRegistries) {
    CrashReportCategory details = report.addCategory("Received Elements and Tags");
    details.setDetail("Dynamic Registries", (CrashReportDetail<String>)(() -> 






        
        dynamicRegistries.entrySet().stream().sorted(Comparator.comparing(entry -> ((ResourceKey)entry.getKey()).identifier())).map(entry -> String.format(Locale.ROOT, "\n\t\t%s: elements=%d tags=%d", ((ResourceKey)entry.getKey()).identifier(), ((RegistryDataLoader.NetworkedRegistryData)entry.getValue()).elements().size(), ((RegistryDataLoader.NetworkedRegistryData)entry.getValue()).tags().size())).collect(Collectors.joining())));
    details.setDetail("Static Registries", (CrashReportDetail<String>)(() -> 




        
        staticRegistries.stream().sorted(Comparator.comparing(entry -> entry.key().identifier())).map(entry -> String.format(Locale.ROOT, "\n\t\t%s: tags=%d", entry.key().identifier(), entry.size())).collect(Collectors.joining())));
  }
  
  private static void loadOnlyTags(TagCollector tagCollector, RegistryAccess.Frozen originalRegistries, boolean includeSharedRegistries) {
    tagCollector.forEach((registryKey, tags) -> {
          if (includeSharedRegistries || RegistrySynchronization.isNetworkable(registryKey))
            resolveRegistryTags(originalRegistries, registryKey, tags).apply(); 
        });
  }
  
  private static void updateComponents(RegistryAccess.Frozen frozenRegistries, boolean includeSharedRegistries) {
    BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.build(frozenRegistries).forEach(pendingComponents -> {
          if (includeSharedRegistries || RegistrySynchronization.isNetworkable(pendingComponents.key()))
            pendingComponents.apply(); 
        });
  }
  
  public RegistryAccess.Frozen collectGameRegistries(ResourceProvider knownDataSource, RegistryAccess.Frozen originalRegistries, boolean tagsAndComponentsForSynchronizedRegistriesOnly) {
    RegistryAccess registries;
    if (this.contentsCollector != null) {
      registries = loadNewElementsAndTags(knownDataSource, this.contentsCollector, tagsAndComponentsForSynchronizedRegistriesOnly);
    } else {
      if (this.tagCollector != null)
        loadOnlyTags(this.tagCollector, originalRegistries, !tagsAndComponentsForSynchronizedRegistriesOnly); 
      registries = originalRegistries;
    } 
    RegistryAccess.Frozen frozenRegistries = registries.freeze();
    updateComponents(frozenRegistries, !tagsAndComponentsForSynchronizedRegistriesOnly);
    return frozenRegistries;
  }
  
  private static class TagCollector {
    private final Map<ResourceKey<? extends Registry<?>>, TagNetworkSerialization.NetworkPayload> tags;
    
    private TagCollector() {
      this.tags = new HashMap<>();
    }
    
    public void append(ResourceKey<? extends Registry<?>> registry, TagNetworkSerialization.NetworkPayload tagData) {
      this.tags.put(registry, tagData);
    }
    
    public void forEach(BiConsumer<? super ResourceKey<? extends Registry<?>>, ? super TagNetworkSerialization.NetworkPayload> action) {
      this.tags.forEach(action);
    }
  }
}
