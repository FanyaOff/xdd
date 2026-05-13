package net.minecraft.util;

import java.io.Serializable;
import java.util.Deque;
import java.util.List;
import java.util.RandomAccess;
import java.util.SequencedCollection;

public interface ListAndDeque<T> extends List<T>, RandomAccess, Cloneable, Serializable, Deque<T> {
  default boolean offer(T value) {
    return offerLast(value);
  }
  
  default T remove() {
    return removeFirst();
  }
  
  default T poll() {
    return pollFirst();
  }
  
  default T element() {
    return getFirst();
  }
  
  default T peek() {
    return peekFirst();
  }
  
  default void push(T value) {
    addFirst(value);
  }
  
  default T pop() {
    return removeFirst();
  }
  
  ListAndDeque<T> reversed();
  
  T getFirst();
  
  T getLast();
  
  void addFirst(T paramT);
  
  void addLast(T paramT);
  
  T removeFirst();
  
  T removeLast();
}
