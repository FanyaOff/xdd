package net.minecraft.world.level.entity;

import net.minecraft.world.entity.Entity;

public interface EntityInLevelCallback {
  public static final EntityInLevelCallback NULL = new EntityInLevelCallback() {
      public void onMove() {}
      
      public void onRemove(Entity.RemovalReason reason) {}
    };
  
  void onMove();
  
  void onRemove(Entity.RemovalReason paramRemovalReason);
}
