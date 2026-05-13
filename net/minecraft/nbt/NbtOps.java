package net.minecraft.nbt;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapLike;
import com.mojang.serialization.RecordBuilder;
import it.unimi.dsi.fastutil.bytes.ByteArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.stream.Collector;
import java.util.stream.IntStream;
import java.util.stream.LongStream;
import java.util.stream.Stream;
import net.minecraft.util.Util;

public class NbtOps implements DynamicOps<Tag> {
  public static final NbtOps INSTANCE = new NbtOps();
  
  public Tag empty() {
    return EndTag.INSTANCE;
  }
  
  public Tag emptyList() {
    return new ListTag();
  }
  
  public Tag emptyMap() {
    return new CompoundTag();
  }
  
  public <U> U convertTo(DynamicOps<U> outOps, Tag input) {
    assert false : "Decompilation failed at line #50 -> offsets [0, 510]";
    assert false : "Decompilation failed at line #51 -> offsets [94]";
    assert false : "Decompilation failed at line #52 -> offsets [109]";
    assert false : "Decompilation failed at line #53 -> offsets [154]";
    assert false : "Decompilation failed at line #54 -> offsets [199]";
    assert false : "Decompilation failed at line #55 -> offsets [244]";
    assert false : "Decompilation failed at line #56 -> offsets [289]";
    assert false : "Decompilation failed at line #57 -> offsets [335]";
    assert false : "Decompilation failed at line #58 -> offsets [381]";
    assert false : "Decompilation failed at line #59 -> offsets [404]";
    assert false : "Decompilation failed at line #60 -> offsets [432]";
    assert false : "Decompilation failed at line #61 -> offsets [448]";
    assert false : "Decompilation failed at line #62 -> offsets [464]";
    assert false : "Decompilation failed at line #63 -> offsets [487, 511]";
  }
  
  public DataResult<Number> getNumberValue(Tag input) {
    return input.asNumber()
      .<DataResult<Number>>map(DataResult::success)
      .orElseGet(() -> DataResult.error(() -> "Not a number"));
  }
  
  public Tag createNumeric(Number i) {
    return DoubleTag.valueOf(i.doubleValue());
  }
  
  public Tag createByte(byte value) {
    return ByteTag.valueOf(value);
  }
  
  public Tag createShort(short value) {
    return ShortTag.valueOf(value);
  }
  
  public Tag createInt(int value) {
    return IntTag.valueOf(value);
  }
  
  public Tag createLong(long value) {
    return LongTag.valueOf(value);
  }
  
  public Tag createFloat(float value) {
    return FloatTag.valueOf(value);
  }
  
  public Tag createDouble(double value) {
    return DoubleTag.valueOf(value);
  }
  
  public DataResult<Boolean> getBooleanValue(Tag input) {
    return getNumberValue(input).map(value -> (value.doubleValue() != 0.0D));
  }
  
  public Tag createBoolean(boolean value) {
    return ByteTag.valueOf(value);
  }
  
  public DataResult<String> getStringValue(Tag input) {
    if (input instanceof StringTag) {
      StringTag stringTag = (StringTag)input;
      try {
        String str1 = stringTag.value(), value = str1;
        return DataResult.success(value);
      } catch (Throwable e) {
        throw new MatchException(e.toString(), e);
      } 
    } 
    return DataResult.error(() -> "Not a string");
  }
  
  public Tag createString(String value) {
    return StringTag.valueOf(value);
  }
  
  public DataResult<Tag> mergeToList(Tag list, Tag value) {
    return createCollector(list)
      .map(collector -> DataResult.success(collector.accept(value).result()))
      .orElseGet(() -> DataResult.error(() -> "mergeToList called with not a list: " + String.valueOf(list), list));
  }
  
  public DataResult<Tag> mergeToList(Tag list, List<Tag> values) {
    return createCollector(list)
      .map(collector -> DataResult.success(collector.acceptAll(values).result()))
      .orElseGet(() -> DataResult.error(() -> "mergeToList called with not a list: " + String.valueOf(list), list));
  }
  
  public DataResult<Tag> mergeToMap(Tag map, Tag key, Tag value) {
    if (!(map instanceof CompoundTag) && !(map instanceof EndTag))
      return DataResult.error(() -> "mergeToMap called with not a map: " + String.valueOf(map), map); 
    if (key instanceof StringTag) {
      StringTag stringTag = (StringTag)key;
      try {
        String str1 = stringTag.value(), stringKey = str1;
        CompoundTag tag = (CompoundTag)map, output = (map instanceof CompoundTag) ? tag.shallowCopy() : new CompoundTag();
        output.put(stringKey, value);
        return DataResult.success(output);
      } catch (Throwable e) {
        throw new MatchException(e.toString(), e);
      } 
    } 
    return DataResult.error(() -> "key is not a string: " + String.valueOf(key), map);
  }
  
  public DataResult<Tag> mergeToMap(Tag map, MapLike<Tag> values) {
    if (!(map instanceof CompoundTag) && !(map instanceof EndTag))
      return DataResult.error(() -> "mergeToMap called with not a map: " + String.valueOf(map), map); 
    Iterator<Pair<Tag, Tag>> valuesIterator = values.entries().iterator();
    if (!valuesIterator.hasNext()) {
      if (map == empty())
        return DataResult.success(emptyMap()); 
      return DataResult.success(map);
    } 
    CompoundTag tag = (CompoundTag)map, output = (map instanceof CompoundTag) ? tag.shallowCopy() : new CompoundTag();
    List<Tag> missed = new ArrayList<>();
    valuesIterator.forEachRemaining(entry -> {
          Tag key = (Tag)entry.getFirst();
          if (key instanceof StringTag) {
            StringTag $b$0 = (StringTag)key;
            try {
              String patt1$temp = $b$0.value(), stringKey = patt1$temp;
              output.put(stringKey, (Tag)entry.getSecond());
            } catch (Throwable e) {
              throw new MatchException(e.toString(), e);
            } 
          } else {
            missed.add(key);
            return;
          } 
        });
    if (!missed.isEmpty())
      return DataResult.error(() -> "some keys are not strings: " + String.valueOf(missed), output); 
    return DataResult.success(output);
  }
  
  public DataResult<Tag> mergeToMap(Tag map, Map<Tag, Tag> values) {
    if (!(map instanceof CompoundTag) && !(map instanceof EndTag))
      return DataResult.error(() -> "mergeToMap called with not a map: " + String.valueOf(map), map); 
    if (values.isEmpty()) {
      if (map == empty())
        return DataResult.success(emptyMap()); 
      return DataResult.success(map);
    } 
    CompoundTag tag = (CompoundTag)map, output = (map instanceof CompoundTag) ? tag.shallowCopy() : new CompoundTag();
    List<Tag> missed = new ArrayList<>();
    Iterator<Map.Entry<Tag, Tag>> iterator = values.entrySet().iterator();
    while (true) {
      if (iterator.hasNext()) {
        Map.Entry<Tag, Tag> entry = iterator.next();
        Tag key = entry.getKey();
        if (key instanceof StringTag) {
          StringTag stringTag = (StringTag)key;
          try {
            String str1 = stringTag.value(), stringKey = str1;
            output.put(stringKey, entry.getValue());
          } catch (Throwable e) {
            throw new MatchException(e.toString(), e);
          } 
          continue;
        } 
        missed.add(key);
        continue;
      } 
      if (!missed.isEmpty())
        return DataResult.error(() -> "some keys are not strings: " + String.valueOf(missed), output); 
      return DataResult.success(output);
    } 
  }
  
  public DataResult<Stream<Pair<Tag, Tag>>> getMapValues(Tag input) {
    if (input instanceof CompoundTag) {
      CompoundTag tag = (CompoundTag)input;
      return DataResult.success(tag.entrySet().stream().map(entry -> Pair.of(createString((String)entry.getKey()), entry.getValue())));
    } 
    return DataResult.error(() -> "Not a map: " + String.valueOf(input));
  }
  
  public DataResult<Consumer<BiConsumer<Tag, Tag>>> getMapEntries(Tag input) {
    if (input instanceof CompoundTag) {
      CompoundTag tag = (CompoundTag)input;
      return DataResult.success(c -> {
            for (Map.Entry<String, Tag> entry : tag.entrySet())
              c.accept(createString(entry.getKey()), entry.getValue()); 
          });
    } 
    return DataResult.error(() -> "Not a map: " + String.valueOf(input));
  }
  
  public DataResult<MapLike<Tag>> getMap(Tag input) {
    if (input instanceof CompoundTag) {
      final CompoundTag tag = (CompoundTag)input;
      return DataResult.success(new MapLike<>() {
            public Tag get(Tag key) {
              if (key instanceof StringTag) {
                StringTag stringTag = (StringTag)key;
                try {
                  String str1 = stringTag.value(), stringKey = str1;
                  return tag.get(stringKey);
                } catch (Throwable e) {
                  throw new MatchException(e.toString(), e);
                } 
              } 
              throw new UnsupportedOperationException("Cannot get map entry with non-string key: " + String.valueOf(key));
            }
            
            public Tag get(String key) {
              return tag.get(key);
            }
            
            public Stream<Pair<Tag, Tag>> entries() {
              return tag.entrySet().stream().map(entry -> Pair.of(NbtOps.this.createString((String)entry.getKey()), entry.getValue()));
            }
            
            public String toString() {
              return "MapLike[" + String.valueOf(tag) + "]";
            }
          });
    } 
    return DataResult.error(() -> "Not a map: " + String.valueOf(input));
  }
  
  public Tag createMap(Stream<Pair<Tag, Tag>> map) {
    CompoundTag tag = new CompoundTag();
    map.forEach(entry -> {
          Tag key = (Tag)entry.getFirst();
          Tag value = (Tag)entry.getSecond();
          if (key instanceof StringTag) {
            StringTag $b$0 = (StringTag)key;
            try {
              String patt1$temp = $b$0.value(), stringKey = patt1$temp;
              tag.put(stringKey, value);
            } catch (Throwable e) {
              throw new MatchException(e.toString(), e);
            } 
          } else {
            throw new UnsupportedOperationException("Cannot create map with non-string key: " + String.valueOf(key));
          } 
        });
    return tag;
  }
  
  public DataResult<Stream<Tag>> getStream(Tag input) {
    if (input instanceof CollectionTag) {
      CollectionTag collection = (CollectionTag)input;
      return DataResult.success(collection.stream());
    } 
    return DataResult.error(() -> "Not a list");
  }
  
  public DataResult<Consumer<Consumer<Tag>>> getList(Tag input) {
    if (input instanceof CollectionTag) {
      CollectionTag collection = (CollectionTag)input;
      Objects.requireNonNull(collection);
      return DataResult.success(collection::forEach);
    } 
    return DataResult.error(() -> "Not a list: " + String.valueOf(input));
  }
  
  public DataResult<ByteBuffer> getByteBuffer(Tag input) {
    if (input instanceof ByteArrayTag) {
      ByteArrayTag array = (ByteArrayTag)input;
      return DataResult.success(ByteBuffer.wrap(array.getAsByteArray()));
    } 
    return DynamicOps.super.getByteBuffer(input);
  }
  
  public Tag createByteList(ByteBuffer input) {
    ByteBuffer wholeBuffer = input.duplicate().clear();
    byte[] bytes = new byte[input.capacity()];
    wholeBuffer.get(0, bytes, 0, bytes.length);
    return new ByteArrayTag(bytes);
  }
  
  public DataResult<IntStream> getIntStream(Tag input) {
    if (input instanceof IntArrayTag) {
      IntArrayTag array = (IntArrayTag)input;
      return DataResult.success(Arrays.stream(array.getAsIntArray()));
    } 
    return DynamicOps.super.getIntStream(input);
  }
  
  public Tag createIntList(IntStream input) {
    return new IntArrayTag(input.toArray());
  }
  
  public DataResult<LongStream> getLongStream(Tag input) {
    if (input instanceof LongArrayTag) {
      LongArrayTag array = (LongArrayTag)input;
      return DataResult.success(Arrays.stream(array.getAsLongArray()));
    } 
    return DynamicOps.super.getLongStream(input);
  }
  
  public Tag createLongList(LongStream input) {
    return new LongArrayTag(input.toArray());
  }
  
  public Tag createList(Stream<Tag> input) {
    return new ListTag((List<Tag>)input.collect((Collector)Util.toMutableList()));
  }
  
  public Tag remove(Tag input, String key) {
    if (input instanceof CompoundTag) {
      CompoundTag tag = (CompoundTag)input;
      CompoundTag result = tag.shallowCopy();
      result.remove(key);
      return result;
    } 
    return input;
  }
  
  public String toString() {
    return "NBT";
  }
  
  public RecordBuilder<Tag> mapBuilder() {
    return new NbtRecordBuilder(this);
  }
  
  private class NbtRecordBuilder extends RecordBuilder.AbstractStringBuilder<Tag, CompoundTag> {
    protected NbtRecordBuilder(NbtOps this$0) {
      super(this$0);
    }
    
    protected CompoundTag initBuilder() {
      return new CompoundTag();
    }
    
    protected CompoundTag append(String key, Tag value, CompoundTag builder) {
      builder.put(key, value);
      return builder;
    }
    
    protected DataResult<Tag> build(CompoundTag builder, Tag prefix) {
      if (prefix == null || prefix == EndTag.INSTANCE)
        return DataResult.success(builder); 
      if (prefix instanceof CompoundTag) {
        CompoundTag compound = (CompoundTag)prefix;
        CompoundTag result = compound.shallowCopy();
        for (Map.Entry<String, Tag> entry : builder.entrySet())
          result.put(entry.getKey(), entry.getValue()); 
        return DataResult.success(result);
      } 
      return DataResult.error(() -> "mergeToMap called with not a map: " + String.valueOf(prefix), prefix);
    }
  }
  
  private static interface ListCollector {
    ListCollector accept(Tag param1Tag);
    
    default ListCollector acceptAll(Iterable<Tag> tags) {
      ListCollector collector = this;
      for (Tag tag : tags)
        collector = collector.accept(tag); 
      return collector;
    }
    
    Tag result();
  }
  
  private static Optional<ListCollector> createCollector(Tag tag) {
    assert false : "Decompilation failed at line #424 -> offsets [0]";
    assert false : "Decompilation failed at line #425 -> offsets [7]";
    assert false : "Decompilation failed at line #427 -> offsets [18]";
    assert false : "Decompilation failed at line #428 -> offsets [30]";
    assert false : "Decompilation failed at line #429 -> offsets [39]";
    assert false : "Decompilation failed at line #431 -> offsets [50, 196]";
    assert false : "Decompilation failed at line #432 -> offsets [106]";
    assert false : "Decompilation failed at line #436 -> offsets [127]";
    assert false : "Decompilation failed at line #437 -> offsets [151]";
    assert false : "Decompilation failed at line #438 -> offsets [175]";
    assert false : "Decompilation failed at line #441 -> offsets [197]";
  }
  
  private static class GenericListCollector implements ListCollector {
    private final ListTag result = new ListTag();
    
    private GenericListCollector(ListTag initial) {
      this.result.addAll(initial);
    }
    
    public GenericListCollector(IntArrayList initials) {
      initials.forEach(v -> this.result.add(IntTag.valueOf(v)));
    }
    
    public GenericListCollector(ByteArrayList initials) {
      initials.forEach(v -> this.result.add(ByteTag.valueOf(v)));
    }
    
    public GenericListCollector(LongArrayList initials) {
      initials.forEach(v -> this.result.add(LongTag.valueOf(v)));
    }
    
    public NbtOps.ListCollector accept(Tag tag) {
      this.result.add(tag);
      return this;
    }
    
    public Tag result() {
      return this.result;
    }
    
    private GenericListCollector() {}
  }
  
  private static class IntListCollector implements ListCollector {
    private final IntArrayList values = new IntArrayList();
    
    public IntListCollector(int[] initialValues) {
      this.values.addElements(0, initialValues);
    }
    
    public NbtOps.ListCollector accept(Tag tag) {
      if (tag instanceof IntTag) {
        IntTag intTag = (IntTag)tag;
        this.values.add(intTag.intValue());
        return this;
      } 
      return new NbtOps.GenericListCollector(this.values).accept(tag);
    }
    
    public Tag result() {
      return new IntArrayTag(this.values.toIntArray());
    }
  }
  
  private static class ByteListCollector implements ListCollector {
    private final ByteArrayList values = new ByteArrayList();
    
    public ByteListCollector(byte[] initialValues) {
      this.values.addElements(0, initialValues);
    }
    
    public NbtOps.ListCollector accept(Tag tag) {
      if (tag instanceof ByteTag) {
        ByteTag byteTag = (ByteTag)tag;
        this.values.add(byteTag.byteValue());
        return this;
      } 
      return new NbtOps.GenericListCollector(this.values).accept(tag);
    }
    
    public Tag result() {
      return new ByteArrayTag(this.values.toByteArray());
    }
  }
  
  private static class LongListCollector implements ListCollector {
    private final LongArrayList values = new LongArrayList();
    
    public LongListCollector(long[] initialValues) {
      this.values.addElements(0, initialValues);
    }
    
    public NbtOps.ListCollector accept(Tag tag) {
      if (tag instanceof LongTag) {
        LongTag longTag = (LongTag)tag;
        this.values.add(longTag.longValue());
        return this;
      } 
      return new NbtOps.GenericListCollector(this.values).accept(tag);
    }
    
    public Tag result() {
      return new LongArrayTag(this.values.toLongArray());
    }
  }
}
