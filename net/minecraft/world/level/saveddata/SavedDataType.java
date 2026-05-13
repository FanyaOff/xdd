package net.minecraft.world.level.saveddata;

import com.mojang.serialization.Codec;
import java.util.function.Supplier;
import net.minecraft.resources.Identifier;
import net.minecraft.util.datafix.DataFixTypes;

public final class SavedDataType<T extends SavedData> extends Record {
  private final Identifier id;
  
  private final Supplier<T> constructor;
  
  private final Codec<T> codec;
  
  private final DataFixTypes dataFixType;
  
  public SavedDataType(Identifier id, Supplier<T> constructor, Codec<T> codec, DataFixTypes dataFixType) {
    this.id = id;
    this.constructor = constructor;
    this.codec = codec;
    this.dataFixType = dataFixType;
  }
  
  public Identifier id() {
    return this.id;
  }
  
  public Supplier<T> constructor() {
    return this.constructor;
  }
  
  public Codec<T> codec() {
    return this.codec;
  }
  
  public DataFixTypes dataFixType() {
    return this.dataFixType;
  }
  
  public boolean equals(Object obj) {
    if (obj instanceof SavedDataType) {
      SavedDataType<?> type = (SavedDataType)obj;
      if (this.id.equals(type.id))
        return true; 
    } 
    return false;
  }
  
  public int hashCode() {
    return this.id.hashCode();
  }
  
  public String toString() {
    return "SavedDataType[" + String.valueOf(this.id) + "]";
  }
}
