package net.minecraft.resources;

import com.google.gson.JsonElement;
import com.mojang.serialization.Decoder;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.Lifecycle;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.Executor;
import java.util.function.Function;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistrationInfo;
import net.minecraft.server.packs.repository.KnownPack;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.tags.TagKey;
import net.minecraft.tags.TagLoader;
import net.minecraft.util.Util;
import net.minecraft.util.thread.ParallelMapTransform;

public class ResourceManagerRegistryLoadTask<T> extends RegistryLoadTask<T> {
  private static final Function<Optional<KnownPack>, RegistrationInfo> REGISTRATION_INFO_CACHE;
  
  private final ResourceManager resourceManager;
  
  static {
    REGISTRATION_INFO_CACHE = Util.memoize((Function<Optional<KnownPack>, RegistrationInfo>)(knownPack -> {
          Lifecycle lifecycle = knownPack.map(KnownPack::isVanilla).map(info -> Lifecycle.stable()).orElse(Lifecycle.experimental());
          return new RegistrationInfo(knownPack, lifecycle);
        }));
  }
  
  public ResourceManagerRegistryLoadTask(RegistryDataLoader.RegistryData<T> data, Lifecycle lifecycle, Map<ResourceKey<?>, Exception> loadingErrors, ResourceManager resourceManager) {
    super(data, lifecycle, loadingErrors);
    this.resourceManager = resourceManager;
  }
  
  public CompletableFuture<?> load(RegistryOps.RegistryInfoLookup context, Executor executor) {
    FileToIdConverter lister = FileToIdConverter.registry(registryKey());
    return CompletableFuture.supplyAsync(() -> lister.listMatchingResources(this.resourceManager), executor)
      .thenCompose(registryResources -> {
          RegistryOps<JsonElement> ops = RegistryOps.create((DynamicOps<JsonElement>)JsonOps.INSTANCE, context);
          return ParallelMapTransform.schedule(registryResources, (resourceId, thunk) -> {
                ResourceKey<T> elementKey = ResourceKey.create(registryKey(), lister.fileToId(resourceId));
                RegistrationInfo registrationInfo = REGISTRATION_INFO_CACHE.apply(thunk.knownPackInfo());
                return new RegistryLoadTask.PendingRegistration<>(elementKey, RegistryLoadTask.PendingRegistration.loadFromResource((Decoder<T>)this.data.elementCodec(), ops, elementKey, thunk), registrationInfo);
              }, executor);
        }).thenAcceptAsync(loadedEntries -> {
          registerElements(loadedEntries.entrySet().stream()
              .sorted(Map.Entry.comparingByKey())
              .map(Map.Entry::getValue));
          TagLoader.ElementLookup<Holder<T>> tagElementLookup = TagLoader.ElementLookup.fromGetters(registryKey(), this.concurrentRegistrationGetter, readOnlyRegistry());
          Map<TagKey<T>, List<Holder<T>>> pendingTags = TagLoader.loadTagsForRegistry(this.resourceManager, registryKey(), tagElementLookup);
          registerTags(pendingTags);
        }, executor);
  }
}
