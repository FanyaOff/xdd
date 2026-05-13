package net.minecraft.server.packs.resources;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.minecraft.server.packs.metadata.MetadataSectionType;
import net.minecraft.util.GsonHelper;

public interface ResourceMetadata {
  public static final ResourceMetadata EMPTY = new ResourceMetadata() {
      public <T> Optional<T> getSection(MetadataSectionType<T> serializer) {
        return Optional.empty();
      }
    };
  
  public static final IoSupplier<ResourceMetadata> EMPTY_SUPPLIER = () -> EMPTY;
  
  static ResourceMetadata fromJsonStream(InputStream inputStream) throws IOException {
    try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
      final JsonObject metadata = GsonHelper.parse(reader);
      return new ResourceMetadata() {
          public <T> Optional<T> getSection(MetadataSectionType<T> serializer) {
            String name = serializer.name();
            JsonElement rawSection = metadata.get(name);
            if (rawSection != null) {
              T section = (T)serializer.codec().parse((DynamicOps)JsonOps.INSTANCE, rawSection).getOrThrow(com.google.gson.JsonParseException::new);
              return Optional.of(section);
            } 
            return Optional.empty();
          }
        };
    } 
  }
  
  default <T> Optional<MetadataSectionType.WithValue<T>> getTypedSection(MetadataSectionType<T> type) {
    Objects.requireNonNull(type);
    return getSection(type).map(type::withValue);
  }
  
  static <T> ResourceMetadata of(MetadataSectionType<T> k, T v) {
    return new MapBased(Map.of(k, v));
  }
  
  static <T1, T2> ResourceMetadata of(MetadataSectionType<T1> k1, T1 v1, MetadataSectionType<T2> k2, T2 v2) {
    return new MapBased(Map.of(k1, v1, k2, (T1)v2));
  }
  
  default List<MetadataSectionType.WithValue<?>> getTypedSections(Collection<MetadataSectionType<?>> types) {
    return (List<MetadataSectionType.WithValue<?>>)types.stream().map(this::getTypedSection).flatMap(Optional::stream).collect(Collectors.toUnmodifiableList());
  }
  
  <T> Optional<T> getSection(MetadataSectionType<T> paramMetadataSectionType);
  
  public static class MapBased implements ResourceMetadata {
    private final Map<MetadataSectionType<?>, ?> values;
    
    private MapBased(Map<MetadataSectionType<?>, ?> values) {
      this.values = values;
    }
    
    public <T> Optional<T> getSection(MetadataSectionType<T> serializer) {
      return Optional.ofNullable((T)this.values.get(serializer));
    }
  }
}
