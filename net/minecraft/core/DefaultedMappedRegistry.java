package net.minecraft.core;

import com.mojang.serialization.Lifecycle;
import java.util.Optional;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;

public class DefaultedMappedRegistry<T> extends MappedRegistry<T> implements DefaultedRegistry<T> {
  private final Identifier defaultKey;
  
  private Holder.Reference<T> defaultValue;
  
  public DefaultedMappedRegistry(String defaultKey, ResourceKey<? extends Registry<T>> key, Lifecycle lifecycle, boolean intrusiveHolders) {
    super(key, lifecycle, intrusiveHolders);
    this.defaultKey = Identifier.parse(defaultKey);
  }
  
  public Holder.Reference<T> register(ResourceKey<T> key, T value, RegistrationInfo registrationInfo) {
    Holder.Reference<T> result = super.register(key, value, registrationInfo);
    if (this.defaultKey.equals(key.identifier()))
      this.defaultValue = result; 
    return result;
  }
  
  public int getId(T thing) {
    int id = super.getId(thing);
    return (id == -1) ? super.getId(this.defaultValue.value()) : id;
  }
  
  public Identifier getKey(T thing) {
    Identifier k = super.getKey(thing);
    return (k == null) ? this.defaultKey : k;
  }
  
  public T getValue(Identifier key) {
    T t = super.getValue(key);
    return (t == null) ? this.defaultValue.value() : t;
  }
  
  public Optional<T> getOptional(Identifier key) {
    return Optional.ofNullable(super.getValue(key));
  }
  
  public Optional<Holder.Reference<T>> getAny() {
    return Optional.ofNullable(this.defaultValue);
  }
  
  public T byId(int id) {
    T t = super.byId(id);
    return (t == null) ? this.defaultValue.value() : t;
  }
  
  public Optional<Holder.Reference<T>> getRandom(RandomSource random) {
    return super.getRandom(random).or(() -> Optional.of(this.defaultValue));
  }
  
  public Identifier getDefaultKey() {
    return this.defaultKey;
  }
}
