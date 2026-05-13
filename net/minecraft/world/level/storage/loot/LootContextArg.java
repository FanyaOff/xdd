package net.minecraft.world.level.storage.loot;

import com.mojang.serialization.Codec;
import java.util.function.Function;
import java.util.function.UnaryOperator;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.StringRepresentable;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.level.block.entity.BlockEntity;

public interface LootContextArg<R> {
  public static final Codec<LootContextArg<Object>> ENTITY_OR_BLOCK = createArgCodec(builder -> 
      builder.anyOf(LootContext.EntityTarget.values())
      .anyOf(LootContext.BlockEntityTarget.values()));
  
  static <U> LootContextArg<U> cast(LootContextArg<? extends U> original) {
    return (LootContextArg<U>)original;
  }
  
  static <R> Codec<LootContextArg<R>> createArgCodec(UnaryOperator<ArgCodecBuilder<R>> consumer) {
    return consumer.apply(new ArgCodecBuilder<>()).build();
  }
  
  R get(LootContext paramLootContext);
  
  ContextKey<?> contextParam();
  
  public static interface Getter<T, R> extends LootContextArg<R> {
    R get(T param1T);
    
    ContextKey<? extends T> contextParam();
    
    default R get(LootContext context) {
      T value = context.getOptionalParameter(contextParam());
      return (value != null) ? get(value) : null;
    }
  }
  
  public static interface SimpleGetter<T> extends LootContextArg<T> {
    ContextKey<? extends T> contextParam();
    
    default T get(LootContext context) {
      return context.getOptionalParameter(contextParam());
    }
  }
  
  public static final class ArgCodecBuilder<R> {
    private final ExtraCodecs.LateBoundIdMapper<String, LootContextArg<R>> sources = new ExtraCodecs.LateBoundIdMapper<>();
    
    public <T> ArgCodecBuilder<R> anyOf(T[] targets, Function<T, String> nameGetter, Function<T, ? extends LootContextArg<R>> argFactory) {
      for (T target : targets)
        this.sources.put(nameGetter.apply(target), argFactory.apply(target)); 
      return this;
    }
    
    public <T extends StringRepresentable> ArgCodecBuilder<R> anyOf(T[] targets, Function<T, ? extends LootContextArg<R>> argFactory) {
      return anyOf(targets, StringRepresentable::getSerializedName, argFactory);
    }
    
    public <T extends StringRepresentable & LootContextArg<? extends R>> ArgCodecBuilder<R> anyOf(T[] targets) {
      return anyOf(targets, x$0 -> LootContextArg.cast((LootContextArg)x$0));
    }
    
    public ArgCodecBuilder<R> anyEntity(Function<? super ContextKey<? extends Entity>, ? extends LootContextArg<R>> function) {
      return anyOf(LootContext.EntityTarget.values(), target -> function.apply(target.contextParam()));
    }
    
    public ArgCodecBuilder<R> anyBlockEntity(Function<? super ContextKey<? extends BlockEntity>, ? extends LootContextArg<R>> function) {
      return anyOf(LootContext.BlockEntityTarget.values(), target -> function.apply(target.contextParam()));
    }
    
    public ArgCodecBuilder<R> anyItemStack(Function<? super ContextKey<? extends ItemInstance>, ? extends LootContextArg<R>> function) {
      return anyOf(LootContext.ItemStackTarget.values(), target -> function.apply(target.contextParam()));
    }
    
    private Codec<LootContextArg<R>> build() {
      return this.sources.codec((Codec<String>)Codec.STRING);
    }
  }
}
