package net.minecraft.nbt;

import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

public interface CollectionTag extends Tag, Iterable<Tag> {
  void clear();
  
  boolean setTag(int paramInt, Tag paramTag);
  
  boolean addTag(int paramInt, Tag paramTag);
  
  Tag remove(int paramInt);
  
  Tag get(int paramInt);
  
  int size();
  
  default boolean isEmpty() {
    return (size() == 0);
  }
  
  default Iterator<Tag> iterator() {
    return new Iterator<>() {
        private int index;
        
        public boolean hasNext() {
          return (this.index < CollectionTag.this.size());
        }
        
        public Tag next() {
          if (!hasNext())
            throw new NoSuchElementException(); 
          return CollectionTag.this.get(this.index++);
        }
      };
  }
  
  default Stream<Tag> stream() {
    return StreamSupport.stream(spliterator(), false);
  }
}
