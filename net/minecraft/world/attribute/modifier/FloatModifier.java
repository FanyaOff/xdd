package net.minecraft.world.attribute.modifier;

import com.mojang.serialization.Codec;
import net.minecraft.util.Mth;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.LerpFunction;

public interface FloatModifier<Argument> extends AttributeModifier<Float, Argument> {
  public static final FloatModifier<FloatWithAlpha> ALPHA_BLEND = new FloatModifier<>() {
      public Float apply(Float subject, FloatWithAlpha argument) {
        return Mth.lerp(argument.alpha(), subject.floatValue(), argument.value());
      }
      
      public Codec<FloatWithAlpha> argumentCodec(EnvironmentAttribute<Float> type) {
        return FloatWithAlpha.CODEC;
      }
      
      public LerpFunction<FloatWithAlpha> argumentKeyframeLerp(EnvironmentAttribute<Float> type) {
        return (alpha, from, to) -> new FloatWithAlpha(
            Mth.lerp(alpha, from.value(), to.value()), 
            Mth.lerp(alpha, from.alpha(), to.alpha()));
      }
    };
  
  public static final FloatModifier<Float> ADD = Float::sum;
  
  public static final FloatModifier<Float> SUBTRACT = (a, b) -> a - b;
  
  public static final FloatModifier<Float> MULTIPLY = (a, b) -> a * b;
  
  public static final FloatModifier<Float> MINIMUM = Math::min;
  
  public static final FloatModifier<Float> MAXIMUM = Math::max;
  
  @FunctionalInterface
  public static interface Simple extends FloatModifier<Float> {
    default Codec<Float> argumentCodec(EnvironmentAttribute<Float> type) {
      return (Codec<Float>)Codec.FLOAT;
    }
    
    default LerpFunction<Float> argumentKeyframeLerp(EnvironmentAttribute<Float> type) {
      return LerpFunction.ofFloat();
    }
  }
}
