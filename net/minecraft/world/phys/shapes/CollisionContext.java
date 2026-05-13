package net.minecraft.world.phys.shapes;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;

public interface CollisionContext {
  static CollisionContext empty() {
    return EntityCollisionContext.Empty.WITHOUT_FLUID_COLLISIONS;
  }
  
  static CollisionContext emptyWithFluidCollisions() {
    return EntityCollisionContext.Empty.WITH_FLUID_COLLISIONS;
  }
  
  static CollisionContext of(Entity entity) {
    assert false : "Decompilation failed at line #26 -> offsets [0, 86]";
    assert false : "Decompilation failed at line #27 -> offsets [36]";
    assert false : "Decompilation failed at line #28 -> offsets [41]";
    assert false : "Decompilation failed at line #29 -> offsets [51]";
    assert false : "Decompilation failed at line #31 -> offsets [63]";
    assert false : "Decompilation failed at line #33 -> offsets [76]";
  }
  
  static CollisionContext of(Entity entity, boolean alwaysCollideWithFluid) {
    return new EntityCollisionContext(entity, alwaysCollideWithFluid, false);
  }
  
  static CollisionContext positionContext(double y) {
    return new PositionCollisionContext(y);
  }
  
  static CollisionContext placementContext(Player player) {
    return new EntityCollisionContext(
        (player != null) ? player.isDescending() : false, true, 
        
        (player != null) ? player.getY() : -1.7976931348623157E308D, 
        (player != null) ? player.getMainHandItem() : ItemStack.EMPTY, false, player);
  }
  
  static CollisionContext withPosition(Entity entity, double position) {
    LivingEntity livingEntity = (LivingEntity)entity;
    return new EntityCollisionContext((entity != null) ? entity.isDescending() : false, true, (entity != null) ? position : -1.7976931348623157E308D, (entity instanceof LivingEntity) ? livingEntity.getMainHandItem() : ItemStack.EMPTY, false, entity);
  }
  
  boolean isDescending();
  
  boolean isAbove(VoxelShape paramVoxelShape, BlockPos paramBlockPos, boolean paramBoolean);
  
  boolean isHoldingItem(Item paramItem);
  
  boolean alwaysCollideWithFluid();
  
  boolean canStandOnFluid(FluidState paramFluidState1, FluidState paramFluidState2);
  
  VoxelShape getCollisionShape(BlockState paramBlockState, CollisionGetter paramCollisionGetter, BlockPos paramBlockPos);
  
  default boolean isPlacement() {
    return false;
  }
}
