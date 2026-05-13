package net.minecraft.data;

import com.google.common.hash.Hashing;
import com.google.common.hash.HashingOutputStream;
import com.google.gson.JsonElement;
import com.google.gson.stream.JsonWriter;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.function.ToIntFunction;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.Util;
import org.slf4j.Logger;

public interface DataProvider {
  public static final ToIntFunction<String> FIXED_ORDER_FIELDS = (ToIntFunction<String>)Util.make(new Object2IntOpenHashMap(), m -> {
        m.put("type", 0);
        m.put("parent", 1);
        m.defaultReturnValue(2);
      });
  
  public static final Comparator<String> KEY_COMPARATOR = Comparator.<String>comparingInt(FIXED_ORDER_FIELDS).thenComparing(e -> e);
  
  public static final Logger LOGGER = LogUtils.getLogger();
  
  static <T> CompletableFuture<?> saveAll(CachedOutput cache, Codec<T> codec, PackOutput.PathProvider pathProvider, Map<Identifier, T> entries) {
    Objects.requireNonNull(pathProvider);
    return saveAll(cache, codec, pathProvider::json, entries);
  }
  
  static <T, E> CompletableFuture<?> saveAll(CachedOutput cache, Codec<E> codec, Function<T, Path> pathGetter, Map<T, E> contents) {
    return saveAll(cache, e -> codec.encodeStart((DynamicOps)JsonOps.INSTANCE, e).getOrThrow(), pathGetter, contents);
  }
  
  static <T, E> CompletableFuture<?> saveAll(CachedOutput cache, Function<E, JsonElement> serializer, Function<T, Path> pathGetter, Map<T, E> contents) {
    return CompletableFuture.allOf((CompletableFuture[])contents.entrySet().stream()
        .map(entry -> {
            Path path = (Path)pathGetter.apply(entry.getKey());
            JsonElement json = (JsonElement)serializer.apply(entry.getValue());
            return saveStable(cache, json, path);
          }).toArray(x$0 -> new CompletableFuture[x$0]));
  }
  
  static <T> CompletableFuture<?> saveStable(CachedOutput cache, HolderLookup.Provider registries, Codec<T> codec, T value, Path path) {
    RegistryOps<JsonElement> ops = registries.createSerializationContext((DynamicOps<JsonElement>)JsonOps.INSTANCE);
    return saveStable(cache, ops, codec, value, path);
  }
  
  static <T> CompletableFuture<?> saveStable(CachedOutput cache, Codec<T> codec, T value, Path path) {
    return saveStable(cache, (DynamicOps<JsonElement>)JsonOps.INSTANCE, codec, value, path);
  }
  
  private static <T> CompletableFuture<?> saveStable(CachedOutput cache, DynamicOps<JsonElement> ops, Codec<T> codec, T value, Path path) {
    JsonElement json = (JsonElement)codec.encodeStart(ops, value).getOrThrow();
    return saveStable(cache, json, path);
  }
  
  static CompletableFuture<?> saveStable(CachedOutput cache, JsonElement root, Path path) {
    return CompletableFuture.runAsync(() -> {
          try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            HashingOutputStream hashedBytes = new HashingOutputStream(Hashing.sha1(), bytes);
            try (JsonWriter jsonWriter = new JsonWriter(new OutputStreamWriter((OutputStream)hashedBytes, StandardCharsets.UTF_8))) {
              jsonWriter.setSerializeNulls(false);
              jsonWriter.setIndent("  ");
              GsonHelper.writeValue(jsonWriter, root, KEY_COMPARATOR);
            } 
            cache.writeIfNeeded(path, bytes.toByteArray(), hashedBytes.hash());
          } catch (IOException e) {
            LOGGER.error("Failed to save file to {}", path, e);
          } 
        }, Util.backgroundExecutor().forName("saveStable"));
  }
  
  CompletableFuture<?> run(CachedOutput paramCachedOutput);
  
  String getName();
  
  @FunctionalInterface
  public static interface Factory<T extends DataProvider> {
    T create(PackOutput param1PackOutput);
  }
}
