package net.minecraft.util;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.Keyable;
import java.util.Arrays;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public interface StringRepresentable {
  public static final int PRE_BUILT_MAP_THRESHOLD = 16;
  
  public static class StringRepresentableCodec<S extends StringRepresentable> implements Codec<S> {
    private final Codec<S> codec;
    
    public StringRepresentableCodec(S[] valueArray, Function<String, S> nameResolver, ToIntFunction<S> idResolver) {
      this.codec = ExtraCodecs.orCompressed(
          Codec.stringResolver(StringRepresentable::getSerializedName, nameResolver), 
          ExtraCodecs.idResolverCodec(idResolver, i -> (i >= 0 && i < valueArray.length) ? valueArray[i] : null, -1));
    }
    
    public <T> DataResult<Pair<S, T>> decode(DynamicOps<T> ops, T input) {
      return this.codec.decode(ops, input);
    }
    
    public <T> DataResult<T> encode(S input, DynamicOps<T> ops, T prefix) {
      return this.codec.encode(input, ops, prefix);
    }
  }
  
  public static class EnumCodec<E extends Enum<E> & StringRepresentable> extends StringRepresentableCodec<E> {
    private final Function<String, E> resolver;
    
    public EnumCodec(E[] valueArray, Function<String, E> nameResolver) {
      super(valueArray, nameResolver, rec$ -> rec$.ordinal());
      this.resolver = nameResolver;
    }
    
    public E byName(String name) {
      return this.resolver.apply(name);
    }
    
    public E byName(String name, E _default) {
      return Objects.<E>requireNonNullElse(byName(name), _default);
    }
    
    public E byName(String name, Supplier<? extends E> defaultSupplier) {
      return Objects.requireNonNullElseGet(byName(name), defaultSupplier);
    }
  }
  
  static <E extends Enum<E> & StringRepresentable> EnumCodec<E> fromEnum(Supplier<E[]> values) {
    return fromEnumWithMapping(values, s -> s);
  }
  
  static <E extends Enum<E> & StringRepresentable> EnumCodec<E> fromEnumWithMapping(Supplier<E[]> values, Function<String, String> converter) {
    Enum[] arrayOfEnum = (Enum[])values.get();
    Function<String, E> lookupFunction = createNameLookup((E[])arrayOfEnum, e -> converter.apply(((StringRepresentable)e).getSerializedName()));
    return new EnumCodec<>((E[])arrayOfEnum, lookupFunction);
  }
  
  static <T extends StringRepresentable> Codec<T> fromValues(Supplier<T[]> values) {
    T[] valueArray = values.get();
    Function<String, T> lookupFunction = createNameLookup(valueArray);
    ToIntFunction<T> indexLookup = Util.createIndexLookup(Arrays.asList(valueArray));
    return new StringRepresentableCodec<>(valueArray, lookupFunction, indexLookup);
  }
  
  static <T extends StringRepresentable> Function<String, T> createNameLookup(T[] valueArray) {
    return createNameLookup(valueArray, StringRepresentable::getSerializedName);
  }
  
  static <T> Function<String, T> createNameLookup(T[] valueArray, Function<T, String> converter) {
    if (valueArray.length > 16) {
      Map<String, T> byName = (Map<String, T>)Arrays.<T>stream(valueArray).collect(Collectors.toMap(converter, d -> d));
      Objects.requireNonNull(byName);
      return byName::get;
    } 
    return id -> {
        for (T value : valueArray) {
          if (converter.apply(value).equals(id))
            return value; 
        } 
        return null;
      };
  }
  
  static Keyable keys(final StringRepresentable[] values) {
    return new Keyable() {
        public <T> Stream<T> keys(DynamicOps<T> ops) {
          Objects.requireNonNull(ops);
          return Arrays.<StringRepresentable>stream(values).map(StringRepresentable::getSerializedName).map(ops::createString);
        }
      };
  }
  
  String getSerializedName();
}
