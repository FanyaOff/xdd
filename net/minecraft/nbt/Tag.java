package net.minecraft.nbt;

import java.io.DataOutput;
import java.io.IOException;
import java.util.Optional;

public interface Tag {
  public static final int OBJECT_HEADER = 8;
  
  public static final int ARRAY_HEADER = 12;
  
  public static final int OBJECT_REFERENCE = 4;
  
  public static final int STRING_SIZE = 28;
  
  public static final byte TAG_END = 0;
  
  public static final byte TAG_BYTE = 1;
  
  public static final byte TAG_SHORT = 2;
  
  public static final byte TAG_INT = 3;
  
  public static final byte TAG_LONG = 4;
  
  public static final byte TAG_FLOAT = 5;
  
  public static final byte TAG_DOUBLE = 6;
  
  public static final byte TAG_BYTE_ARRAY = 7;
  
  public static final byte TAG_STRING = 8;
  
  public static final byte TAG_LIST = 9;
  
  public static final byte TAG_COMPOUND = 10;
  
  public static final byte TAG_INT_ARRAY = 11;
  
  public static final byte TAG_LONG_ARRAY = 12;
  
  public static final int MAX_DEPTH = 512;
  
  default void acceptAsRoot(StreamTagVisitor output) {
    StreamTagVisitor.ValueResult entryResult = output.visitRootEntry(getType());
    if (entryResult == StreamTagVisitor.ValueResult.CONTINUE)
      accept(output); 
  }
  
  default Optional<String> asString() {
    return Optional.empty();
  }
  
  default Optional<Number> asNumber() {
    return Optional.empty();
  }
  
  default Optional<Byte> asByte() {
    return asNumber().map(Number::byteValue);
  }
  
  default Optional<Short> asShort() {
    return asNumber().map(Number::shortValue);
  }
  
  default Optional<Integer> asInt() {
    return asNumber().map(Number::intValue);
  }
  
  default Optional<Long> asLong() {
    return asNumber().map(Number::longValue);
  }
  
  default Optional<Float> asFloat() {
    return asNumber().map(Number::floatValue);
  }
  
  default Optional<Double> asDouble() {
    return asNumber().map(Number::doubleValue);
  }
  
  default Optional<Boolean> asBoolean() {
    return asByte().map(b -> (b != 0));
  }
  
  default Optional<byte[]> asByteArray() {
    return Optional.empty();
  }
  
  default Optional<int[]> asIntArray() {
    return Optional.empty();
  }
  
  default Optional<long[]> asLongArray() {
    return Optional.empty();
  }
  
  default Optional<CompoundTag> asCompound() {
    return Optional.empty();
  }
  
  default Optional<ListTag> asList() {
    return Optional.empty();
  }
  
  void write(DataOutput paramDataOutput) throws IOException;
  
  String toString();
  
  byte getId();
  
  TagType<?> getType();
  
  Tag copy();
  
  int sizeInBytes();
  
  void accept(TagVisitor paramTagVisitor);
  
  StreamTagVisitor.ValueResult accept(StreamTagVisitor paramStreamTagVisitor);
}
