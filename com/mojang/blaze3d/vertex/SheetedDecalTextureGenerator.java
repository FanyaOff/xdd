package com.mojang.blaze3d.vertex;

import net.minecraft.core.Direction;
import org.joml.Matrix3f;
import org.joml.Matrix3fc;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Quaternionfc;
import org.joml.Vector3f;

public class SheetedDecalTextureGenerator implements VertexConsumer {
  private final VertexConsumer delegate;
  
  private final Matrix4f cameraInversePose;
  
  private final Matrix3f normalInversePose;
  
  private final float textureScale;
  
  private final Vector3f worldPos = new Vector3f();
  
  private final Vector3f normal = new Vector3f();
  
  private float x;
  
  private float y;
  
  private float z;
  
  public SheetedDecalTextureGenerator(VertexConsumer delegate, PoseStack.Pose cameraPose, float textureScale) {
    this.delegate = delegate;
    this.cameraInversePose = new Matrix4f((Matrix4fc)cameraPose.pose()).invert();
    this.normalInversePose = new Matrix3f((Matrix3fc)cameraPose.normal()).invert();
    this.textureScale = textureScale;
  }
  
  public VertexConsumer addVertex(float x, float y, float z) {
    this.x = x;
    this.y = y;
    this.z = z;
    this.delegate.addVertex(x, y, z);
    return this;
  }
  
  public VertexConsumer setColor(int r, int g, int b, int a) {
    this.delegate.setColor(-1);
    return this;
  }
  
  public VertexConsumer setColor(int color) {
    this.delegate.setColor(-1);
    return this;
  }
  
  public VertexConsumer setUv(float u, float v) {
    return this;
  }
  
  public VertexConsumer setUv1(int u, int v) {
    this.delegate.setUv1(u, v);
    return this;
  }
  
  public VertexConsumer setUv2(int u, int v) {
    this.delegate.setUv2(u, v);
    return this;
  }
  
  public VertexConsumer setNormal(float x, float y, float z) {
    this.delegate.setNormal(x, y, z);
    Vector3f normal = this.normalInversePose.transform(x, y, z, this.normal);
    Direction direction = Direction.getApproximateNearest(normal.x(), normal.y(), normal.z());
    Vector3f worldPos = this.cameraInversePose.transformPosition(this.x, this.y, this.z, this.worldPos);
    worldPos.rotateY(3.1415927F);
    worldPos.rotateX(-1.5707964F);
    worldPos.rotate((Quaternionfc)direction.getRotation());
    this.delegate.setUv(-worldPos.x() * this.textureScale, -worldPos.y() * this.textureScale);
    return this;
  }
  
  public VertexConsumer setLineWidth(float width) {
    this.delegate.setLineWidth(width);
    return this;
  }
}
