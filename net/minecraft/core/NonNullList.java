package net.minecraft.core;

import com.google.common.collect.Lists;
import java.util.AbstractList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

public class NonNullList<E> extends AbstractList<E> {
  private final List<E> list;
  
  private final E defaultValue;
  
  public static <E> NonNullList<E> create() {
    return new NonNullList<>(Lists.newArrayList(), null);
  }
  
  public static <E> NonNullList<E> createWithCapacity(int capacity) {
    return new NonNullList<>(Lists.newArrayListWithCapacity(capacity), null);
  }
  
  public static <E> NonNullList<E> withSize(int size, E defaultValue) {
    Objects.requireNonNull(defaultValue);
    Object[] objects = new Object[size];
    Arrays.fill(objects, defaultValue);
    return new NonNullList<>(Arrays.asList((E[])objects), defaultValue);
  }
  
  @SafeVarargs
  public static <E> NonNullList<E> of(E defaultValue, E... values) {
    return new NonNullList<>(Arrays.asList(values), defaultValue);
  }
  
  protected NonNullList(List<E> list, E defaultValue) {
    this.list = list;
    this.defaultValue = defaultValue;
  }
  
  public E get(int index) {
    return this.list.get(index);
  }
  
  public E set(int index, E element) {
    Objects.requireNonNull(element);
    return this.list.set(index, element);
  }
  
  public void add(int index, E element) {
    Objects.requireNonNull(element);
    this.list.add(index, element);
  }
  
  public E remove(int index) {
    return this.list.remove(index);
  }
  
  public int size() {
    return this.list.size();
  }
  
  public void clear() {
    if (this.defaultValue == null) {
      super.clear();
    } else {
      for (int i = 0; i < size(); i++)
        set(i, this.defaultValue); 
    } 
  }
}
