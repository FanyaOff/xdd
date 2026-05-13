package net.minecraft.core;

import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Iterators;
import com.mojang.serialization.Lifecycle;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectList;
import it.unimi.dsi.fastutil.objects.Reference2IntMap;
import it.unimi.dsi.fastutil.objects.Reference2IntOpenHashMap;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.stream.Stream;
import net.minecraft.core.component.DataComponentLookup;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.tags.TagLoader;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;

public class MappedRegistry<T> implements WritableRegistry<T> {
  private final ResourceKey<? extends Registry<T>> key;
  
  private final ObjectList<Holder.Reference<T>> byId = new ObjectArrayList(256);
  
  private final Reference2IntMap<T> toId;
  
  private final Map<Identifier, Holder.Reference<T>> byLocation;
  
  private final Map<ResourceKey<T>, Holder.Reference<T>> byKey;
  
  private final Map<T, Holder.Reference<T>> byValue;
  
  private final Map<ResourceKey<T>, RegistrationInfo> registrationInfos;
  
  private Lifecycle registryLifecycle;
  
  private final Map<TagKey<T>, HolderSet.Named<T>> frozenTags;
  
  private TagSet<T> allTags;
  
  private DataComponentLookup<T> componentLookup;
  
  private boolean frozen;
  
  private Map<T, Holder.Reference<T>> unregisteredIntrusiveHolders;
  
  public MappedRegistry(ResourceKey<? extends Registry<T>> key, Lifecycle initialLifecycle, boolean intrusiveHolders) {
    this.toId = (Reference2IntMap<T>)Util.make(new Reference2IntOpenHashMap(), t -> t.defaultReturnValue(-1));
    this.byLocation = new HashMap<>();
    this.byKey = new HashMap<>();
    this.byValue = new IdentityHashMap<>();
    this.registrationInfos = new IdentityHashMap<>();
    this.frozenTags = new IdentityHashMap<>();
    this.allTags = TagSet.unbound();
    this.key = key;
    this.registryLifecycle = initialLifecycle;
    if (intrusiveHolders)
      this.unregisteredIntrusiveHolders = new IdentityHashMap<>(); 
  }
  
  public Stream<HolderSet.Named<T>> listTags() {
    return getTags();
  }
  
  public MappedRegistry(ResourceKey<? extends Registry<T>> key, Lifecycle lifecycle) {
    this(key, lifecycle, false);
  }
  
  public ResourceKey<? extends Registry<T>> key() {
    return this.key;
  }
  
  public String toString() {
    return "Registry[" + String.valueOf(this.key) + " (" + String.valueOf(this.registryLifecycle) + ")]";
  }
  
  private void validateWrite() {
    if (this.frozen)
      throw new IllegalStateException("Registry is already frozen"); 
  }
  
  private void validateWrite(ResourceKey<T> key) {
    if (this.frozen)
      throw new IllegalStateException("Registry is already frozen (trying to add key " + String.valueOf(key) + ")"); 
  }
  
  public Holder.Reference<T> register(ResourceKey<T> key, T value, RegistrationInfo registrationInfo) {
    Holder.Reference<T> holder;
    validateWrite(key);
    Objects.requireNonNull(key);
    Objects.requireNonNull(value);
    if (this.byLocation.containsKey(key.identifier()))
      throw (IllegalStateException)Util.pauseInIde(new IllegalStateException("Adding duplicate key '" + String.valueOf(key) + "' to registry")); 
    if (this.byValue.containsKey(value))
      throw (IllegalStateException)Util.pauseInIde(new IllegalStateException("Adding duplicate value '" + String.valueOf(value) + "' to registry")); 
    if (this.unregisteredIntrusiveHolders != null) {
      holder = this.unregisteredIntrusiveHolders.remove(value);
      if (holder == null)
        throw new AssertionError("Missing intrusive holder for " + String.valueOf(key) + ":" + String.valueOf(value)); 
      holder.bindKey(key);
    } else {
      holder = this.byKey.computeIfAbsent(key, k -> Holder.Reference.createStandAlone(this, k));
    } 
    this.byKey.put(key, holder);
    this.byLocation.put(key.identifier(), holder);
    this.byValue.put(value, holder);
    int newId = this.byId.size();
    this.byId.add(holder);
    this.toId.put(value, newId);
    this.registrationInfos.put(key, registrationInfo);
    this.registryLifecycle = this.registryLifecycle.add(registrationInfo.lifecycle());
    return holder;
  }
  
  public Identifier getKey(T thing) {
    Holder.Reference<T> holder = this.byValue.get(thing);
    return (holder != null) ? holder.key().identifier() : null;
  }
  
  public Optional<ResourceKey<T>> getResourceKey(T thing) {
    return Optional.<Holder.Reference>ofNullable(this.byValue.get(thing)).map(Holder.Reference::key);
  }
  
  public int getId(T thing) {
    return this.toId.getInt(thing);
  }
  
  public T getValue(ResourceKey<T> key) {
    return getValueFromNullable(this.byKey.get(key));
  }
  
  public T byId(int id) {
    if (id < 0 || id >= this.byId.size())
      return null; 
    return ((Holder.Reference<T>)this.byId.get(id)).value();
  }
  
  public Optional<Holder.Reference<T>> get(int id) {
    if (id < 0 || id >= this.byId.size())
      return Optional.empty(); 
    return Optional.ofNullable((Holder.Reference<T>)this.byId.get(id));
  }
  
  public Optional<Holder.Reference<T>> get(Identifier id) {
    return Optional.ofNullable(this.byLocation.get(id));
  }
  
  public Optional<Holder.Reference<T>> get(ResourceKey<T> id) {
    return Optional.ofNullable(this.byKey.get(id));
  }
  
  public Optional<Holder.Reference<T>> getAny() {
    return this.byId.isEmpty() ? Optional.<Holder.Reference<T>>empty() : Optional.<Holder.Reference<T>>of((Holder.Reference<T>)this.byId.getFirst());
  }
  
  public Holder<T> wrapAsHolder(T value) {
    Holder.Reference<T> existingHolder = this.byValue.get(value);
    return (existingHolder != null) ? existingHolder : Holder.<T>direct(value);
  }
  
  private Holder.Reference<T> getOrCreateHolderOrThrow(ResourceKey<T> key) {
    return this.byKey.computeIfAbsent(key, id -> {
          if (this.unregisteredIntrusiveHolders != null)
            throw new IllegalStateException("This registry can't create new holders without value"); 
          validateWrite(id);
          return Holder.Reference.createStandAlone(this, id);
        });
  }
  
  public int size() {
    return this.byKey.size();
  }
  
  public Optional<RegistrationInfo> registrationInfo(ResourceKey<T> element) {
    return Optional.ofNullable(this.registrationInfos.get(element));
  }
  
  public Lifecycle registryLifecycle() {
    return this.registryLifecycle;
  }
  
  public Iterator<T> iterator() {
    return Iterators.transform((Iterator)this.byId.iterator(), Holder::value);
  }
  
  public T getValue(Identifier key) {
    Holder.Reference<T> result = this.byLocation.get(key);
    return getValueFromNullable(result);
  }
  
  private static <T> T getValueFromNullable(Holder.Reference<T> result) {
    return (result != null) ? result.value() : null;
  }
  
  public Set<Identifier> keySet() {
    return Collections.unmodifiableSet(this.byLocation.keySet());
  }
  
  public Set<ResourceKey<T>> registryKeySet() {
    return Collections.unmodifiableSet(this.byKey.keySet());
  }
  
  public Set<Map.Entry<ResourceKey<T>, T>> entrySet() {
    return Collections.unmodifiableSet(Util.mapValuesLazy(this.byKey, Holder::value).entrySet());
  }
  
  public Stream<Holder.Reference<T>> listElements() {
    return this.byId.stream();
  }
  
  public Stream<HolderSet.Named<T>> getTags() {
    return this.allTags.getTags();
  }
  
  private HolderSet.Named<T> getOrCreateTagForRegistration(TagKey<T> tag) {
    return this.frozenTags.computeIfAbsent(tag, this::createTag);
  }
  
  private HolderSet.Named<T> createTag(TagKey<T> tag) {
    return new HolderSet.Named<>(this, tag);
  }
  
  public boolean isEmpty() {
    return this.byKey.isEmpty();
  }
  
  public Optional<Holder.Reference<T>> getRandom(RandomSource random) {
    return Util.getRandomSafe((List<Holder.Reference<T>>)this.byId, random);
  }
  
  public boolean containsKey(Identifier key) {
    return this.byLocation.containsKey(key);
  }
  
  public boolean containsKey(ResourceKey<T> key) {
    return this.byKey.containsKey(key);
  }
  
  public DataComponentLookup<T> componentLookup() {
    return Objects.<DataComponentLookup<T>>requireNonNull(this.componentLookup, "Registry not frozen yet");
  }
  
  public Registry<T> freeze() {
    if (this.frozen)
      return this; 
    this.frozen = true;
    this.byValue.forEach((value, holder) -> holder.bindValue(value));
    List<Identifier> unboundEntries = this.byKey.entrySet().stream().filter(e -> !((Holder.Reference)e.getValue()).isBound()).map(e -> ((ResourceKey)e.getKey()).identifier()).sorted().toList();
    if (!unboundEntries.isEmpty())
      throw new IllegalStateException("Unbound values in registry " + String.valueOf(key()) + ": " + String.valueOf(unboundEntries)); 
    if (this.unregisteredIntrusiveHolders != null) {
      if (!this.unregisteredIntrusiveHolders.isEmpty())
        throw new IllegalStateException("Some intrusive holders were not registered: " + String.valueOf(this.unregisteredIntrusiveHolders.values())); 
      this.unregisteredIntrusiveHolders = null;
    } 
    if (this.allTags.isBound())
      throw new IllegalStateException("Tags already present before freezing"); 
    List<Identifier> unboundTags = this.frozenTags.entrySet().stream().filter(e -> !((HolderSet.Named)e.getValue()).isBound()).map(e -> ((TagKey)e.getKey()).location()).sorted().toList();
    if (!unboundTags.isEmpty())
      throw new IllegalStateException("Unbound tags in registry " + String.valueOf(key()) + ": " + String.valueOf(unboundTags)); 
    this.componentLookup = new DataComponentLookup<>((Iterable<? extends Holder<T>>)this.byId);
    this.allTags = TagSet.fromMap(this.frozenTags);
    refreshTagsInHolders();
    return this;
  }
  
  public Holder.Reference<T> createIntrusiveHolder(T value) {
    if (this.unregisteredIntrusiveHolders == null)
      throw new IllegalStateException("This registry can't create intrusive holders"); 
    validateWrite();
    return this.unregisteredIntrusiveHolders.computeIfAbsent(value, v -> Holder.Reference.createIntrusive(this, v));
  }
  
  public Optional<HolderSet.Named<T>> get(TagKey<T> id) {
    return this.allTags.get(id);
  }
  
  private Holder.Reference<T> validateAndUnwrapTagElement(TagKey<T> id, Holder<T> value) {
    if (!value.canSerializeIn(this))
      throw new IllegalStateException("Can't create named set " + String.valueOf(id) + " containing value " + String.valueOf(value) + " from outside registry " + String.valueOf(this)); 
    if (value instanceof Holder.Reference) {
      Holder.Reference<T> reference = (Holder.Reference<T>)value;
      return reference;
    } 
    throw new IllegalStateException("Found direct holder " + String.valueOf(value) + " value in tag " + String.valueOf(id));
  }
  
  public void bindTags(Map<TagKey<T>, List<Holder<T>>> pendingTags) {
    validateWrite();
    pendingTags.forEach((id, values) -> getOrCreateTagForRegistration(id).bind(values));
  }
  
  private void refreshTagsInHolders() {
    Map<Holder.Reference<T>, List<TagKey<T>>> tagsForElement = new IdentityHashMap<>();
    this.byKey.values().forEach(h -> tagsForElement.put(h, new ArrayList()));
    this.allTags.forEach((id, values) -> {
          for (Holder<T> value : (Iterable<Holder<T>>)values) {
            Holder.Reference<T> reference = validateAndUnwrapTagElement(id, value);
            ((List<TagKey>)tagsForElement.get(reference)).add(id);
          } 
        });
    tagsForElement.forEach(Holder.Reference::bindTags);
  }
  
  public void bindAllTagsToEmpty() {
    validateWrite();
    this.frozenTags.values().forEach(e -> e.bind(List.of()));
  }
  
  public HolderGetter<T> createRegistrationLookup() {
    validateWrite();
    return new HolderGetter<>() {
        public Optional<Holder.Reference<T>> get(ResourceKey<T> id) {
          return Optional.of(getOrThrow(id));
        }
        
        public Holder.Reference<T> getOrThrow(ResourceKey<T> id) {
          return MappedRegistry.this.getOrCreateHolderOrThrow(id);
        }
        
        public Optional<HolderSet.Named<T>> get(TagKey<T> id) {
          return Optional.of(getOrThrow(id));
        }
        
        public HolderSet.Named<T> getOrThrow(TagKey<T> id) {
          return MappedRegistry.this.getOrCreateTagForRegistration(id);
        }
      };
  }
  
  public Registry.PendingTags<T> prepareTagReload(TagLoader.LoadResult<T> tags) {
    if (!this.frozen)
      throw new IllegalStateException("Invalid method used for tag loading"); 
    ImmutableMap.Builder<TagKey<T>, HolderSet.Named<T>> pendingTagsBuilder = ImmutableMap.builder();
    final Map<TagKey<T>, List<Holder<T>>> pendingContents = new HashMap<>();
    tags.tags().forEach((id, contents) -> {
          HolderSet.Named<T> tagToAdd = this.frozenTags.get(id);
          if (tagToAdd == null)
            tagToAdd = createTag(id); 
          pendingTagsBuilder.put(id, tagToAdd);
          pendingContents.put(id, List.copyOf(contents));
        });
    final ImmutableMap<TagKey<T>, HolderSet.Named<T>> pendingTags = pendingTagsBuilder.build();
    final HolderLookup.RegistryLookup<T> patchedHolder = new HolderLookup.RegistryLookup.Delegate<>() {
        public HolderLookup.RegistryLookup<T> parent() {
          return MappedRegistry.this;
        }
        
        public Optional<HolderSet.Named<T>> get(TagKey<T> id) {
          return Optional.ofNullable((HolderSet.Named<T>)pendingTags.get(id));
        }
        
        public Stream<HolderSet.Named<T>> listTags() {
          return pendingTags.values().stream();
        }
      };
    return new Registry.PendingTags<>() {
        public ResourceKey<? extends Registry<? extends T>> key() {
          return MappedRegistry.this.key();
        }
        
        public int size() {
          return pendingContents.size();
        }
        
        public HolderLookup.RegistryLookup<T> lookup() {
          return patchedHolder;
        }
        
        public void apply() {
          pendingTags.forEach((id, tag) -> {
                List<Holder<T>> values = (List<Holder<T>>)pendingContents.getOrDefault(id, List.of());
                tag.bind(values);
              });
          MappedRegistry.this.allTags = MappedRegistry.TagSet.fromMap((Map<TagKey<T>, HolderSet.Named<T>>)pendingTags);
          MappedRegistry.this.refreshTagsInHolders();
        }
      };
  }
  
  private static interface TagSet<T> {
    static <T> TagSet<T> unbound() {
      return new TagSet<>() {
          public boolean isBound() {
            return false;
          }
          
          public Optional<HolderSet.Named<T>> get(TagKey<T> id) {
            throw new IllegalStateException("Tags not bound, trying to access " + String.valueOf(id));
          }
          
          public void forEach(BiConsumer<? super TagKey<T>, ? super HolderSet.Named<T>> action) {
            throw new IllegalStateException("Tags not bound");
          }
          
          public Stream<HolderSet.Named<T>> getTags() {
            throw new IllegalStateException("Tags not bound");
          }
        };
    }
    
    static <T> TagSet<T> fromMap(final Map<TagKey<T>, HolderSet.Named<T>> tags) {
      return new TagSet<>() {
          public boolean isBound() {
            return true;
          }
          
          public Optional<HolderSet.Named<T>> get(TagKey<T> id) {
            return Optional.ofNullable((HolderSet.Named<T>)tags.get(id));
          }
          
          public void forEach(BiConsumer<? super TagKey<T>, ? super HolderSet.Named<T>> action) {
            tags.forEach((BiConsumer)action);
          }
          
          public Stream<HolderSet.Named<T>> getTags() {
            return tags.values().stream();
          }
        };
    }
    
    boolean isBound();
    
    Optional<HolderSet.Named<T>> get(TagKey<T> param1TagKey);
    
    void forEach(BiConsumer<? super TagKey<T>, ? super HolderSet.Named<T>> param1BiConsumer);
    
    Stream<HolderSet.Named<T>> getTags();
  }
}
