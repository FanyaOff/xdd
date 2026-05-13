package net.minecraft.nbt;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

public class StringTagVisitor implements TagVisitor {
  private static final Pattern UNQUOTED_KEY_MATCH = Pattern.compile("[A-Za-z._]+[A-Za-z0-9._+-]*");
  
  private final StringBuilder builder = new StringBuilder();
  
  public String build() {
    return this.builder.toString();
  }
  
  public void visitString(StringTag tag) {
    this.builder.append(StringTag.quoteAndEscape(tag.value()));
  }
  
  public void visitByte(ByteTag tag) {
    this.builder.append(tag.value()).append('b');
  }
  
  public void visitShort(ShortTag tag) {
    this.builder.append(tag.value()).append('s');
  }
  
  public void visitInt(IntTag tag) {
    this.builder.append(tag.value());
  }
  
  public void visitLong(LongTag tag) {
    this.builder.append(tag.value()).append('L');
  }
  
  public void visitFloat(FloatTag tag) {
    this.builder.append(tag.value()).append('f');
  }
  
  public void visitDouble(DoubleTag tag) {
    this.builder.append(tag.value()).append('d');
  }
  
  public void visitByteArray(ByteArrayTag tag) {
    this.builder.append("[B;");
    byte[] data = tag.getAsByteArray();
    for (int i = 0; i < data.length; i++) {
      if (i != 0)
        this.builder.append(','); 
      this.builder.append(data[i]).append('B');
    } 
    this.builder.append(']');
  }
  
  public void visitIntArray(IntArrayTag tag) {
    this.builder.append("[I;");
    int[] data = tag.getAsIntArray();
    for (int i = 0; i < data.length; i++) {
      if (i != 0)
        this.builder.append(','); 
      this.builder.append(data[i]);
    } 
    this.builder.append(']');
  }
  
  public void visitLongArray(LongArrayTag tag) {
    this.builder.append("[L;");
    long[] data = tag.getAsLongArray();
    for (int i = 0; i < data.length; i++) {
      if (i != 0)
        this.builder.append(','); 
      this.builder.append(data[i]).append('L');
    } 
    this.builder.append(']');
  }
  
  public void visitList(ListTag tag) {
    this.builder.append('[');
    for (int i = 0; i < tag.size(); i++) {
      if (i != 0)
        this.builder.append(','); 
      tag.get(i).accept(this);
    } 
    this.builder.append(']');
  }
  
  public void visitCompound(CompoundTag tag) {
    this.builder.append('{');
    List<Map.Entry<String, Tag>> entries = new ArrayList<>(tag.entrySet());
    entries.sort(Map.Entry.comparingByKey());
    for (int i = 0; i < entries.size(); i++) {
      Map.Entry<String, Tag> entry = entries.get(i);
      if (i != 0)
        this.builder.append(','); 
      handleKeyEscape(entry.getKey());
      this.builder.append(':');
      entry.getValue().accept(this);
    } 
    this.builder.append('}');
  }
  
  private void handleKeyEscape(String input) {
    if (!input.equalsIgnoreCase("true") && !input.equalsIgnoreCase("false") && UNQUOTED_KEY_MATCH.matcher(input).matches()) {
      this.builder.append(input);
    } else {
      StringTag.quoteAndEscape(input, this.builder);
    } 
  }
  
  public void visitEnd(EndTag tag) {
    this.builder.append("END");
  }
}
