package net.minecraft.core;

import com.google.common.annotations.VisibleForTesting;
import com.mojang.datafixers.util.Either;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.Spliterator;
import java.util.function.Function;
import java.util.stream.Stream;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;

public interface HolderSet<T> extends Iterable<Holder<T>> {
  Stream<Holder<T>> stream();
  
  int size();
  
  boolean isBound();
  
  Either<TagKey<T>, List<Holder<T>>> unwrap();
  
  Optional<Holder<T>> getRandomElement(RandomSource paramRandomSource);
  
  Holder<T> get(int paramInt);
  
  boolean contains(Holder<T> paramHolder);
  
  boolean canSerializeIn(HolderOwner<T> paramHolderOwner);
  
  Optional<TagKey<T>> unwrapKey();
  
  public static abstract class ListBacked<T> implements HolderSet<T> {
    protected abstract List<Holder<T>> contents();
    
    public int size() {
      return contents().size();
    }
    
    public Spliterator<Holder<T>> spliterator() {
      return contents().spliterator();
    }
    
    public Iterator<Holder<T>> iterator() {
      return contents().iterator();
    }
    
    public Stream<Holder<T>> stream() {
      return contents().stream();
    }
    
    public Optional<Holder<T>> getRandomElement(RandomSource random) {
      return Util.getRandomSafe(contents(), random);
    }
    
    public Holder<T> get(int index) {
      return contents().get(index);
    }
    
    public boolean canSerializeIn(HolderOwner<T> owner) {
      return true;
    }
  }
  
  public static final class Direct<T> extends ListBacked<T> {
    private static final Direct<?> EMPTY = new Direct(List.of());
    
    private final List<Holder<T>> contents;
    
    private Set<Holder<T>> contentsSet;
    
    private Direct(List<Holder<T>> contents) {
      this.contents = contents;
    }
    
    protected List<Holder<T>> contents() {
      return this.contents;
    }
    
    public boolean isBound() {
      return true;
    }
    
    public Either<TagKey<T>, List<Holder<T>>> unwrap() {
      return Either.right(this.contents);
    }
    
    public Optional<TagKey<T>> unwrapKey() {
      return Optional.empty();
    }
    
    public boolean contains(Holder<T> value) {
      if (this.contentsSet == null)
        this.contentsSet = Set.copyOf(this.contents); 
      return this.contentsSet.contains(value);
    }
    
    public String toString() {
      return "DirectSet[" + String.valueOf(this.contents) + "]";
    }
    
    public boolean equals(Object obj) {
      if (this == obj)
        return true; 
      if (obj instanceof Direct) {
        Direct<?> direct = (Direct)obj;
        if (this.contents.equals(direct.contents))
          return true; 
      } 
      return false;
    }
    
    public int hashCode() {
      return this.contents.hashCode();
    }
  }
  
  public static class Named<T> extends ListBacked<T> {
    private final HolderOwner<T> owner;
    
    private final TagKey<T> key;
    
    private List<Holder<T>> contents;
    
    Named(HolderOwner<T> owner, TagKey<T> key) {
      this.owner = owner;
      this.key = key;
    }
    
    void bind(List<Holder<T>> contents) {
      this.contents = List.copyOf(contents);
    }
    
    public TagKey<T> key() {
      return this.key;
    }
    
    protected List<Holder<T>> contents() {
      if (this.contents == null)
        throw new IllegalStateException("Trying to access unbound tag '" + String.valueOf(this.key) + "' from registry " + String.valueOf(this.owner)); 
      return this.contents;
    }
    
    public boolean isBound() {
      return (this.contents != null);
    }
    
    public Either<TagKey<T>, List<Holder<T>>> unwrap() {
      return Either.left(this.key);
    }
    
    public Optional<TagKey<T>> unwrapKey() {
      return Optional.of(this.key);
    }
    
    public boolean contains(Holder<T> value) {
      return value.is(this.key);
    }
    
    public String toString() {
      return "NamedSet(" + String.valueOf(this.key) + ")[" + String.valueOf(this.contents) + "]";
    }
    
    public boolean canSerializeIn(HolderOwner<T> context) {
      return this.owner.canSerializeIn(context);
    }
  }
  
  @Deprecated
  @VisibleForTesting
  static <T> Named<T> emptyNamed(HolderOwner<T> owner, TagKey<T> key) {
    return new Named<>(owner, key) {
        protected List<Holder<T>> contents() {
          throw new UnsupportedOperationException("Tag " + String.valueOf(key()) + " can't be dereferenced during construction");
        }
      };
  }
  
  static <T> HolderSet<T> empty() {
    return (HolderSet<T>)Direct.EMPTY;
  }
  
  @SafeVarargs
  static <T> Direct<T> direct(Holder<T>... values) {
    return new Direct<>(List.of(values));
  }
  
  static <T> Direct<T> direct(List<? extends Holder<T>> values) {
    return new Direct<>(List.copyOf(values));
  }
  
  @SafeVarargs
  static <E, T> Direct<T> direct(Function<E, Holder<T>> holderGetter, E... elements) {
    return direct(Stream.<E>of(elements).<Holder<T>>map(holderGetter).toList());
  }
  
  static <E, T> Direct<T> direct(Function<E, Holder<T>> holderGetter, Collection<E> elements) {
    return direct(elements.stream().<Holder<T>>map(holderGetter).toList());
  }
}
