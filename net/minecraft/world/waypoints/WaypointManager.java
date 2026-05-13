package net.minecraft.world.waypoints;

public interface WaypointManager<T extends Waypoint> {
  void trackWaypoint(T paramT);
  
  void updateWaypoint(T paramT);
  
  void untrackWaypoint(T paramT);
}
