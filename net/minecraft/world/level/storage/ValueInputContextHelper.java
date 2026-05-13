package net.minecraft.world.level.storage;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapCodec;
import java.util.Collections;
import java.util.Iterator;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.Tag;

public class ValueInputContextHelper {
  private final HolderLookup.Provider lookup;
  
  private final DynamicOps<Tag> ops;
  
  private final ValueInput.ValueInputList emptyChildList = new ValueInput.ValueInputList(this) {
      public boolean isEmpty() {
        return true;
      }
      
      public Stream<ValueInput> stream() {
        return Stream.empty();
      }
      
      public Iterator<ValueInput> iterator() {
        return Collections.emptyIterator();
      }
    };
  
  private final ValueInput.TypedInputList<Object> emptyTypedList = new ValueInput.TypedInputList<>(this) {
      public boolean isEmpty() {
        return true;
      }
      
      public Stream<Object> stream() {
        return Stream.empty();
      }
      
      public Iterator<Object> iterator() {
        return Collections.emptyIterator();
      }
    };
  
  private final ValueInput empty = new ValueInput() {
      public <T> Optional<T> read(String name, Codec<T> codec) {
        return Optional.empty();
      }
      
      public <T> Optional<T> read(MapCodec<T> codec) {
        return Optional.empty();
      }
      
      public Optional<ValueInput> child(String name) {
        return Optional.empty();
      }
      
      public ValueInput childOrEmpty(String name) {
        return this;
      }
      
      public Optional<ValueInput.ValueInputList> childrenList(String name) {
        return Optional.empty();
      }
      
      public ValueInput.ValueInputList childrenListOrEmpty(String name) {
        return ValueInputContextHelper.this.emptyChildList;
      }
      
      public <T> Optional<ValueInput.TypedInputList<T>> list(String name, Codec<T> codec) {
        return Optional.empty();
      }
      
      public <T> ValueInput.TypedInputList<T> listOrEmpty(String name, Codec<T> codec) {
        return ValueInputContextHelper.this.emptyTypedList();
      }
      
      public boolean getBooleanOr(String name, boolean defaultValue) {
        return defaultValue;
      }
      
      public byte getByteOr(String name, byte defaultValue) {
        return defaultValue;
      }
      
      public int getShortOr(String name, short defaultValue) {
        return defaultValue;
      }
      
      public Optional<Integer> getInt(String name) {
        return Optional.empty();
      }
      
      public int getIntOr(String name, int defaultValue) {
        return defaultValue;
      }
      
      public long getLongOr(String name, long defaultValue) {
        return defaultValue;
      }
      
      public Optional<Long> getLong(String name) {
        return Optional.empty();
      }
      
      public float getFloatOr(String name, float defaultValue) {
        return defaultValue;
      }
      
      public double getDoubleOr(String name, double defaultValue) {
        return defaultValue;
      }
      
      public Optional<String> getString(String name) {
        return Optional.empty();
      }
      
      public String getStringOr(String name, String defaultValue) {
        return defaultValue;
      }
      
      public HolderLookup.Provider lookup() {
        return ValueInputContextHelper.this.lookup;
      }
      
      public Optional<int[]> getIntArray(String name) {
        return Optional.empty();
      }
    };
  
  public ValueInputContextHelper(HolderLookup.Provider lookup, DynamicOps<Tag> ops) {
    this.lookup = lookup;
    this.ops = lookup.createSerializationContext(ops);
  }
  
  public DynamicOps<Tag> ops() {
    return this.ops;
  }
  
  public HolderLookup.Provider lookup() {
    return this.lookup;
  }
  
  public ValueInput empty() {
    return this.empty;
  }
  
  public ValueInput.ValueInputList emptyList() {
    return this.emptyChildList;
  }
  
  public <T> ValueInput.TypedInputList<T> emptyTypedList() {
    return (ValueInput.TypedInputList<T>)this.emptyTypedList;
  }
}
