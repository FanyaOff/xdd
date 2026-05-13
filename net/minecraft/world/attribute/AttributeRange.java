package net.minecraft.world.attribute;

import com.mojang.serialization.DataResult;
import net.minecraft.util.Mth;

public interface AttributeRange<Value> {
  public static final AttributeRange<Float> UNIT_FLOAT = ofFloat(0.0F, 1.0F);
  
  public static final AttributeRange<Float> NON_NEGATIVE_FLOAT = ofFloat(0.0F, Float.POSITIVE_INFINITY);
  
  static <Value> AttributeRange<Value> any() {
    return new AttributeRange<>() {
        public DataResult<Value> validate(Value value) {
          return DataResult.success(value);
        }
        
        public Value sanitize(Value value) {
          return value;
        }
      };
  }
  
  static AttributeRange<Float> ofFloat(final float minValue, final float maxValue) {
    return new AttributeRange<>() {
        public DataResult<Float> validate(Float value) {
          if (value >= minValue && value <= maxValue)
            return DataResult.success(value); 
          return DataResult.error(() -> "" + value + " is not in range [" + value + "; " + minValue + "]");
        }
        
        public Float sanitize(Float value) {
          if (value >= minValue && value <= maxValue)
            return value; 
          return Mth.clamp(value.floatValue(), minValue, maxValue);
        }
      };
  }
  
  DataResult<Value> validate(Value paramValue);
  
  Value sanitize(Value paramValue);
}
