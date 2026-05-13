package net.minecraft.world.level.chunk;

import java.util.function.Predicate;
import net.minecraft.core.IdMap;
import net.minecraft.network.FriendlyByteBuf;

public class GlobalPalette<T> implements Palette<T> {
  private final IdMap<T> registry;
  
  public GlobalPalette(IdMap<T> registry) {
    this.registry = registry;
  }
  
  public int idFor(T value, PaletteResize<T> resizeHandler) {
    int id = this.registry.getId(value);
    return (id == -1) ? 0 : id;
  }
  
  public boolean maybeHas(Predicate<T> predicate) {
    return true;
  }
  
  public T valueFor(int index) {
    T value = this.registry.byId(index);
    if (value == null)
      throw new MissingPaletteEntryException(index); 
    return value;
  }
  
  public void read(FriendlyByteBuf buffer, IdMap<T> globalMap) {}
  
  public void write(FriendlyByteBuf buffer, IdMap<T> globalMap) {}
  
  public int getSerializedSize(IdMap<T> globalMap) {
    return 0;
  }
  
  public int getSize() {
    return this.registry.size();
  }
  
  public Palette<T> copy() {
    return this;
  }
}
