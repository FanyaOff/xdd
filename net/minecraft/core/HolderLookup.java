package net.minecraft.core;

import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.Lifecycle;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.flag.FeatureElement;
import net.minecraft.world.flag.FeatureFlagSet;

public interface HolderLookup<T> extends HolderGetter<T> {
  Stream<Holder.Reference<T>> listElements();
  
  default Stream<ResourceKey<T>> listElementIds() {
    return listElements().map(Holder.Reference::key);
  }
  
  Stream<HolderSet.Named<T>> listTags();
  
  default Stream<TagKey<T>> listTagIds() {
    return listTags().map(HolderSet.Named::key);
  }
  
  public static interface RegistryLookup<T> extends HolderLookup<T>, HolderOwner<T> {
    default RegistryLookup<T> filterFeatures(FeatureFlagSet enabledFeatures) {
      if (FeatureElement.FILTERED_REGISTRIES.contains(key()))
        return filterElements(t -> ((FeatureElement)t).isEnabled(enabledFeatures)); 
      return this;
    }
    
    default RegistryLookup<T> filterElements(final Predicate<T> filter) {
      return new Delegate<>() {
          public HolderLookup.RegistryLookup<T> parent() {
            return RegistryLookup.this;
          }
          
          public Optional<Holder.Reference<T>> get(ResourceKey<T> id) {
            return parent().get(id).filter(holder -> filter.test(holder.value()));
          }
          
          public Stream<Holder.Reference<T>> listElements() {
            return parent().listElements().filter(e -> filter.test(e.value()));
          }
        };
    }
    
    ResourceKey<? extends Registry<? extends T>> key();
    
    Lifecycle registryLifecycle();
    
    public static interface Delegate<T> extends RegistryLookup<T> {
      HolderLookup.RegistryLookup<T> parent();
      
      default ResourceKey<? extends Registry<? extends T>> key() {
        return parent().key();
      }
      
      default Lifecycle registryLifecycle() {
        return parent().registryLifecycle();
      }
      
      default Optional<Holder.Reference<T>> get(ResourceKey<T> id) {
        return parent().get(id);
      }
      
      default Stream<Holder.Reference<T>> listElements() {
        return parent().listElements();
      }
      
      default Optional<HolderSet.Named<T>> get(TagKey<T> id) {
        return parent().get(id);
      }
      
      default Stream<HolderSet.Named<T>> listTags() {
        return parent().listTags();
      }
    }
  }
  
  public static interface Provider extends HolderGetter.Provider {
    default Stream<HolderLookup.RegistryLookup<?>> listRegistries() {
      return listRegistryKeys().map(this::lookupOrThrow);
    }
    
    default <T> HolderLookup.RegistryLookup<T> lookupOrThrow(ResourceKey<? extends Registry<? extends T>> key) {
      return (HolderLookup.RegistryLookup<T>)lookup(key).orElseThrow(() -> new IllegalStateException("Registry " + String.valueOf(key.identifier()) + " not found"));
    }
    
    default <V> RegistryOps<V> createSerializationContext(DynamicOps<V> parent) {
      return RegistryOps.create(parent, this);
    }
    
    static Provider create(Stream<HolderLookup.RegistryLookup<?>> lookups) {
      final Map<ResourceKey<? extends Registry<?>>, HolderLookup.RegistryLookup<?>> map = (Map<ResourceKey<? extends Registry<?>>, HolderLookup.RegistryLookup<?>>)lookups.collect(Collectors.toUnmodifiableMap(HolderLookup.RegistryLookup::key, e -> e));
      return new Provider() {
          public Stream<ResourceKey<? extends Registry<?>>> listRegistryKeys() {
            return map.keySet().stream();
          }
          
          public <T> Optional<HolderLookup.RegistryLookup<T>> lookup(ResourceKey<? extends Registry<? extends T>> key) {
            return Optional.ofNullable((HolderLookup.RegistryLookup<T>)map.get(key));
          }
        };
    }
    
    default Lifecycle allRegistriesLifecycle() {
      return listRegistries().<Lifecycle>map(HolderLookup.RegistryLookup::registryLifecycle).reduce(Lifecycle.stable(), Lifecycle::add);
    }
    
    Stream<ResourceKey<? extends Registry<?>>> listRegistryKeys();
    
    <T> Optional<? extends HolderLookup.RegistryLookup<T>> lookup(ResourceKey<? extends Registry<? extends T>> param1ResourceKey);
  }
}
