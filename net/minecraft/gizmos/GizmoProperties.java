package net.minecraft.gizmos;

public interface GizmoProperties {
  GizmoProperties setAlwaysOnTop();
  
  GizmoProperties persistForMillis(int paramInt);
  
  GizmoProperties fadeOut();
}
