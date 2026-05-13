package net.minecraft.world.item.crafting;

import java.util.function.BiFunction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;

public final class RecipeHolder<T extends Recipe<?>> extends Record {
  private final ResourceKey<Recipe<?>> id;
  
  private final T value;
  
  public RecipeHolder(ResourceKey<Recipe<?>> id, T value) {
    this.id = id;
    this.value = value;
  }
  
  public ResourceKey<Recipe<?>> id() {
    return this.id;
  }
  
  public T value() {
    return this.value;
  }
  
  public static final StreamCodec<RegistryFriendlyByteBuf, RecipeHolder<?>> STREAM_CODEC = StreamCodec.composite(
      (StreamCodec)ResourceKey.streamCodec(Registries.RECIPE), RecipeHolder::id, Recipe.STREAM_CODEC, RecipeHolder::value, RecipeHolder::new);
  
  public boolean equals(Object obj) {
    if (this == obj)
      return true; 
    if (obj instanceof RecipeHolder) {
      RecipeHolder<?> holder = (RecipeHolder)obj;
      if (this.id == holder.id)
        return true; 
    } 
    return false;
  }
  
  public int hashCode() {
    return this.id.hashCode();
  }
  
  public String toString() {
    return this.id.toString();
  }
}
