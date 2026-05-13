package net.minecraft.client.telemetry;

import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.Encoder;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.MapLike;
import com.mojang.serialization.RecordBuilder;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;

public class TelemetryPropertyMap {
  private final Map<TelemetryProperty<?>, Object> entries;
  
  private TelemetryPropertyMap(Map<TelemetryProperty<?>, Object> entries) {
    this.entries = entries;
  }
  
  public static Builder builder() {
    return new Builder();
  }
  
  public static MapCodec<TelemetryPropertyMap> createCodec(final List<TelemetryProperty<?>> properties) {
    return new MapCodec<>() {
        public <T> RecordBuilder<T> encode(TelemetryPropertyMap input, DynamicOps<T> ops, RecordBuilder<T> prefix) {
          RecordBuilder<T> result = prefix;
          for (TelemetryProperty<?> property : (Iterable<TelemetryProperty<?>>)properties)
            result = encodeProperty(input, result, property); 
          return result;
        }
        
        private <T, V> RecordBuilder<T> encodeProperty(TelemetryPropertyMap input, RecordBuilder<T> result, TelemetryProperty<V> property) {
          V value = input.get(property);
          if (value != null)
            return result.add(property.id(), value, (Encoder)property.codec()); 
          return result;
        }
        
        public <T> DataResult<TelemetryPropertyMap> decode(DynamicOps<T> ops, MapLike<T> input) {
          DataResult<TelemetryPropertyMap.Builder> result = DataResult.success(new TelemetryPropertyMap.Builder());
          for (TelemetryProperty<?> property : (Iterable<TelemetryProperty<?>>)properties)
            result = decodeProperty(result, ops, input, property); 
          return result.map(TelemetryPropertyMap.Builder::build);
        }
        
        private <T, V> DataResult<TelemetryPropertyMap.Builder> decodeProperty(DataResult<TelemetryPropertyMap.Builder> result, DynamicOps<T> ops, MapLike<T> input, TelemetryProperty<V> property) {
          T value = (T)input.get(property.id());
          if (value != null) {
            DataResult<V> parse = property.codec().parse(ops, value);
            return result.apply2stable((b, v) -> b.put(property, v), parse);
          } 
          return result;
        }
        
        public <T> Stream<T> keys(DynamicOps<T> ops) {
          Objects.requireNonNull(ops);
          return properties.stream().map(TelemetryProperty::id).map(ops::createString);
        }
      };
  }
  
  public <T> T get(TelemetryProperty<T> property) {
    return (T)this.entries.get(property);
  }
  
  public String toString() {
    return this.entries.toString();
  }
  
  public Set<TelemetryProperty<?>> propertySet() {
    return this.entries.keySet();
  }
  
  public static class Builder {
    private final Map<TelemetryProperty<?>, Object> entries = new Reference2ObjectOpenHashMap();
    
    public <T> Builder put(TelemetryProperty<T> property, T value) {
      this.entries.put(property, value);
      return this;
    }
    
    public <T> Builder putIfNotNull(TelemetryProperty<T> property, T value) {
      if (value != null)
        this.entries.put(property, value); 
      return this;
    }
    
    public Builder putAll(TelemetryPropertyMap properties) {
      this.entries.putAll(properties.entries);
      return this;
    }
    
    public TelemetryPropertyMap build() {
      return new TelemetryPropertyMap(this.entries);
    }
  }
}
