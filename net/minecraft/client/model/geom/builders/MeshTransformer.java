package net.minecraft.client.model.geom.builders;

import net.minecraft.client.model.geom.PartPose;

@FunctionalInterface
public interface MeshTransformer {
  public static final MeshTransformer IDENTITY = mesh -> mesh;
  
  static MeshTransformer scaling(float factor) {
    float yOffset = 24.016F * (1.0F - factor);
    return mesh -> mesh.transformed(pose -> pose.scaled(factor).translated(0.0F, yOffset, 0.0F));
  }
  
  MeshDefinition apply(MeshDefinition paramMeshDefinition);
}
