package net.minecraft.gizmos;

public interface GizmoCollector {
  public static final GizmoProperties IGNORED = new GizmoProperties() {
      public GizmoProperties setAlwaysOnTop() {
        return this;
      }
      
      public GizmoProperties persistForMillis(int milliseconds) {
        return this;
      }
      
      public GizmoProperties fadeOut() {
        return this;
      }
    };
  
  public static final GizmoCollector NOOP = gizmo -> IGNORED;
  
  GizmoProperties add(Gizmo paramGizmo);
}
