package net.minecraft.core.component;

import it.unimi.dsi.fastutil.objects.ObjectIterator;
import it.unimi.dsi.fastutil.objects.Reference2ObjectArrayMap;
import it.unimi.dsi.fastutil.objects.Reference2ObjectMap;
import it.unimi.dsi.fastutil.objects.Reference2ObjectMaps;
import it.unimi.dsi.fastutil.objects.ReferenceArraySet;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public final class PatchedDataComponentMap implements DataComponentMap {
  private final DataComponentMap prototype;
  
  private Reference2ObjectMap<DataComponentType<?>, Optional<?>> patch;
  
  private boolean copyOnWrite;
  
  public PatchedDataComponentMap(DataComponentMap prototype) {
    this(prototype, Reference2ObjectMaps.emptyMap(), true);
  }
  
  private PatchedDataComponentMap(DataComponentMap prototype, Reference2ObjectMap<DataComponentType<?>, Optional<?>> patch, boolean copyOnWrite) {
    this.prototype = prototype;
    this.patch = patch;
    this.copyOnWrite = copyOnWrite;
  }
  
  public static PatchedDataComponentMap fromPatch(DataComponentMap prototype, DataComponentPatch patch) {
    if (isPatchSanitized(prototype, patch.map))
      return new PatchedDataComponentMap(prototype, patch.map, true); 
    PatchedDataComponentMap map = new PatchedDataComponentMap(prototype);
    map.applyPatch(patch);
    return map;
  }
  
  private static boolean isPatchSanitized(DataComponentMap prototype, Reference2ObjectMap<DataComponentType<?>, Optional<?>> patch) {
    for (ObjectIterator<Map.Entry<DataComponentType<?>, Optional<?>>> objectIterator = Reference2ObjectMaps.fastIterable(patch).iterator(); objectIterator.hasNext(); ) {
      Map.Entry<DataComponentType<?>, Optional<?>> entry = objectIterator.next();
      Object defaultValue = prototype.get(entry.getKey());
      Optional<?> value = entry.getValue();
      if (value.isPresent() && value.get().equals(defaultValue))
        return false; 
      if (value.isEmpty() && defaultValue == null)
        return false; 
    } 
    return true;
  }
  
  public <T> T get(DataComponentType<? extends T> type) {
    return DataComponentPatch.getFromPatchAndPrototype(this.patch, this.prototype, type);
  }
  
  public boolean hasNonDefault(DataComponentType<?> type) {
    return this.patch.containsKey(type);
  }
  
  public <T> T set(DataComponentType<T> type, T value) {
    Optional<T> lastValue;
    ensureMapOwnership();
    T defaultValue = this.prototype.get(type);
    if (Objects.equals(value, defaultValue)) {
      lastValue = (Optional<T>)this.patch.remove(type);
    } else {
      lastValue = (Optional<T>)this.patch.put(type, Optional.ofNullable(value));
    } 
    if (lastValue != null)
      return lastValue.orElse(defaultValue); 
    return defaultValue;
  }
  
  public <T> T set(TypedDataComponent<T> value) {
    return set(value.type(), value.value());
  }
  
  public <T> T remove(DataComponentType<? extends T> type) {
    Optional<? extends T> lastValue;
    ensureMapOwnership();
    T defaultValue = this.prototype.get(type);
    if (defaultValue != null) {
      lastValue = (Optional<? extends T>)this.patch.put(type, Optional.empty());
    } else {
      lastValue = (Optional<? extends T>)this.patch.remove(type);
    } 
    if (lastValue != null)
      return lastValue.orElse(null); 
    return defaultValue;
  }
  
  public void applyPatch(DataComponentPatch patch) {
    ensureMapOwnership();
    for (ObjectIterator<Map.Entry<DataComponentType<?>, Optional<?>>> objectIterator = Reference2ObjectMaps.fastIterable(patch.map).iterator(); objectIterator.hasNext(); ) {
      Map.Entry<DataComponentType<?>, Optional<?>> entry = objectIterator.next();
      applyPatch(entry.getKey(), entry.getValue());
    } 
  }
  
  private void applyPatch(DataComponentType<?> type, Optional<?> value) {
    Object defaultValue = this.prototype.get(type);
    if (value.isPresent()) {
      if (value.get().equals(defaultValue)) {
        this.patch.remove(type);
      } else {
        this.patch.put(type, value);
      } 
    } else if (defaultValue != null) {
      this.patch.put(type, Optional.empty());
    } else {
      this.patch.remove(type);
    } 
  }
  
  public void restorePatch(DataComponentPatch patch) {
    ensureMapOwnership();
    this.patch.clear();
    this.patch.putAll((Map)patch.map);
  }
  
  public void clearPatch() {
    ensureMapOwnership();
    this.patch.clear();
  }
  
  public void setAll(DataComponentMap components) {
    for (TypedDataComponent<?> entry : (Iterable<TypedDataComponent<?>>)components)
      entry.applyTo(this); 
  }
  
  private void ensureMapOwnership() {
    if (this.copyOnWrite) {
      this.patch = new Reference2ObjectArrayMap(this.patch);
      this.copyOnWrite = false;
    } 
  }
  
  public Set<DataComponentType<?>> keySet() {
    if (this.patch.isEmpty())
      return this.prototype.keySet(); 
    ReferenceArraySet<DataComponentType> referenceArraySet = new ReferenceArraySet(this.prototype.keySet());
    for (ObjectIterator<Reference2ObjectMap.Entry<DataComponentType<?>, Optional<?>>> objectIterator = Reference2ObjectMaps.fastIterable(this.patch).iterator(); objectIterator.hasNext(); ) {
      Reference2ObjectMap.Entry<DataComponentType<?>, Optional<?>> entry = objectIterator.next();
      Optional<?> value = (Optional)entry.getValue();
      if (value.isPresent()) {
        referenceArraySet.add((DataComponentType)entry.getKey());
        continue;
      } 
      referenceArraySet.remove(entry.getKey());
    } 
    return (Set)referenceArraySet;
  }
  
  public Iterator<TypedDataComponent<?>> iterator() {
    if (this.patch.isEmpty())
      return this.prototype.iterator(); 
    List<TypedDataComponent<?>> components = new ArrayList<>(this.patch.size() + this.prototype.size());
    for (ObjectIterator<Reference2ObjectMap.Entry<DataComponentType<?>, Optional<?>>> objectIterator = Reference2ObjectMaps.fastIterable(this.patch).iterator(); objectIterator.hasNext(); ) {
      Reference2ObjectMap.Entry<DataComponentType<?>, Optional<?>> entry = objectIterator.next();
      if (((Optional)entry.getValue()).isPresent())
        components.add(TypedDataComponent.createUnchecked((DataComponentType)entry.getKey(), ((Optional)entry.getValue()).get())); 
    } 
    for (TypedDataComponent<?> component : (Iterable<TypedDataComponent<?>>)this.prototype) {
      if (!this.patch.containsKey(component.type()))
        components.add(component); 
    } 
    return components.iterator();
  }
  
  public int size() {
    int size = this.prototype.size();
    for (ObjectIterator<Reference2ObjectMap.Entry<DataComponentType<?>, Optional<?>>> objectIterator = Reference2ObjectMaps.fastIterable(this.patch).iterator(); objectIterator.hasNext(); ) {
      Reference2ObjectMap.Entry<DataComponentType<?>, Optional<?>> entry = objectIterator.next();
      boolean inPatch = ((Optional)entry.getValue()).isPresent();
      boolean inPrototype = this.prototype.has((DataComponentType)entry.getKey());
      if (inPatch != inPrototype)
        size += inPatch ? 1 : -1; 
    } 
    return size;
  }
  
  public DataComponentPatch asPatch() {
    if (this.patch.isEmpty())
      return DataComponentPatch.EMPTY; 
    this.copyOnWrite = true;
    return new DataComponentPatch(this.patch);
  }
  
  public PatchedDataComponentMap copy() {
    this.copyOnWrite = true;
    return new PatchedDataComponentMap(this.prototype, this.patch, true);
  }
  
  public DataComponentMap toImmutableMap() {
    if (this.patch.isEmpty())
      return this.prototype; 
    return copy();
  }
  
  public boolean equals(Object obj) {
    if (this == obj)
      return true; 
    if (obj instanceof PatchedDataComponentMap) {
      PatchedDataComponentMap otherMap = (PatchedDataComponentMap)obj;
      if (this.prototype.equals(otherMap.prototype) && this.patch.equals(otherMap.patch))
        return true; 
    } 
    return false;
  }
  
  public int hashCode() {
    return this.prototype.hashCode() + this.patch.hashCode() * 31;
  }
  
  public String toString() {
    return "{" + (String)stream().map(TypedDataComponent::toString).collect(Collectors.joining(", ")) + "}";
  }
}
