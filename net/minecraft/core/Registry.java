package net.minecraft.core;

import com.mojang.datafixers.DataFixUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.Keyable;
import com.mojang.serialization.Lifecycle;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;
import net.minecraft.core.component.DataComponentLookup;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.tags.TagLoader;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.RandomSource;

public interface Registry<T> extends IdMap<T>, Keyable, HolderLookup.RegistryLookup<T> {
  default Codec<T> byNameCodec() {
    return referenceHolderWithLifecycle().flatComapMap(Holder.Reference::value, value -> 
        
        safeCastToReference(wrapAsHolder(value)));
  }
  
  default Codec<Holder<T>> holderByNameCodec() {
    return referenceHolderWithLifecycle().flatComapMap(holder -> 
        holder, this::safeCastToReference);
  }
  
  private Codec<Holder.Reference<T>> referenceHolderWithLifecycle() {
    Codec<Holder.Reference<T>> referenceCodec = Identifier.CODEC.comapFlatMap(name -> 
        get(name).<DataResult>map(DataResult::success).orElseGet(() -> DataResult.error(() -> "Unknown registry key in " + String.valueOf(key()) + ": " + String.valueOf(name))), holder -> 
        holder.key().identifier());
    return ExtraCodecs.overrideLifecycle(referenceCodec, e -> registrationInfo(e.key()).<Lifecycle>map(RegistrationInfo::lifecycle).orElse(Lifecycle.experimental()));
  }
  
  private DataResult<Holder.Reference<T>> safeCastToReference(Holder<T> holder) {
    Holder.Reference<T> reference = (Holder.Reference<T>)holder;
    return (holder instanceof Holder.Reference) ? DataResult.success(reference) : DataResult.error(() -> "Unregistered holder in " + String.valueOf(key()) + ": " + String.valueOf(holder));
  }
  
  default <U> Stream<U> keys(DynamicOps<U> ops) {
    return keySet().stream().map(k -> ops.createString(k.toString()));
  }
  
  default Optional<T> getOptional(Identifier key) {
    return Optional.ofNullable(getValue(key));
  }
  
  default Optional<T> getOptional(ResourceKey<T> key) {
    return Optional.ofNullable(getValue(key));
  }
  
  default T getValueOrThrow(ResourceKey<T> key) {
    T value = getValue(key);
    if (value == null)
      throw new IllegalStateException("Missing key in " + String.valueOf(key()) + ": " + String.valueOf(key)); 
    return value;
  }
  
  default Stream<T> stream() {
    return StreamSupport.stream(spliterator(), false);
  }
  
  static <T> T register(Registry<? super T> registry, String name, T value) {
    return register(registry, Identifier.parse(name), value);
  }
  
  static <V, T extends V> T register(Registry<V> registry, Identifier location, T value) {
    return register(registry, ResourceKey.create(registry.key(), location), value);
  }
  
  static <V, T extends V> T register(Registry<V> registry, ResourceKey<V> key, T value) {
    ((WritableRegistry<V>)registry).register(key, (V)value, RegistrationInfo.BUILT_IN);
    return value;
  }
  
  static <R, T extends R> Holder.Reference<T> registerForHolder(Registry<R> registry, ResourceKey<R> key, T value) {
    return ((WritableRegistry)registry).register((ResourceKey<T>)key, value, RegistrationInfo.BUILT_IN);
  }
  
  static <R, T extends R> Holder.Reference<T> registerForHolder(Registry<R> registry, Identifier location, T value) {
    return registerForHolder(registry, ResourceKey.create(registry.key(), location), value);
  }
  
  default Iterable<Holder<T>> getTagOrEmpty(TagKey<T> id) {
    return (Iterable<Holder<T>>)DataFixUtils.orElse(get(id), List.of());
  }
  
  default IdMap<Holder<T>> asHolderIdMap() {
    return new IdMap<>() {
        public int getId(Holder<T> thing) {
          return Registry.this.getId(thing.value());
        }
        
        public Holder<T> byId(int id) {
          return Registry.this.get(id).orElse(null);
        }
        
        public int size() {
          return Registry.this.size();
        }
        
        public Iterator<Holder<T>> iterator() {
          return Registry.this.listElements().map(e -> e).iterator();
        }
      };
  }
  
  ResourceKey<? extends Registry<T>> key();
  
  Identifier getKey(T paramT);
  
  Optional<ResourceKey<T>> getResourceKey(T paramT);
  
  int getId(T paramT);
  
  T getValue(ResourceKey<T> paramResourceKey);
  
  T getValue(Identifier paramIdentifier);
  
  Optional<RegistrationInfo> registrationInfo(ResourceKey<T> paramResourceKey);
  
  Optional<Holder.Reference<T>> getAny();
  
  Set<Identifier> keySet();
  
  Set<Map.Entry<ResourceKey<T>, T>> entrySet();
  
  Set<ResourceKey<T>> registryKeySet();
  
  Optional<Holder.Reference<T>> getRandom(RandomSource paramRandomSource);
  
  boolean containsKey(Identifier paramIdentifier);
  
  boolean containsKey(ResourceKey<T> paramResourceKey);
  
  Registry<T> freeze();
  
  Holder.Reference<T> createIntrusiveHolder(T paramT);
  
  Optional<Holder.Reference<T>> get(int paramInt);
  
  Optional<Holder.Reference<T>> get(Identifier paramIdentifier);
  
  Holder<T> wrapAsHolder(T paramT);
  
  Stream<HolderSet.Named<T>> getTags();
  
  PendingTags<T> prepareTagReload(TagLoader.LoadResult<T> paramLoadResult);
  
  DataComponentLookup<T> componentLookup();
  
  public static interface PendingTags<T> {
    ResourceKey<? extends Registry<? extends T>> key();
    
    HolderLookup.RegistryLookup<T> lookup();
    
    void apply();
    
    int size();
  }
}
