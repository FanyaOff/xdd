package net.minecraft.world.entity;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.phys.Vec3;

public class EntityAttachments {
  private final Map<EntityAttachment, List<Vec3>> attachments;
  
  private EntityAttachments(Map<EntityAttachment, List<Vec3>> attachments) {
    this.attachments = attachments;
  }
  
  public static EntityAttachments createDefault(float width, float height) {
    return builder().build(width, height);
  }
  
  public static Builder builder() {
    return new Builder();
  }
  
  public EntityAttachments scale(float x, float y, float z) {
    return new EntityAttachments(Util.makeEnumMap(EntityAttachment.class, attachment -> {
            List<Vec3> list = new ArrayList<>();
            for (Vec3 vec3 : this.attachments.get(attachment))
              list.add(vec3.multiply((double)x, (double)y, (double)z)); 
            return list;
          }));
  }
  
  public Vec3 getNullable(EntityAttachment attachment, int index, float rotY) {
    List<Vec3> points = this.attachments.get(attachment);
    if (index < 0 || index >= points.size())
      return null; 
    return transformPoint(points.get(index), rotY);
  }
  
  public Vec3 get(EntityAttachment attachment, int index, float rotY) {
    Vec3 point = getNullable(attachment, index, rotY);
    if (point == null)
      throw new IllegalStateException("Had no attachment point of type: " + String.valueOf(attachment) + " for index: " + index); 
    return point;
  }
  
  public Vec3 getAverage(EntityAttachment attachment) {
    List<Vec3> points = this.attachments.get(attachment);
    if (points == null || points.isEmpty())
      throw new IllegalStateException("No attachment points of type: PASSENGER"); 
    Vec3 sum = Vec3.ZERO;
    for (Vec3 point : points)
      sum = sum.add(point); 
    return sum.scale((double)(1.0F / (float)points.size()));
  }
  
  public Vec3 getClamped(EntityAttachment attachment, int index, float rotY) {
    List<Vec3> points = this.attachments.get(attachment);
    if (points.isEmpty())
      throw new IllegalStateException("Had no attachment points of type: " + String.valueOf(attachment)); 
    Vec3 point = points.get(Mth.clamp(index, 0, points.size() - 1));
    return transformPoint(point, rotY);
  }
  
  private static Vec3 transformPoint(Vec3 point, float rotY) {
    return point.yRot(-rotY * 0.017453292F);
  }
  
  public static class Builder {
    private final Map<EntityAttachment, List<Vec3>> attachments = new EnumMap<>(EntityAttachment.class);
    
    public Builder attach(EntityAttachment attachment, float x, float y, float z) {
      return attach(attachment, new Vec3((double)x, (double)y, (double)z));
    }
    
    public Builder attach(EntityAttachment attachment, Vec3 point) {
      this.attachments.computeIfAbsent(attachment, a -> new ArrayList(1)).add(point);
      return this;
    }
    
    public EntityAttachments build(float width, float height) {
      Map<EntityAttachment, List<Vec3>> attachments = Util.makeEnumMap(EntityAttachment.class, attachment -> {
            List<Vec3> points = this.attachments.get(attachment);
            return (points == null) ? attachment.createFallbackPoints(width, height) : List.<Vec3>copyOf(points);
          });
      return new EntityAttachments(attachments);
    }
  }
}
