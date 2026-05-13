package net.minecraft.world.level.chunk;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;
import net.minecraft.core.IdMap;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.VarInt;
import net.minecraft.util.CrudeIncrementalIntIdentityHashBiMap;

public class HashMapPalette<T> implements Palette<T> {
  private final CrudeIncrementalIntIdentityHashBiMap<T> values;
  
  private final int bits;
  
  public HashMapPalette(int bits, List<T> values) {
    this(bits);
    Objects.requireNonNull(this.values);
    values.forEach(this.values::add);
  }
  
  public HashMapPalette(int bits) {
    this(bits, CrudeIncrementalIntIdentityHashBiMap.create(1 << bits));
  }
  
  private HashMapPalette(int bits, CrudeIncrementalIntIdentityHashBiMap<T> values) {
    this.bits = bits;
    this.values = values;
  }
  
  public static <A> Palette<A> create(int bits, List<A> paletteEntries) {
    return new HashMapPalette<>(bits, paletteEntries);
  }
  
  public int idFor(T value, PaletteResize<T> resizeHandler) {
    int id = this.values.getId(value);
    if (id == -1) {
      id = this.values.add(value);
      if (id >= 1 << this.bits)
        id = resizeHandler.onResize(this.bits + 1, value); 
    } 
    return id;
  }
  
  public boolean maybeHas(Predicate<T> predicate) {
    for (int i = 0; i < getSize(); i++) {
      if (predicate.test(this.values.byId(i)))
        return true; 
    } 
    return false;
  }
  
  public T valueFor(int index) {
    T value = this.values.byId(index);
    if (value == null)
      throw new MissingPaletteEntryException(index); 
    return value;
  }
  
  public void read(FriendlyByteBuf buffer, IdMap<T> globalMap) {
    this.values.clear();
    int size = buffer.readVarInt();
    for (int i = 0; i < size; i++)
      this.values.add(globalMap.byIdOrThrow(buffer.readVarInt())); 
  }
  
  public void write(FriendlyByteBuf buffer, IdMap<T> globalMap) {
    int size = getSize();
    buffer.writeVarInt(size);
    for (int i = 0; i < size; i++)
      buffer.writeVarInt(globalMap.getId(this.values.byId(i))); 
  }
  
  public int getSerializedSize(IdMap<T> globalMap) {
    int size = VarInt.getByteSize(getSize());
    for (int i = 0; i < getSize(); i++)
      size += VarInt.getByteSize(globalMap.getId(this.values.byId(i))); 
    return size;
  }
  
  public List<T> getEntries() {
    ArrayList<T> list = new ArrayList<>();
    Objects.requireNonNull(list);
    this.values.iterator().forEachRemaining(list::add);
    return list;
  }
  
  public int getSize() {
    return this.values.size();
  }
  
  public Palette<T> copy() {
    return new HashMapPalette(this.bits, this.values.copy());
  }
}
