package net.minecraft.world.level.block.state.properties;

import com.google.common.collect.ImmutableMap;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import net.minecraft.util.StringRepresentable;

public final class EnumProperty<T extends Enum<T> & StringRepresentable> extends Property<T> {
  private final List<T> values;
  
  private final Map<String, T> names;
  
  private final int[] ordinalToIndex;
  
  private EnumProperty(String name, Class<T> clazz, List<T> values) {
    super(name, clazz);
    if (values.isEmpty())
      throw new IllegalArgumentException("Trying to make empty EnumProperty '" + name + "'"); 
    this.values = List.copyOf(values);
    Enum[] arrayOfEnum = (Enum[])clazz.getEnumConstants();
    this.ordinalToIndex = new int[arrayOfEnum.length];
    for (Enum enum_ : arrayOfEnum)
      this.ordinalToIndex[enum_.ordinal()] = values.indexOf(enum_); 
    ImmutableMap.Builder<String, T> names = ImmutableMap.builder();
    for (T value : (Iterable<T>)values) {
      String key = ((StringRepresentable)value).getSerializedName();
      names.put(key, value);
    } 
    this.names = (Map<String, T>)names.buildOrThrow();
  }
  
  public List<T> getPossibleValues() {
    return this.values;
  }
  
  public Optional<T> getValue(String name) {
    return Optional.ofNullable(this.names.get(name));
  }
  
  public String getName(T value) {
    return ((StringRepresentable)value).getSerializedName();
  }
  
  public int getInternalIndex(T value) {
    return this.ordinalToIndex[value.ordinal()];
  }
  
  public boolean equals(Object o) {
    if (this == o)
      return true; 
    if (o instanceof EnumProperty) {
      EnumProperty<?> that = (EnumProperty)o;
      if (super.equals(o))
        return this.values.equals(that.values); 
    } 
    return false;
  }
  
  public int generateHashCode() {
    int result = super.generateHashCode();
    result = 31 * result + this.values.hashCode();
    return result;
  }
  
  public static <T extends Enum<T> & StringRepresentable> EnumProperty<T> create(String name, Class<T> clazz) {
    return create(name, clazz, t -> true);
  }
  
  public static <T extends Enum<T> & StringRepresentable> EnumProperty<T> create(String name, Class<T> clazz, Predicate<T> filter) {
    return create(name, clazz, (List<T>)Arrays.<T>stream(clazz.getEnumConstants()).filter(filter).collect(Collectors.toList()));
  }
  
  @SafeVarargs
  public static <T extends Enum<T> & StringRepresentable> EnumProperty<T> create(String name, Class<T> clazz, T... values) {
    return create(name, clazz, List.of(values));
  }
  
  public static <T extends Enum<T> & StringRepresentable> EnumProperty<T> create(String name, Class<T> clazz, List<T> values) {
    return new EnumProperty<>(name, clazz, values);
  }
}
