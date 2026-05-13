package net.minecraft.client.renderer.block.dispatch;

import com.mojang.math.Quadrant;
import java.util.function.UnaryOperator;
import net.minecraft.resources.Identifier;

@FunctionalInterface
public interface VariantMutator extends UnaryOperator<Variant> {
  @FunctionalInterface
  public static interface VariantProperty<T> {
    Variant apply(Variant param1Variant, T param1T);
    
    default VariantMutator withValue(T value) {
      return variant -> apply(variant, value);
    }
  }
  
  public static final VariantProperty<Quadrant> X_ROT = Variant::withXRot;
  
  public static final VariantProperty<Quadrant> Y_ROT = Variant::withYRot;
  
  public static final VariantProperty<Quadrant> Z_ROT = Variant::withZRot;
  
  public static final VariantProperty<Identifier> MODEL = Variant::withModel;
  
  public static final VariantProperty<Boolean> UV_LOCK = Variant::withUvLock;
  
  default VariantMutator then(VariantMutator other) {
    return variant -> other.apply(apply(variant));
  }
}
