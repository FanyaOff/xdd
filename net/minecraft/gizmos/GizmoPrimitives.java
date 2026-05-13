package net.minecraft.gizmos;

import net.minecraft.world.phys.Vec3;

public interface GizmoPrimitives {
  void addPoint(Vec3 paramVec3, int paramInt, float paramFloat);
  
  void addLine(Vec3 paramVec31, Vec3 paramVec32, int paramInt, float paramFloat);
  
  void addTriangleFan(Vec3[] paramArrayOfVec3, int paramInt);
  
  void addQuad(Vec3 paramVec31, Vec3 paramVec32, Vec3 paramVec33, Vec3 paramVec34, int paramInt);
  
  void addText(Vec3 paramVec3, String paramString, TextGizmo.Style paramStyle);
}
