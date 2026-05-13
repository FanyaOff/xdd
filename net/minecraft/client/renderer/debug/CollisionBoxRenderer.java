package net.minecraft.client.renderer.debug;

import com.google.common.collect.ImmutableList;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.util.Util;
import net.minecraft.util.debug.DebugValueAccess;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;

public class CollisionBoxRenderer implements DebugRenderer.SimpleDebugRenderer {
  private final Minecraft minecraft;
  
  private double lastUpdateTime = Double.MIN_VALUE;
  
  private List<VoxelShape> shapes = Collections.emptyList();
  
  public CollisionBoxRenderer(Minecraft minecraft) {
    this.minecraft = minecraft;
  }
  
  public void emitGizmos(double camX, double camY, double camZ, DebugValueAccess debugValues, Frustum frustum, float partialTicks) {
    double time = (double)Util.getNanos();
    if (time - this.lastUpdateTime > 1.0E8D) {
      this.lastUpdateTime = time;
      Entity cameraEntity = this.minecraft.getCameraEntity();
      this.shapes = (List<VoxelShape>)ImmutableList.copyOf(cameraEntity.level().getCollisions(cameraEntity, cameraEntity.getBoundingBox().inflate(6.0D)));
    } 
    for (VoxelShape shape : this.shapes) {
      GizmoStyle style = GizmoStyle.stroke(-1);
      for (AABB aabb : shape.toAabbs())
        Gizmos.cuboid(aabb, style); 
    } 
  }
}
