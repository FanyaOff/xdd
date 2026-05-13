package net.minecraft.util;

import com.google.common.annotations.VisibleForTesting;
import java.util.AbstractList;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.SequencedCollection;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;

public class ArrayListDeque<T> extends AbstractList<T> implements ListAndDeque<T> {
  private static final int MIN_GROWTH = 1;
  
  private Object[] contents;
  
  private int head;
  
  private int size;
  
  public ArrayListDeque() {
    this(1);
  }
  
  public ArrayListDeque(int capacity) {
    this.contents = new Object[capacity];
    this.head = 0;
    this.size = 0;
  }
  
  public int size() {
    return this.size;
  }
  
  @VisibleForTesting
  public int capacity() {
    return this.contents.length;
  }
  
  private int getIndex(int index) {
    return (index + this.head) % this.contents.length;
  }
  
  public T get(int index) {
    verifyIndexInRange(index);
    return getInner(getIndex(index));
  }
  
  private static void verifyIndexInRange(int index, int size) {
    if (index < 0 || index >= size)
      throw new IndexOutOfBoundsException(index); 
  }
  
  private void verifyIndexInRange(int index) {
    verifyIndexInRange(index, this.size);
  }
  
  private T getInner(int innerIndex) {
    return (T)this.contents[innerIndex];
  }
  
  public T set(int index, T element) {
    verifyIndexInRange(index);
    Objects.requireNonNull(element);
    int innerIndex = getIndex(index);
    T current = getInner(innerIndex);
    this.contents[innerIndex] = element;
    return current;
  }
  
  public void add(int index, T element) {
    verifyIndexInRange(index, this.size + 1);
    Objects.requireNonNull(element);
    if (this.size == this.contents.length)
      grow(); 
    int internalIndex = getIndex(index);
    if (index == this.size) {
      this.contents[internalIndex] = element;
    } else if (index == 0) {
      this.head--;
      if (this.head < 0)
        this.head += this.contents.length; 
      this.contents[getIndex(0)] = element;
    } else {
      for (int i = this.size - 1; i >= index; i--)
        this.contents[getIndex(i + 1)] = this.contents[getIndex(i)]; 
      this.contents[internalIndex] = element;
    } 
    this.modCount++;
    this.size++;
  }
  
  private void grow() {
    int newLength = this.contents.length + Math.max(this.contents.length >> 1, 1);
    Object[] newContents = new Object[newLength];
    copyCount(newContents, this.size);
    this.head = 0;
    this.contents = newContents;
  }
  
  public T remove(int index) {
    verifyIndexInRange(index);
    int innerIndex = getIndex(index);
    T value = getInner(innerIndex);
    if (index == 0) {
      this.contents[innerIndex] = null;
      this.head++;
    } else if (index == this.size - 1) {
      this.contents[innerIndex] = null;
    } else {
      for (int i = index + 1; i < this.size; i++)
        this.contents[getIndex(i - 1)] = get(i); 
      this.contents[getIndex(this.size - 1)] = null;
    } 
    this.modCount++;
    this.size--;
    return value;
  }
  
  public boolean removeIf(Predicate<? super T> filter) {
    int removed = 0;
    for (int i = 0; i < this.size; i++) {
      T value = get(i);
      if (filter.test(value)) {
        removed++;
      } else if (removed != 0) {
        this.contents[getIndex(i - removed)] = value;
        this.contents[getIndex(i)] = null;
      } 
    } 
    this.modCount += removed;
    this.size -= removed;
    return (removed != 0);
  }
  
  private void copyCount(Object[] newContents, int count) {
    for (int i = 0; i < count; i++)
      newContents[i] = get(i); 
  }
  
  public void replaceAll(UnaryOperator<T> operator) {
    for (int i = 0; i < this.size; i++) {
      int index = getIndex(i);
      this.contents[index] = Objects.requireNonNull(operator.apply(getInner(i)));
    } 
  }
  
  public void forEach(Consumer<? super T> action) {
    for (int i = 0; i < this.size; i++)
      action.accept(get(i)); 
  }
  
  public void addFirst(T value) {
    add(0, value);
  }
  
  public void addLast(T value) {
    add(this.size, value);
  }
  
  public boolean offerFirst(T value) {
    addFirst(value);
    return true;
  }
  
  public boolean offerLast(T value) {
    addLast(value);
    return true;
  }
  
  public T removeFirst() {
    if (this.size == 0)
      throw new NoSuchElementException(); 
    return remove(0);
  }
  
  public T removeLast() {
    if (this.size == 0)
      throw new NoSuchElementException(); 
    return remove(this.size - 1);
  }
  
  public ListAndDeque<T> reversed() {
    return new ReversedView(this);
  }
  
  public T pollFirst() {
    if (this.size == 0)
      return null; 
    return removeFirst();
  }
  
  public T pollLast() {
    if (this.size == 0)
      return null; 
    return removeLast();
  }
  
  public T getFirst() {
    if (this.size == 0)
      throw new NoSuchElementException(); 
    return get(0);
  }
  
  public T getLast() {
    if (this.size == 0)
      throw new NoSuchElementException(); 
    return get(this.size - 1);
  }
  
  public T peekFirst() {
    if (this.size == 0)
      return null; 
    return getFirst();
  }
  
  public T peekLast() {
    if (this.size == 0)
      return null; 
    return getLast();
  }
  
  public boolean removeFirstOccurrence(Object o) {
    for (int i = 0; i < this.size; i++) {
      T value = get(i);
      if (Objects.equals(o, value)) {
        remove(i);
        return true;
      } 
    } 
    return false;
  }
  
  public boolean removeLastOccurrence(Object o) {
    for (int i = this.size - 1; i >= 0; i--) {
      T value = get(i);
      if (Objects.equals(o, value)) {
        remove(i);
        return true;
      } 
    } 
    return false;
  }
  
  public Iterator<T> descendingIterator() {
    return new DescendingIterator();
  }
  
  private class DescendingIterator implements Iterator<T> {
    private int index = ArrayListDeque.this.size() - 1;
    
    public boolean hasNext() {
      return (this.index >= 0);
    }
    
    public T next() {
      return ArrayListDeque.this.get(this.index--);
    }
    
    public void remove() {
      ArrayListDeque.this.remove(this.index + 1);
    }
  }
  
  private class ReversedView extends AbstractList<T> implements ListAndDeque<T> {
    private final ArrayListDeque<T> source;
    
    public ReversedView(ArrayListDeque<T> source) {
      this.source = source;
    }
    
    public ListAndDeque<T> reversed() {
      return this.source;
    }
    
    public T getFirst() {
      return this.source.getLast();
    }
    
    public T getLast() {
      return this.source.getFirst();
    }
    
    public void addFirst(T t) {
      this.source.addLast(t);
    }
    
    public void addLast(T t) {
      this.source.addFirst(t);
    }
    
    public boolean offerFirst(T t) {
      return this.source.offerLast(t);
    }
    
    public boolean offerLast(T t) {
      return this.source.offerFirst(t);
    }
    
    public T pollFirst() {
      return this.source.pollLast();
    }
    
    public T pollLast() {
      return this.source.pollFirst();
    }
    
    public T peekFirst() {
      return this.source.peekLast();
    }
    
    public T peekLast() {
      return this.source.peekFirst();
    }
    
    public T removeFirst() {
      return this.source.removeLast();
    }
    
    public T removeLast() {
      return this.source.removeFirst();
    }
    
    public boolean removeFirstOccurrence(Object o) {
      return this.source.removeLastOccurrence(o);
    }
    
    public boolean removeLastOccurrence(Object o) {
      return this.source.removeFirstOccurrence(o);
    }
    
    public Iterator<T> descendingIterator() {
      return this.source.iterator();
    }
    
    public int size() {
      return this.source.size();
    }
    
    public boolean isEmpty() {
      return this.source.isEmpty();
    }
    
    public boolean contains(Object o) {
      return this.source.contains(o);
    }
    
    public T get(int index) {
      return this.source.get(reverseIndex(index));
    }
    
    public T set(int index, T element) {
      return this.source.set(reverseIndex(index), element);
    }
    
    public void add(int index, T element) {
      this.source.add(reverseIndex(index) + 1, element);
    }
    
    public T remove(int index) {
      return this.source.remove(reverseIndex(index));
    }
    
    public int indexOf(Object o) {
      return reverseIndex(this.source.lastIndexOf(o));
    }
    
    public int lastIndexOf(Object o) {
      return reverseIndex(this.source.indexOf(o));
    }
    
    public List<T> subList(int fromIndex, int toIndex) {
      return this.source.subList(reverseIndex(toIndex) + 1, reverseIndex(fromIndex) + 1).reversed();
    }
    
    public Iterator<T> iterator() {
      return this.source.descendingIterator();
    }
    
    public void clear() {
      this.source.clear();
    }
    
    private int reverseIndex(int index) {
      return (index == -1) ? -1 : (this.source.size() - 1 - index);
    }
  }
}
