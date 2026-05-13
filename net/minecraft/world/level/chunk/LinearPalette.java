package net.minecraft.world.level.chunk;

import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.IdMap;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.VarInt;
import org.apache.commons.lang3.Validate;

public class LinearPalette<T> implements Palette<T> {
  private final T[] values;
  
  private final int bits;
  
  private int size;
  
  private LinearPalette(int bits, List<T> paletteEntries) {
    this.values = (T[])new Object[1 << bits];
    this.bits = bits;
    Validate.isTrue((paletteEntries.size() <= this.values.length), "Can't initialize LinearPalette of size %d with %d entries", this.values.length, paletteEntries.size());
    for (int i = 0; i < paletteEntries.size(); i++)
      this.values[i] = paletteEntries.get(i); 
    this.size = paletteEntries.size();
  }
  
  private LinearPalette(T[] values, int bits, int size) {
    this.values = values;
    this.bits = bits;
    this.size = size;
  }
  
  public static <A> Palette<A> create(int bits, List<A> paletteEntries) {
    return new LinearPalette<>(bits, paletteEntries);
  }
  
  public int idFor(T value, PaletteResize<T> resizeHandler) {
    for (int i = 0; i < this.size; i++) {
      if (this.values[i] == value)
        return i; 
    } 
    int index = this.size;
    if (index < this.values.length) {
      this.values[index] = value;
      this.size++;
      return index;
    } 
    return resizeHandler.onResize(this.bits + 1, value);
  }
  
  public boolean maybeHas(Predicate<T> predicate) {
    for (int i = 0; i < this.size; i++) {
      if (predicate.test(this.values[i]))
        return true; 
    } 
    return false;
  }
  
  public T valueFor(int index) {
    if (index >= 0 && index < this.size)
      return this.values[index]; 
    throw new MissingPaletteEntryException(index);
  }
  
  public void read(FriendlyByteBuf buffer, IdMap<T> globalMap) {
    this.size = buffer.readVarInt();
    for (int i = 0; i < this.size; i++)
      this.values[i] = globalMap.byIdOrThrow(buffer.readVarInt()); 
  }
  
  public void write(FriendlyByteBuf buffer, IdMap<T> globalMap) {
    buffer.writeVarInt(this.size);
    for (int i = 0; i < this.size; i++)
      buffer.writeVarInt(globalMap.getId(this.values[i])); 
  }
  
  public int getSerializedSize(IdMap<T> globalMap) {
    int result = VarInt.getByteSize(getSize());
    for (int i = 0; i < getSize(); i++)
      result += VarInt.getByteSize(globalMap.getId(this.values[i])); 
    return result;
  }
  
  public int getSize() {
    return this.size;
  }
  
  public Palette<T> copy() {
    return new LinearPalette((T[])this.values.clone(), this.bits, this.size);
  }
}
