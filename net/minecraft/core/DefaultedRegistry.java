package net.minecraft.core;

import net.minecraft.resources.Identifier;

public interface DefaultedRegistry<T> extends Registry<T> {
  Identifier getKey(T paramT);
  
  T getValue(Identifier paramIdentifier);
  
  T byId(int paramInt);
  
  Identifier getDefaultKey();
}
