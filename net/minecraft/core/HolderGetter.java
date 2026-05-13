package net.minecraft.core;

import java.util.Optional;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;

public interface HolderGetter<T> {
  default Holder.Reference<T> getOrThrow(ResourceKey<T> id) {
    return get(id).orElseThrow(() -> new IllegalStateException("Missing element " + String.valueOf(id)));
  }
  
  default HolderSet.Named<T> getOrThrow(TagKey<T> id) {
    return get(id).orElseThrow(() -> new IllegalStateException("Missing tag " + String.valueOf(id)));
  }
  
  default Optional<Holder<T>> getRandomElementOf(TagKey<T> tag, RandomSource random) {
    return get(tag).flatMap(holderSet -> holderSet.getRandomElement(random));
  }
  
  Optional<Holder.Reference<T>> get(ResourceKey<T> paramResourceKey);
  
  Optional<HolderSet.Named<T>> get(TagKey<T> paramTagKey);
  
  public static interface Provider {
    default <T> HolderGetter<T> lookupOrThrow(ResourceKey<? extends Registry<? extends T>> key) {
      return (HolderGetter<T>)lookup(key).orElseThrow(() -> new IllegalStateException("Registry " + String.valueOf(key.identifier()) + " not found"));
    }
    
    default <T> Optional<Holder.Reference<T>> get(ResourceKey<T> id) {
      return lookup(id.registryKey()).flatMap(l -> l.get(id));
    }
    
    default <T> Holder.Reference<T> getOrThrow(ResourceKey<T> id) {
      return (Holder.Reference<T>)lookup(id.registryKey()).flatMap(l -> l.get(id)).orElseThrow(() -> new IllegalStateException("Missing element " + String.valueOf(id)));
    }
    
    default <T> Optional<HolderSet.Named<T>> get(TagKey<T> id) {
      return lookup(id.registry()).flatMap(l -> l.get(id));
    }
    
    default <T> HolderSet.Named<T> getOrThrow(TagKey<T> id) {
      return (HolderSet.Named<T>)lookup(id.registry()).flatMap(l -> l.get(id)).orElseThrow(() -> new IllegalStateException("Missing tag " + String.valueOf(id)));
    }
    
    <T> Optional<? extends HolderGetter<T>> lookup(ResourceKey<? extends Registry<? extends T>> param1ResourceKey);
  }
}
