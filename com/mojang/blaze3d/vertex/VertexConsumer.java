package com.mojang.blaze3d.vertex;

import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import org.joml.Matrix3x2fc;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector2f;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public interface VertexConsumer {
  VertexConsumer addVertex(float paramFloat1, float paramFloat2, float paramFloat3);
  
  VertexConsumer setColor(int paramInt1, int paramInt2, int paramInt3, int paramInt4);
  
  VertexConsumer setColor(int paramInt);
  
  VertexConsumer setUv(float paramFloat1, float paramFloat2);
  
  VertexConsumer setUv1(int paramInt1, int paramInt2);
  
  VertexConsumer setUv2(int paramInt1, int paramInt2);
  
  VertexConsumer setNormal(float paramFloat1, float paramFloat2, float paramFloat3);
  
  VertexConsumer setLineWidth(float paramFloat);
  
  default void addVertex(float x, float y, float z, int color, float u, float v, int overlayCoords, int lightCoords, float nx, float ny, float nz) {
    addVertex(x, y, z);
    setColor(color);
    setUv(u, v);
    setOverlay(overlayCoords);
    setLight(lightCoords);
    setNormal(nx, ny, nz);
  }
  
  default VertexConsumer setColor(float r, float g, float b, float a) {
    return setColor((int)(r * 255.0F), (int)(g * 255.0F), (int)(b * 255.0F), (int)(a * 255.0F));
  }
  
  default VertexConsumer setLight(int packedLightCoords) {
    return setUv2(packedLightCoords & 0xFFFF, packedLightCoords >> 16 & 0xFFFF);
  }
  
  default VertexConsumer setOverlay(int packedOverlayCoords) {
    return setUv1(packedOverlayCoords & 0xFFFF, packedOverlayCoords >> 16 & 0xFFFF);
  }
  
  default void putBlockBakedQuad(float x, float y, float z, BakedQuad quad, QuadInstance instance) {
    Vector3fc normal = quad.direction().getUnitVec3f();
    int lightEmission = quad.materialInfo().lightEmission();
    for (int vertex = 0; vertex < 4; vertex++) {
      Vector3fc pos = quad.position(vertex);
      long packedUv = quad.packedUV(vertex);
      int vertexColor = instance.getColor(vertex);
      int light = instance.getLightCoordsWithEmission(vertex, lightEmission);
      float u = UVPair.unpackU(packedUv);
      float v = UVPair.unpackV(packedUv);
      addVertex(pos.x() + x, pos.y() + y, pos.z() + z, vertexColor, u, v, instance.overlayCoords(), light, normal.x(), normal.y(), normal.z());
    } 
  }
  
  default void putBakedQuad(PoseStack.Pose pose, BakedQuad quad, QuadInstance instance) {
    Vector3fc normalVec = quad.direction().getUnitVec3f();
    Matrix4f matrix = pose.pose();
    Vector3f normal = pose.transformNormal(normalVec, new Vector3f());
    int lightEmission = quad.materialInfo().lightEmission();
    for (int vertex = 0; vertex < 4; vertex++) {
      Vector3fc position = quad.position(vertex);
      long packedUv = quad.packedUV(vertex);
      int vertexColor = instance.getColor(vertex);
      int light = instance.getLightCoordsWithEmission(vertex, lightEmission);
      Vector3f pos = matrix.transformPosition(position, new Vector3f());
      float u = UVPair.unpackU(packedUv);
      float v = UVPair.unpackV(packedUv);
      addVertex(pos.x(), pos.y(), pos.z(), vertexColor, u, v, instance.overlayCoords(), light, normal.x(), normal.y(), normal.z());
    } 
  }
  
  default VertexConsumer addVertex(Vector3fc position) {
    return addVertex(position.x(), position.y(), position.z());
  }
  
  default VertexConsumer addVertex(PoseStack.Pose pose, Vector3fc position) {
    return addVertex(pose, position.x(), position.y(), position.z());
  }
  
  default VertexConsumer addVertex(PoseStack.Pose pose, float x, float y, float z) {
    return addVertex((Matrix4fc)pose.pose(), x, y, z);
  }
  
  default VertexConsumer addVertex(Matrix4fc pose, float x, float y, float z) {
    Vector3f pos = pose.transformPosition(x, y, z, new Vector3f());
    return addVertex(pos.x(), pos.y(), pos.z());
  }
  
  default VertexConsumer addVertexWith2DPose(Matrix3x2fc pose, float x, float y) {
    Vector2f pos = pose.transformPosition(x, y, new Vector2f());
    return addVertex(pos.x(), pos.y(), 0.0F);
  }
  
  default VertexConsumer setNormal(PoseStack.Pose pose, float x, float y, float z) {
    Vector3f normal = pose.transformNormal(x, y, z, new Vector3f());
    return setNormal(normal.x(), normal.y(), normal.z());
  }
  
  default VertexConsumer setNormal(PoseStack.Pose pose, Vector3fc normal) {
    return setNormal(pose, normal.x(), normal.y(), normal.z());
  }
}
