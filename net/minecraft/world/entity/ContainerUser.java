package net.minecraft.world.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.ContainerOpenersCounter;

public interface ContainerUser {
  boolean hasContainerOpen(ContainerOpenersCounter paramContainerOpenersCounter, BlockPos paramBlockPos);
  
  double getContainerInteractionRange();
  
  default LivingEntity getLivingEntity() {
    ContainerUser containerUser = this;
    if (containerUser instanceof LivingEntity) {
      LivingEntity livingEntity = (LivingEntity)containerUser;
      return livingEntity;
    } 
    throw new IllegalStateException("A container user must be a LivingEntity");
  }
}
