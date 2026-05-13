package net.minecraft.data.registries;

import com.google.gson.JsonElement;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.Encoder;
import com.mojang.serialization.JsonOps;
import java.nio.file.Path;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.RegistryDataLoader;
import net.minecraft.resources.ResourceKey;

public class RegistriesDatapackGenerator implements DataProvider {
  private final PackOutput output;
  
  private final CompletableFuture<HolderLookup.Provider> registries;
  
  public RegistriesDatapackGenerator(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
    this.registries = registries;
    this.output = output;
  }
  
  public CompletableFuture<?> run(CachedOutput cache) {
    return this.registries.thenCompose(access -> {
          DynamicOps<JsonElement> registryOps = access.createSerializationContext((DynamicOps<JsonElement>)JsonOps.INSTANCE);
          return CompletableFuture.allOf((CompletableFuture[])RegistryDataLoader.WORLDGEN_REGISTRIES.stream()
              .flatMap(v -> dumpRegistryCap(cache, access, registryOps, v).stream())
              .toArray(x$0 -> new CompletableFuture[x$0]));
        });
  }
  
  private <T> Optional<CompletableFuture<?>> dumpRegistryCap(CachedOutput cache, HolderLookup.Provider registries, DynamicOps<JsonElement> writeOps, RegistryDataLoader.RegistryData<T> v) {
    ResourceKey<? extends Registry<T>> registryKey = v.key();
    return registries.<T>lookup(registryKey).map(registry -> {
          PackOutput.PathProvider pathProvider = this.output.createRegistryElementsPathProvider(registryKey);
          return CompletableFuture.allOf((CompletableFuture[])registry.listElements()
              .map(e -> dumpValue(pathProvider.json(e.key().identifier()), cache, writeOps, (Encoder<?>)v.elementCodec(), e.value()))
              .toArray(x$0 -> new CompletableFuture[x$0]));
        });
  }
  
  private static <E> CompletableFuture<?> dumpValue(Path path, CachedOutput cache, DynamicOps<JsonElement> ops, Encoder<E> codec, E value) {
    return (CompletableFuture)codec.encodeStart(ops, value).mapOrElse(result -> 
        DataProvider.saveStable(cache, result, path), error -> 
        CompletableFuture.failedFuture(new IllegalStateException("Couldn't generate file '" + String.valueOf(path) + "': " + error.message())));
  }
  
  public final String getName() {
    return "Registries";
  }
}
