package com.mojang.blaze3d.vertex;

import com.google.common.primitives.Floats;
import it.unimi.dsi.fastutil.ints.IntArrays;
import java.util.Objects;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public interface VertexSorting {
  public static final VertexSorting DISTANCE_TO_ORIGIN = byDistance(0.0F, 0.0F, 0.0F);
  
  public static final VertexSorting ORTHOGRAPHIC_Z = byDistance(point -> -point.z());
  
  static VertexSorting byDistance(float x, float y, float z) {
    return byDistance(new Vector3f(x, y, z));
  }
  
  static VertexSorting byDistance(Vector3fc origin) {
    Objects.requireNonNull(origin);
    return byDistance(origin::distanceSquared);
  }
  
  static VertexSorting byDistance(DistanceFunction function) {
    return values -> {
        Vector3f scratch = new Vector3f();
        float[] keys = new float[values.size()];
        int[] indices = new int[values.size()];
        for (int i = 0; i < values.size(); i++) {
          keys[i] = function.apply(values.get(i, scratch));
          indices[i] = i;
        } 
        IntArrays.mergeSort(indices, (o1, o2) -> Floats.compare(keys[o2], keys[o1]));
        return indices;
      };
  }
  
  int[] sort(CompactVectorArray paramCompactVectorArray);
  
  @FunctionalInterface
  public static interface DistanceFunction {
    float apply(Vector3f param1Vector3f);
  }
}
