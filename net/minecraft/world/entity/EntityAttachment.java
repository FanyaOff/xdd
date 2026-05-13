package net.minecraft.world.entity;

import java.util.List;
import net.minecraft.world.phys.Vec3;

public enum EntityAttachment {
  PASSENGER(Fallback.AT_HEIGHT),
  VEHICLE(Fallback.AT_FEET),
  NAME_TAG(Fallback.AT_HEIGHT),
  WARDEN_CHEST(Fallback.AT_CENTER);
  
  private final Fallback fallback;
  
  EntityAttachment(Fallback fallback) {
    this.fallback = fallback;
  }
  
  public List<Vec3> createFallbackPoints(float width, float height) {
    return this.fallback.create(width, height);
  }
  
  public static interface Fallback {
    public static final List<Vec3> ZERO = List.of(Vec3.ZERO);
    
    public static final Fallback AT_FEET = (width, height) -> ZERO;
    
    public static final Fallback AT_HEIGHT = (width, height) -> List.of(new Vec3(0.0D, (double)height, 0.0D));
    
    public static final Fallback AT_CENTER = (width, height) -> List.of(new Vec3(0.0D, (double)height / 2.0D, 0.0D));
    
    List<Vec3> create(float param1Float1, float param1Float2);
  }
}
