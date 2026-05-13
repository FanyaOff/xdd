package net.minecraft.world.attribute;

import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;

public interface LerpFunction<T> {
  static LerpFunction<Float> ofFloat() {
    return Mth::lerp;
  }
  
  static LerpFunction<Integer> ofInteger() {
    return Mth::lerpInt;
  }
  
  static LerpFunction<Float> ofDegrees(float maxDelta) {
    return (alpha, from, to) -> {
        float delta = Mth.wrapDegrees(to - from);
        if (Math.abs(delta) >= maxDelta)
          return to; 
        return from + alpha * delta;
      };
  }
  
  static <T> LerpFunction<T> ofConstant() {
    return (alpha, from, to) -> from;
  }
  
  static <T> LerpFunction<T> ofStep(float threshold) {
    return (alpha, from, to) -> (alpha >= threshold) ? to : from;
  }
  
  static LerpFunction<Integer> ofColor() {
    return ARGB::srgbLerp;
  }
  
  T apply(float paramFloat, T paramT1, T paramT2);
}
