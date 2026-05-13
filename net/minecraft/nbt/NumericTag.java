package net.minecraft.nbt;

import java.util.Optional;

public interface NumericTag extends PrimitiveTag {
  byte byteValue();
  
  short shortValue();
  
  int intValue();
  
  long longValue();
  
  float floatValue();
  
  double doubleValue();
  
  Number box();
  
  default Optional<Number> asNumber() {
    return Optional.of(box());
  }
  
  default Optional<Byte> asByte() {
    return Optional.of(Byte.valueOf(byteValue()));
  }
  
  default Optional<Short> asShort() {
    return Optional.of(Short.valueOf(shortValue()));
  }
  
  default Optional<Integer> asInt() {
    return Optional.of(Integer.valueOf(intValue()));
  }
  
  default Optional<Long> asLong() {
    return Optional.of(Long.valueOf(longValue()));
  }
  
  default Optional<Float> asFloat() {
    return Optional.of(Float.valueOf(floatValue()));
  }
  
  default Optional<Double> asDouble() {
    return Optional.of(Double.valueOf(doubleValue()));
  }
  
  default Optional<Boolean> asBoolean() {
    return Optional.of(Boolean.valueOf((byteValue() != 0)));
  }
}
