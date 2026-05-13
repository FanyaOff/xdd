package net.minecraft.nbt;

import com.google.common.annotations.VisibleForTesting;
import java.io.DataInput;
import java.io.DataOutput;
import java.io.IOException;
import java.util.AbstractList;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Stream;

public final class ListTag extends AbstractList<Tag> implements CollectionTag {
  private static final String WRAPPER_MARKER = "";
  
  private static final int SELF_SIZE_IN_BYTES = 36;
  
  public static final TagType<ListTag> TYPE = new TagType.VariableSize<>() {
      public ListTag load(DataInput input, NbtAccounter accounter) throws IOException {
        accounter.pushDepth();
        try {
          return loadList(input, accounter);
        } finally {
          accounter.popDepth();
        } 
      }
      
      private static ListTag loadList(DataInput input, NbtAccounter accounter) throws IOException {
        accounter.accountBytes(36L);
        byte typeId = input.readByte();
        int count = readListCount(input);
        if (typeId == 0 && count > 0)
          throw new NbtFormatException("Missing type on ListTag"); 
        accounter.accountBytes(4L, (long)count);
        TagType<?> type = TagTypes.getType(typeId);
        ListTag list = new ListTag(new ArrayList<>(count));
        for (int i = 0; i < count; i++)
          list.addAndUnwrap((Tag)type.load(input, accounter)); 
        return list;
      }
      
      public StreamTagVisitor.ValueResult parse(DataInput input, StreamTagVisitor output, NbtAccounter accounter) throws IOException {
        accounter.pushDepth();
        try {
          return parseList(input, output, accounter);
        } finally {
          accounter.popDepth();
        } 
      }
      
      private static StreamTagVisitor.ValueResult parseList(DataInput input, StreamTagVisitor output, NbtAccounter accounter) throws IOException {
        accounter.accountBytes(36L);
        TagType<?> elementType = TagTypes.getType(input.readByte());
        int count = readListCount(input);
        switch (output.visitList(elementType, count)) {
          case HALT:
            return StreamTagVisitor.ValueResult.HALT;
          case BREAK:
            elementType.skip(input, count, accounter);
            return output.visitContainerEnd();
        } 
        accounter.accountBytes(4L, (long)count);
        int i;
        for (i = 0; i < count; i++) {
          switch (output.visitElement(elementType, i)) {
            case HALT:
              return StreamTagVisitor.ValueResult.HALT;
            case BREAK:
              elementType.skip(input, accounter);
              break;
            case SKIP:
              elementType.skip(input, accounter);
              break;
            default:
              switch (elementType.parse(input, output, accounter)) {
                case HALT:
                  return StreamTagVisitor.ValueResult.HALT;
                case BREAK:
                  break;
              } 
              break;
          } 
        } 
        int amountToSkip = count - 1 - i;
        if (amountToSkip > 0)
          elementType.skip(input, amountToSkip, accounter); 
        return output.visitContainerEnd();
      }
      
      private static int readListCount(DataInput input) throws IOException {
        int count = input.readInt();
        if (count < 0)
          throw new NbtFormatException("ListTag length cannot be negative: " + count); 
        return count;
      }
      
      public void skip(DataInput input, NbtAccounter accounter) throws IOException {
        accounter.pushDepth();
        try {
          TagType<?> type = TagTypes.getType(input.readByte());
          int count = input.readInt();
          type.skip(input, count, accounter);
        } finally {
          accounter.popDepth();
        } 
      }
      
      public String getName() {
        return "LIST";
      }
      
      public String getPrettyName() {
        return "TAG_List";
      }
    };
  
  private final List<Tag> list;
  
  public ListTag() {
    this(new ArrayList<>());
  }
  
  ListTag(List<Tag> list) {
    this.list = list;
  }
  
  private static Tag tryUnwrap(CompoundTag tag) {
    if (tag.size() == 1) {
      Tag value = tag.get("");
      if (value != null)
        return value; 
    } 
    return tag;
  }
  
  private static boolean isWrapper(CompoundTag tag) {
    return (tag.size() == 1 && tag.contains(""));
  }
  
  private static Tag wrapIfNeeded(byte elementType, Tag tag) {
    if (elementType != 10)
      return tag; 
    if (tag instanceof CompoundTag) {
      CompoundTag compoundTag = (CompoundTag)tag;
      if (!isWrapper(compoundTag))
        return compoundTag; 
    } 
    return wrapElement(tag);
  }
  
  private static CompoundTag wrapElement(Tag tag) {
    return new CompoundTag(Map.of("", tag));
  }
  
  public void write(DataOutput output) throws IOException {
    byte elementType = identifyRawElementType();
    output.writeByte(elementType);
    output.writeInt(this.list.size());
    for (Tag element : this.list)
      wrapIfNeeded(elementType, element).write(output); 
  }
  
  @VisibleForTesting
  byte identifyRawElementType() {
    byte homogenousType = 0;
    for (Tag element : this.list) {
      byte elementType = element.getId();
      if (homogenousType == 0) {
        homogenousType = elementType;
        continue;
      } 
      if (homogenousType != elementType)
        return 10; 
    } 
    return homogenousType;
  }
  
  public void addAndUnwrap(Tag tag) {
    if (tag instanceof CompoundTag) {
      CompoundTag compound = (CompoundTag)tag;
      add(tryUnwrap(compound));
    } else {
      add(tag);
    } 
  }
  
  public int sizeInBytes() {
    int size = 36;
    size += 4 * this.list.size();
    for (Tag child : this.list)
      size += child.sizeInBytes(); 
    return size;
  }
  
  public byte getId() {
    return 9;
  }
  
  public TagType<ListTag> getType() {
    return TYPE;
  }
  
  public String toString() {
    StringTagVisitor visitor = new StringTagVisitor();
    visitor.visitList(this);
    return visitor.build();
  }
  
  public Tag remove(int index) {
    return (Tag)this.list.remove(index);
  }
  
  public boolean isEmpty() {
    return this.list.isEmpty();
  }
  
  public Optional<CompoundTag> getCompound(int index) {
    Tag tag = getNullable(index);
    if (tag instanceof CompoundTag) {
      CompoundTag compoundTag = (CompoundTag)tag;
      return Optional.of(compoundTag);
    } 
    return Optional.empty();
  }
  
  public CompoundTag getCompoundOrEmpty(int index) {
    return getCompound(index).orElseGet(CompoundTag::new);
  }
  
  public Optional<ListTag> getList(int index) {
    Tag tag = getNullable(index);
    if (tag instanceof ListTag) {
      ListTag listTag = (ListTag)tag;
      return Optional.of(listTag);
    } 
    return Optional.empty();
  }
  
  public ListTag getListOrEmpty(int index) {
    return getList(index).orElseGet(ListTag::new);
  }
  
  public Optional<Short> getShort(int index) {
    return getOptional(index).flatMap(Tag::asShort);
  }
  
  public short getShortOr(int index, short defaultValue) {
    Tag tag = getNullable(index);
    if (tag instanceof NumericTag) {
      NumericTag numericTag = (NumericTag)tag;
      return numericTag.shortValue();
    } 
    return defaultValue;
  }
  
  public Optional<Integer> getInt(int index) {
    return getOptional(index).flatMap(Tag::asInt);
  }
  
  public int getIntOr(int index, int defaultValue) {
    Tag tag = getNullable(index);
    if (tag instanceof NumericTag) {
      NumericTag numericTag = (NumericTag)tag;
      return numericTag.intValue();
    } 
    return defaultValue;
  }
  
  public Optional<int[]> getIntArray(int index) {
    Tag tag = getNullable(index);
    if (tag instanceof IntArrayTag) {
      IntArrayTag intArrayTag = (IntArrayTag)tag;
      return Optional.of(intArrayTag.getAsIntArray());
    } 
    return Optional.empty();
  }
  
  public Optional<long[]> getLongArray(int index) {
    Tag tag = getNullable(index);
    if (tag instanceof LongArrayTag) {
      LongArrayTag longArrayTag = (LongArrayTag)tag;
      return Optional.of(longArrayTag.getAsLongArray());
    } 
    return Optional.empty();
  }
  
  public Optional<Double> getDouble(int index) {
    return getOptional(index).flatMap(Tag::asDouble);
  }
  
  public double getDoubleOr(int index, double defaultValue) {
    Tag tag = getNullable(index);
    if (tag instanceof NumericTag) {
      NumericTag numericTag = (NumericTag)tag;
      return numericTag.doubleValue();
    } 
    return defaultValue;
  }
  
  public Optional<Float> getFloat(int index) {
    return getOptional(index).flatMap(Tag::asFloat);
  }
  
  public float getFloatOr(int index, float defaultValue) {
    Tag tag = getNullable(index);
    if (tag instanceof NumericTag) {
      NumericTag numericTag = (NumericTag)tag;
      return numericTag.floatValue();
    } 
    return defaultValue;
  }
  
  public Optional<String> getString(int index) {
    return getOptional(index).flatMap(Tag::asString);
  }
  
  public String getStringOr(int index, String defaultValue) {
    Tag tag = getNullable(index);
    if (tag instanceof StringTag) {
      StringTag stringTag = (StringTag)tag;
      try {
        String str1 = stringTag.value(), value = str1;
        return value;
      } catch (Throwable e) {
        throw new MatchException(e.toString(), e);
      } 
    } 
    return defaultValue;
  }
  
  private Tag getNullable(int index) {
    return (index >= 0 && index < this.list.size()) ? this.list.get(index) : null;
  }
  
  private Optional<Tag> getOptional(int index) {
    return Optional.ofNullable(getNullable(index));
  }
  
  public int size() {
    return this.list.size();
  }
  
  public Tag get(int index) {
    return this.list.get(index);
  }
  
  public Tag set(int index, Tag tag) {
    return this.list.set(index, tag);
  }
  
  public void add(int index, Tag tag) {
    this.list.add(index, tag);
  }
  
  public boolean setTag(int index, Tag tag) {
    this.list.set(index, tag);
    return true;
  }
  
  public boolean addTag(int index, Tag tag) {
    this.list.add(index, tag);
    return true;
  }
  
  public ListTag copy() {
    List<Tag> copy = new ArrayList<>(this.list.size());
    for (Tag tag : this.list)
      copy.add(tag.copy()); 
    return new ListTag(copy);
  }
  
  public Optional<ListTag> asList() {
    return Optional.of(this);
  }
  
  public boolean equals(Object obj) {
    if (this == obj)
      return true; 
    if (obj instanceof ListTag) {
      ListTag listTag = (ListTag)obj;
      if (Objects.equals(this.list, listTag.list))
        return true; 
    } 
    return false;
  }
  
  public int hashCode() {
    return this.list.hashCode();
  }
  
  public Stream<Tag> stream() {
    return super.stream();
  }
  
  public Stream<CompoundTag> compoundStream() {
    return stream().mapMulti((tag, output) -> {
          if (tag instanceof CompoundTag) {
            CompoundTag compound = (CompoundTag)tag;
            output.accept(compound);
          } 
        });
  }
  
  public void accept(TagVisitor visitor) {
    visitor.visitList(this);
  }
  
  public void clear() {
    this.list.clear();
  }
  
  public StreamTagVisitor.ValueResult accept(StreamTagVisitor visitor) {
    byte elementType = identifyRawElementType();
    switch (visitor.visitList(TagTypes.getType(elementType), this.list.size())) {
      case HALT:
        return StreamTagVisitor.ValueResult.HALT;
      case BREAK:
        return visitor.visitContainerEnd();
    } 
    for (int i = 0; i < this.list.size(); i++) {
      Tag tag = wrapIfNeeded(elementType, this.list.get(i));
      switch (visitor.visitElement(tag.getType(), i)) {
        case HALT:
          return StreamTagVisitor.ValueResult.HALT;
        case SKIP:
          break;
        case BREAK:
          return visitor.visitContainerEnd();
        default:
          switch (tag.accept(visitor)) {
            case HALT:
              return StreamTagVisitor.ValueResult.HALT;
            case BREAK:
              return visitor.visitContainerEnd();
          } 
          break;
      } 
    } 
    return visitor.visitContainerEnd();
  }
}
