package net.minecraft.world.level.lighting;

import com.google.common.annotations.VisibleForTesting;
import it.unimi.dsi.fastutil.HashCommon;
import it.unimi.dsi.fastutil.longs.Long2LongLinkedOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
import java.util.NoSuchElementException;
import net.minecraft.util.Mth;

public class SpatialLongSet extends LongLinkedOpenHashSet {
  private final InternalMap map;
  
  public SpatialLongSet(int expected, float f) {
    super(expected, f);
    this.map = new InternalMap(expected / 64, f);
  }
  
  @VisibleForTesting
  static class InternalMap extends Long2LongLinkedOpenHashMap {
    private static final int X_BITS = Mth.log2(60000000);
    
    private static final int Z_BITS = Mth.log2(60000000);
    
    private static final int Y_BITS = 64 - X_BITS - Z_BITS;
    
    private static final int Y_OFFSET = 0;
    
    private static final int Z_OFFSET = Y_BITS;
    
    private static final int X_OFFSET = Y_BITS + Z_BITS;
    
    private static final long OUTER_MASK = 3L << X_OFFSET | 0x3L | 3L << Z_OFFSET;
    
    private int lastPos = -1;
    
    private long lastOuterKey;
    
    private final int minSize;
    
    public InternalMap(int expected, float f) {
      super(expected, f);
      this.minSize = expected;
    }
    
    @VisibleForTesting
    static long getOuterKey(long key) {
      return key & (OUTER_MASK ^ 0xFFFFFFFFFFFFFFFFL);
    }
    
    @VisibleForTesting
    static int getInnerKey(long key) {
      int innerX = (int)(key >>> X_OFFSET & 0x3L);
      int innerY = (int)(key >>> 0L & 0x3L);
      int innerZ = (int)(key >>> Z_OFFSET & 0x3L);
      return innerX << 4 | innerZ << 2 | innerY;
    }
    
    @VisibleForTesting
    static long getFullKey(long outerKey, int innerKey) {
      outerKey |= (long)(innerKey >>> 4 & 0x3) << X_OFFSET;
      outerKey |= (long)(innerKey >>> 2 & 0x3) << Z_OFFSET;
      outerKey |= (long)(innerKey >>> 0 & 0x3) << 0L;
      return outerKey;
    }
    
    public boolean addBit(long key) {
      int pos;
      long outerKey = getOuterKey(key);
      int innerKey = getInnerKey(key);
      long bitMask = 1L << innerKey;
      if (outerKey == 0L) {
        if (this.containsNullKey)
          return replaceBit(this.n, bitMask); 
        this.containsNullKey = true;
        pos = this.n;
      } else {
        if (this.lastPos != -1 && outerKey == this.lastOuterKey)
          return replaceBit(this.lastPos, bitMask); 
        long[] keys = this.key;
        pos = (int)HashCommon.mix(outerKey) & this.mask;
        long curr = keys[pos];
        while (curr != 0L) {
          if (curr == outerKey) {
            this.lastPos = pos;
            this.lastOuterKey = outerKey;
            return replaceBit(pos, bitMask);
          } 
          pos = pos + 1 & this.mask;
          curr = keys[pos];
        } 
      } 
      this.key[pos] = outerKey;
      this.value[pos] = bitMask;
      if (this.size == 0) {
        this.first = this.last = pos;
        this.link[pos] = -1L;
      } else {
        this.link[this.last] = this.link[this.last] ^ (this.link[this.last] ^ (long)pos & 0xFFFFFFFFL) & 0xFFFFFFFFL;
        this.link[pos] = ((long)this.last & 0xFFFFFFFFL) << 32L | 0xFFFFFFFFL;
        this.last = pos;
      } 
      if (this.size++ >= this.maxFill)
        rehash(HashCommon.arraySize(this.size + 1, this.f)); 
      return false;
    }
    
    private boolean replaceBit(int pos, long bitMask) {
      boolean oldValue = ((this.value[pos] & bitMask) != 0L);
      this.value[pos] = this.value[pos] | bitMask;
      return oldValue;
    }
    
    public boolean removeBit(long key) {
      long outerKey = getOuterKey(key);
      int innerKey = getInnerKey(key);
      long bitMask = 1L << innerKey;
      if (outerKey == 0L) {
        if (this.containsNullKey)
          return removeFromNullEntry(bitMask); 
        return false;
      } 
      if (this.lastPos != -1 && outerKey == this.lastOuterKey)
        return removeFromEntry(this.lastPos, bitMask); 
      long[] keys = this.key;
      int pos = (int)HashCommon.mix(outerKey) & this.mask;
      long curr = keys[pos];
      while (true) {
        if (curr == 0L)
          return false; 
        if (outerKey == curr) {
          this.lastPos = pos;
          this.lastOuterKey = outerKey;
          return removeFromEntry(pos, bitMask);
        } 
        pos = pos + 1 & this.mask;
        curr = keys[pos];
      } 
    }
    
    private boolean removeFromNullEntry(long bitMask) {
      if ((this.value[this.n] & bitMask) == 0L)
        return false; 
      this.value[this.n] = this.value[this.n] & (bitMask ^ 0xFFFFFFFFFFFFFFFFL);
      if (this.value[this.n] != 0L)
        return true; 
      this.containsNullKey = false;
      this.size--;
      fixPointers(this.n);
      if (this.size < this.maxFill / 4 && this.n > 16)
        rehash(this.n / 2); 
      return true;
    }
    
    private boolean removeFromEntry(int pos, long bitMask) {
      if ((this.value[pos] & bitMask) == 0L)
        return false; 
      this.value[pos] = this.value[pos] & (bitMask ^ 0xFFFFFFFFFFFFFFFFL);
      if (this.value[pos] != 0L)
        return true; 
      this.lastPos = -1;
      this.size--;
      fixPointers(pos);
      shiftKeys(pos);
      if (this.size < this.maxFill / 4 && this.n > 16)
        rehash(this.n / 2); 
      return true;
    }
    
    public long removeFirstBit() {
      if (this.size == 0)
        throw new NoSuchElementException(); 
      int pos = this.first;
      long outerKey = this.key[pos];
      int innerKey = Long.numberOfTrailingZeros(this.value[pos]);
      this.value[pos] = this.value[pos] & (1L << innerKey ^ 0xFFFFFFFFFFFFFFFFL);
      if (this.value[pos] == 0L) {
        removeFirstLong();
        this.lastPos = -1;
      } 
      return getFullKey(outerKey, innerKey);
    }
    
    protected void rehash(int newN) {
      if (newN > this.minSize)
        super.rehash(newN); 
    }
  }
  
  public boolean add(long k) {
    return this.map.addBit(k);
  }
  
  public boolean rem(long k) {
    return this.map.removeBit(k);
  }
  
  public long removeFirstLong() {
    return this.map.removeFirstBit();
  }
  
  public int size() {
    throw new UnsupportedOperationException();
  }
  
  public boolean isEmpty() {
    return this.map.isEmpty();
  }
}
