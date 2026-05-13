package com.mojang.blaze3d;

import com.mojang.blaze3d.vertex.VertexSorting;
import org.joml.Matrix4f;

public enum ProjectionType {
  PERSPECTIVE(VertexSorting.DISTANCE_TO_ORIGIN, (matrix, bias) -> matrix.scale(1.0F - bias / 4096.0F)),
  ORTHOGRAPHIC(VertexSorting.ORTHOGRAPHIC_Z, (matrix, bias) -> matrix.translate(0.0F, 0.0F, bias / 512.0F));
  
  private final VertexSorting vertexSorting;
  
  private final LayeringTransform layeringTransform;
  
  ProjectionType(VertexSorting vertexSorting, LayeringTransform layeringTransform) {
    this.vertexSorting = vertexSorting;
    this.layeringTransform = layeringTransform;
  }
  
  public VertexSorting vertexSorting() {
    return this.vertexSorting;
  }
  
  public void applyLayeringTransform(Matrix4f matrix, float bias) {
    this.layeringTransform.apply(matrix, bias);
  }
  
  @FunctionalInterface
  private static interface LayeringTransform {
    void apply(Matrix4f param1Matrix4f, float param1Float);
  }
}
