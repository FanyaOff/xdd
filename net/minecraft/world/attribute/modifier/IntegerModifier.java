package net.minecraft.world.attribute.modifier;

import com.mojang.serialization.Codec;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.LerpFunction;

public interface IntegerModifier<Argument> extends AttributeModifier<Integer, Argument> {
  public static final IntegerModifier<Integer> ADD = Integer::sum;
  
  public static final IntegerModifier<Integer> SUBTRACT = (a, b) -> a - b;
  
  public static final IntegerModifier<Integer> MULTIPLY = (a, b) -> a * b;
  
  public static final IntegerModifier<Integer> MINIMUM = Math::min;
  
  public static final IntegerModifier<Integer> MAXIMUM = Math::max;
  
  Integer apply(Integer paramInteger, Argument paramArgument);
  
  @FunctionalInterface
  public static interface Simple extends IntegerModifier<Integer> {
    default Codec<Integer> argumentCodec(EnvironmentAttribute<Integer> type) {
      return (Codec<Integer>)Codec.INT;
    }
    
    default LerpFunction<Integer> argumentKeyframeLerp(EnvironmentAttribute<Integer> type) {
      return LerpFunction.ofInteger();
    }
  }
}
