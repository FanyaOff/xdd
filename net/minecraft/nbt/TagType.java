package net.minecraft.nbt;

import java.io.DataInput;
import java.io.IOException;

public interface TagType<T extends Tag> {
  T load(DataInput paramDataInput, NbtAccounter paramNbtAccounter) throws IOException;
  
  StreamTagVisitor.ValueResult parse(DataInput paramDataInput, StreamTagVisitor paramStreamTagVisitor, NbtAccounter paramNbtAccounter) throws IOException;
  
  default void parseRoot(DataInput input, StreamTagVisitor output, NbtAccounter accounter) throws IOException {
    switch (output.visitRootEntry(this)) {
      case CONTINUE:
        parse(input, output, accounter);
        break;
      case BREAK:
        skip(input, accounter);
        break;
    } 
  }
  
  void skip(DataInput paramDataInput, int paramInt, NbtAccounter paramNbtAccounter) throws IOException;
  
  void skip(DataInput paramDataInput, NbtAccounter paramNbtAccounter) throws IOException;
  
  String getName();
  
  String getPrettyName();
  
  public static interface StaticSize<T extends Tag> extends TagType<T> {
    default void skip(DataInput input, NbtAccounter accounter) throws IOException {
      input.skipBytes(size());
    }
    
    default void skip(DataInput input, int count, NbtAccounter accounter) throws IOException {
      input.skipBytes(size() * count);
    }
    
    int size();
  }
  
  public static interface VariableSize<T extends Tag> extends TagType<T> {
    default void skip(DataInput input, int count, NbtAccounter accounter) throws IOException {
      for (int i = 0; i < count; i++)
        skip(input, accounter); 
    }
  }
  
  static TagType<EndTag> createInvalid(final int id) {
    return new TagType<>() {
        private IOException createException() {
          return new IOException("Invalid tag id: " + id);
        }
        
        public EndTag load(DataInput input, NbtAccounter accounter) throws IOException {
          throw createException();
        }
        
        public StreamTagVisitor.ValueResult parse(DataInput input, StreamTagVisitor output, NbtAccounter accounter) throws IOException {
          throw createException();
        }
        
        public void skip(DataInput input, int count, NbtAccounter accounter) throws IOException {
          throw createException();
        }
        
        public void skip(DataInput input, NbtAccounter accounter) throws IOException {
          throw createException();
        }
        
        public String getName() {
          return "INVALID[" + id + "]";
        }
        
        public String getPrettyName() {
          return "UNKNOWN_" + id;
        }
      };
  }
}
