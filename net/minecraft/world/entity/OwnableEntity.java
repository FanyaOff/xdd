package net.minecraft.world.entity;

import it.unimi.dsi.fastutil.objects.ObjectArraySet;
import net.minecraft.world.level.Level;

public interface OwnableEntity {
  EntityReference<LivingEntity> getOwnerReference();
  
  Level level();
  
  default LivingEntity getOwner() {
    return EntityReference.getLivingEntity(getOwnerReference(), level());
  }
  
  default LivingEntity getRootOwner() {
    ObjectArraySet<LivingEntity> objectArraySet = new ObjectArraySet();
    LivingEntity owner = getOwner();
    objectArraySet.add(this);
    while (owner instanceof OwnableEntity) {
      OwnableEntity ownableOwner = (OwnableEntity)owner;
      LivingEntity ownersOwner = ownableOwner.getOwner();
      if (objectArraySet.contains(ownersOwner))
        return null; 
      objectArraySet.add(owner);
      owner = ownableOwner.getOwner();
    } 
    return owner;
  }
}
