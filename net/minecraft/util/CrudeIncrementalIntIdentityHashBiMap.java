package net.minecraft.util;

import com.google.common.base.Predicates;
import com.google.common.collect.Iterators;
import java.util.Arrays;
import java.util.Iterator;
import net.minecraft.core.IdMap;

public class CrudeIncrementalIntIdentityHashBiMap<K> implements IdMap<K> {
  private static final int NOT_FOUND = -1;
  
  private static final Object EMPTY_SLOT = null;
  
  private static final float LOADFACTOR = 0.8F;
  
  private K[] keys;
  
  private int[] values;
  
  private K[] byId;
  
  private int nextId;
  
  private int size;
  
  private CrudeIncrementalIntIdentityHashBiMap(int capacity) {
    this.keys = (K[])new Object[capacity];
    this.values = new int[capacity];
    this.byId = (K[])new Object[capacity];
  }
  
  private CrudeIncrementalIntIdentityHashBiMap(K[] keys, int[] values, K[] byId, int nextId, int size) {
    this.keys = keys;
    this.values = values;
    this.byId = byId;
    this.nextId = nextId;
    this.size = size;
  }
  
  public static <A> CrudeIncrementalIntIdentityHashBiMap<A> create(int initialCapacity) {
    return new CrudeIncrementalIntIdentityHashBiMap<>((int)((float)initialCapacity / 0.8F));
  }
  
  public int getId(K thing) {
    return getValue(indexOf(thing, hash(thing)));
  }
  
  public K byId(int id) {
    if (id < 0 || id >= this.byId.length)
      return null; 
    return this.byId[id];
  }
  
  private int getValue(int index) {
    if (index == -1)
      return -1; 
    return this.values[index];
  }
  
  public boolean contains(K key) {
    return (getId(key) != -1);
  }
  
  public boolean contains(int id) {
    return (byId(id) != null);
  }
  
  public int add(K key) {
    int value = nextId();
    addMapping(key, value);
    return value;
  }
  
  private int nextId() {
    while (this.nextId < this.byId.length && this.byId[this.nextId] != null)
      this.nextId++; 
    return this.nextId;
  }
  
  private void grow(int newSize) {
    K[] oldKeys = this.keys;
    int[] oldValues = this.values;
    CrudeIncrementalIntIdentityHashBiMap<K> resized = new CrudeIncrementalIntIdentityHashBiMap(newSize);
    for (int i = 0; i < oldKeys.length; i++) {
      if (oldKeys[i] != null)
        resized.addMapping(oldKeys[i], oldValues[i]); 
    } 
    this.keys = resized.keys;
    this.values = resized.values;
    this.byId = resized.byId;
    this.nextId = resized.nextId;
    this.size = resized.size;
  }
  
  public void addMapping(K key, int id) {
    int minSize = Math.max(id, this.size + 1);
    if ((float)minSize >= (float)this.keys.length * 0.8F) {
      int newSize = this.keys.length << 1;
      while (newSize < id)
        newSize <<= 1; 
      grow(newSize);
    } 
    int index = findEmpty(hash(key));
    this.keys[index] = key;
    this.values[index] = id;
    this.byId[id] = key;
    this.size++;
    if (id == this.nextId)
      this.nextId++; 
  }
  
  private int hash(K key) {
    return (Mth.murmurHash3Mixer(System.identityHashCode(key)) & Integer.MAX_VALUE) % this.keys.length;
  }
  
  private int indexOf(K key, int startFrom) {
    for (int j = startFrom; j < this.keys.length; j++) {
      if (this.keys[j] == key)
        return j; 
      if (this.keys[j] == EMPTY_SLOT)
        return -1; 
    } 
    for (int i = 0; i < startFrom; i++) {
      if (this.keys[i] == key)
        return i; 
      if (this.keys[i] == EMPTY_SLOT)
        return -1; 
    } 
    return -1;
  }
  
  private int findEmpty(int startFrom) {
    for (int j = startFrom; j < this.keys.length; j++) {
      if (this.keys[j] == EMPTY_SLOT)
        return j; 
    } 
    for (int i = 0; i < startFrom; i++) {
      if (this.keys[i] == EMPTY_SLOT)
        return i; 
    } 
    throw new RuntimeException("Overflowed :(");
  }
  
  public Iterator<K> iterator() {
    return (Iterator<K>)Iterators.filter((Iterator)Iterators.forArray(this.byId), Predicates.notNull());
  }
  
  public void clear() {
    Arrays.fill(this.keys, null);
    Arrays.fill(this.byId, null);
    this.nextId = 0;
    this.size = 0;
  }
  
  public int size() {
    return this.size;
  }
  
  public CrudeIncrementalIntIdentityHashBiMap<K> copy() {
    return new CrudeIncrementalIntIdentityHashBiMap((K[])
        this.keys.clone(), (int[])
        this.values.clone(), (K[])
        this.byId.clone(), this.nextId, this.size);
  }
}
