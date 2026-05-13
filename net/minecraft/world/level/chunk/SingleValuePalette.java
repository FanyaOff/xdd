package net.minecraft.world.level.chunk;

import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.IdMap;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.VarInt;
import org.apache.commons.lang3.Validate;

public class SingleValuePalette<T> implements Palette<T> {
  private T value;
  
  public SingleValuePalette(List<T> paletteEntries) {
    if (!paletteEntries.isEmpty()) {
      Validate.isTrue((paletteEntries.size() <= 1), "Can't initialize SingleValuePalette with %d values.", (long)paletteEntries.size());
      this.value = paletteEntries.getFirst();
    } 
  }
  
  public static <A> Palette<A> create(int bits, List<A> paletteEntries) {
    return new SingleValuePalette<>(paletteEntries);
  }
  
  public int idFor(T value, PaletteResize<T> resizeHandler) {
    if (this.value == null || this.value == value) {
      this.value = value;
      return 0;
    } 
    return resizeHandler.onResize(1, value);
  }
  
  public boolean maybeHas(Predicate<T> predicate) {
    if (this.value == null)
      throw new IllegalStateException("Use of an uninitialized palette"); 
    return predicate.test(this.value);
  }
  
  public T valueFor(int index) {
    if (this.value == null || index != 0)
      throw new IllegalStateException("Missing Palette entry for id " + index + "."); 
    return this.value;
  }
  
  public void read(FriendlyByteBuf buffer, IdMap<T> globalMap) {
    this.value = globalMap.byIdOrThrow(buffer.readVarInt());
  }
  
  public void write(FriendlyByteBuf buffer, IdMap<T> globalMap) {
    if (this.value == null)
      throw new IllegalStateException("Use of an uninitialized palette"); 
    buffer.writeVarInt(globalMap.getId(this.value));
  }
  
  public int getSerializedSize(IdMap<T> globalMap) {
    if (this.value == null)
      throw new IllegalStateException("Use of an uninitialized palette"); 
    return VarInt.getByteSize(globalMap.getId(this.value));
  }
  
  public int getSize() {
    return 1;
  }
  
  public Palette<T> copy() {
    if (this.value == null)
      throw new IllegalStateException("Use of an uninitialized palette"); 
    return this;
  }
}
