package net.minecraft.nbt;

import java.io.DataInput;
import java.io.DataOutput;
import java.io.IOException;

public final class EndTag implements Tag {
  private static final int SELF_SIZE_IN_BYTES = 8;
  
  public static final TagType<EndTag> TYPE = new TagType<>() {
      public EndTag load(DataInput input, NbtAccounter accounter) {
        accounter.accountBytes(8L);
        return EndTag.INSTANCE;
      }
      
      public StreamTagVisitor.ValueResult parse(DataInput input, StreamTagVisitor output, NbtAccounter accounter) {
        accounter.accountBytes(8L);
        return output.visitEnd();
      }
      
      public void skip(DataInput input, int count, NbtAccounter accounter) {}
      
      public void skip(DataInput input, NbtAccounter accounter) {}
      
      public String getName() {
        return "END";
      }
      
      public String getPrettyName() {
        return "TAG_End";
      }
    };
  
  public static final EndTag INSTANCE = new EndTag();
  
  public void write(DataOutput output) throws IOException {}
  
  public int sizeInBytes() {
    return 8;
  }
  
  public byte getId() {
    return 0;
  }
  
  public TagType<EndTag> getType() {
    return TYPE;
  }
  
  public String toString() {
    StringTagVisitor visitor = new StringTagVisitor();
    visitor.visitEnd(this);
    return visitor.build();
  }
  
  public EndTag copy() {
    return this;
  }
  
  public void accept(TagVisitor visitor) {
    visitor.visitEnd(this);
  }
  
  public StreamTagVisitor.ValueResult accept(StreamTagVisitor visitor) {
    return visitor.visitEnd();
  }
}
