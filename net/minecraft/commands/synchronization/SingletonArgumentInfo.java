package net.minecraft.commands.synchronization;

import com.google.gson.JsonObject;
import com.mojang.brigadier.arguments.ArgumentType;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.network.FriendlyByteBuf;

public class SingletonArgumentInfo<A extends ArgumentType<?>> implements ArgumentTypeInfo<A, SingletonArgumentInfo<A>.Template> {
  private final Template template;
  
  public final class Template implements ArgumentTypeInfo.Template<A> {
    private final Function<CommandBuildContext, A> constructor;
    
    public Template(Function<CommandBuildContext, A> constructor) {
      this.constructor = constructor;
    }
    
    public A instantiate(CommandBuildContext context) {
      return this.constructor.apply(context);
    }
    
    public ArgumentTypeInfo<A, ?> type() {
      return SingletonArgumentInfo.this;
    }
  }
  
  private SingletonArgumentInfo(Function<CommandBuildContext, A> constructor) {
    this.template = new Template(constructor);
  }
  
  public static <T extends ArgumentType<?>> SingletonArgumentInfo<T> contextFree(Supplier<T> constructor) {
    return new SingletonArgumentInfo<>(context -> constructor.get());
  }
  
  public static <T extends ArgumentType<?>> SingletonArgumentInfo<T> contextAware(Function<CommandBuildContext, T> constructor) {
    return new SingletonArgumentInfo<>(constructor);
  }
  
  public void serializeToNetwork(Template template, FriendlyByteBuf out) {}
  
  public void serializeToJson(Template template, JsonObject out) {}
  
  public Template deserializeFromNetwork(FriendlyByteBuf in) {
    return this.template;
  }
  
  public Template unpack(A argument) {
    return this.template;
  }
}
