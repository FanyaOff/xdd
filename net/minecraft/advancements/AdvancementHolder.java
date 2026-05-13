package net.minecraft.advancements;

import java.util.List;
import java.util.function.BiFunction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;

public final class AdvancementHolder extends Record {
  private final Identifier id;
  
  private final Advancement value;
  
  public AdvancementHolder(Identifier id, Advancement value) {
    this.id = id;
    this.value = value;
  }
  
  public Identifier id() {
    return this.id;
  }
  
  public Advancement value() {
    return this.value;
  }
  
  public static final StreamCodec<RegistryFriendlyByteBuf, AdvancementHolder> STREAM_CODEC = (StreamCodec)StreamCodec.composite(Identifier.STREAM_CODEC, AdvancementHolder::id, (StreamCodec)Advancement.STREAM_CODEC, AdvancementHolder::value, AdvancementHolder::new);
  
  public static final StreamCodec<RegistryFriendlyByteBuf, List<AdvancementHolder>> LIST_STREAM_CODEC = STREAM_CODEC.apply(ByteBufCodecs.list());
  
  public boolean equals(Object obj) {
    if (this == obj)
      return true; 
    if (obj instanceof AdvancementHolder) {
      AdvancementHolder holder = (AdvancementHolder)obj;
      if (this.id.equals(holder.id))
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
