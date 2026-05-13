package net.minecraft.util;

import java.util.function.Function;

public interface BoundedFloatFunction<C> {
  float apply(C paramC);
  
  float minValue();
  
  float maxValue();
  
  static <C> BoundedFloatFunction<C> constant(final float value) {
    return new BoundedFloatFunction<>() {
        public float apply(C c) {
          return value;
        }
        
        public float minValue() {
          return value;
        }
        
        public float maxValue() {
          return value;
        }
      };
  }
  
  public static final BoundedFloatFunction<Float> IDENTITY = new BoundedFloatFunction<>() {
      public float apply(Float value) {
        return value;
      }
      
      public float minValue() {
        return Float.NEGATIVE_INFINITY;
      }
      
      public float maxValue() {
        return Float.POSITIVE_INFINITY;
      }
    };
  
  default <C2> BoundedFloatFunction<C2> comap(final Function<C2, C> function) {
    final BoundedFloatFunction<C> outer = this;
    return new BoundedFloatFunction<>(this) {
        public float apply(C2 c2) {
          return outer.apply(function.apply(c2));
        }
        
        public float minValue() {
          return outer.minValue();
        }
        
        public float maxValue() {
          return outer.maxValue();
        }
      };
  }
}
