package net.minecraft.world.phys.shapes;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;

public class EntityCollisionContext implements CollisionContext {
  private final boolean descending;
  
  private final double entityBottom;
  
  private final boolean placement;
  
  private final ItemStack heldItem;
  
  private final boolean alwaysCollideWithFluid;
  
  private final Entity entity;
  
  protected EntityCollisionContext(boolean descending, boolean placement, double entityBottom, ItemStack heldItem, boolean alwaysCollideWithFluid, Entity entity) {
    this.descending = descending;
    this.placement = placement;
    this.entityBottom = entityBottom;
    this.heldItem = heldItem;
    this.alwaysCollideWithFluid = alwaysCollideWithFluid;
    this.entity = entity;
  }
  
  @Deprecated
  protected EntityCollisionContext(Entity entity, boolean alwaysCollideWithFluid, boolean placement) {
    this(
        entity.isDescending(), placement, 
        
        entity.getY(), 
        (entity instanceof LivingEntity) ? livingEntity.getMainHandItem() : ItemStack.EMPTY, alwaysCollideWithFluid, entity);
  }
  
  public boolean isHoldingItem(Item item) {
    return this.heldItem.is(item);
  }
  
  public boolean alwaysCollideWithFluid() {
    return this.alwaysCollideWithFluid;
  }
  
  public boolean canStandOnFluid(FluidState fluidStateAbove, FluidState fluid) {
    Entity entity = this.entity;
    if (entity instanceof LivingEntity) {
      LivingEntity livingEntity = (LivingEntity)entity;
      return (livingEntity.canStandOnFluid(fluid) && !fluidStateAbove.getType().isSame(fluid.getType()));
    } 
    return false;
  }
  
  public VoxelShape getCollisionShape(BlockState state, CollisionGetter collisionGetter, BlockPos pos) {
    return state.getCollisionShape(collisionGetter, pos, this);
  }
  
  public boolean isDescending() {
    return this.descending;
  }
  
  public boolean isAbove(VoxelShape shape, BlockPos pos, boolean defaultValue) {
    return (this.entityBottom > (double)pos.getY() + shape.max(Direction.Axis.Y) - 9.999999747378752E-6D);
  }
  
  public Entity getEntity() {
    return this.entity;
  }
  
  public boolean isPlacement() {
    return this.placement;
  }
  
  protected static class Empty extends EntityCollisionContext {
    protected static final CollisionContext WITHOUT_FLUID_COLLISIONS = new Empty(false);
    
    protected static final CollisionContext WITH_FLUID_COLLISIONS = new Empty(true);
    
    public Empty(boolean alwaysCollideWithFluid) {
      super(false, false, -1.7976931348623157E308D, ItemStack.EMPTY, alwaysCollideWithFluid, null);
    }
    
    public boolean isAbove(VoxelShape shape, BlockPos pos, boolean defaultValue) {
      return defaultValue;
    }
  }
}
