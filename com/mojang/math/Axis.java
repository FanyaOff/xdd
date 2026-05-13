package com.mojang.math;

import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector3fc;

@FunctionalInterface
public interface Axis {
  public static final Axis XN = angle -> new Quaternionf().rotationX(-angle);
  
  public static final Axis XP = angle -> new Quaternionf().rotationX(angle);
  
  public static final Axis YN = angle -> new Quaternionf().rotationY(-angle);
  
  public static final Axis YP = angle -> new Quaternionf().rotationY(angle);
  
  public static final Axis ZN = angle -> new Quaternionf().rotationZ(-angle);
  
  public static final Axis ZP = angle -> new Quaternionf().rotationZ(angle);
  
  static Axis of(Vector3f vector) {
    return angle -> new Quaternionf().rotationAxis(angle, (Vector3fc)vector);
  }
  
  default Quaternionf rotationDegrees(float angle) {
    return rotation(angle * 0.017453292F);
  }
  
  Quaternionf rotation(float paramFloat);
}
