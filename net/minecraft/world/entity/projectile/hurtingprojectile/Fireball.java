package net.minecraft.world.entity.projectile.hurtingprojectile;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public abstract class Fireball extends AbstractHurtingProjectile implements ItemSupplier {
  private static final float MIN_CAMERA_DISTANCE_SQUARED = 12.25F;
  
  private static final EntityDataAccessor<ItemStack> DATA_ITEM_STACK = SynchedEntityData.defineId(Fireball.class, EntityDataSerializers.ITEM_STACK);
  
  public Fireball(EntityType<? extends Fireball> type, Level level) {
    super((EntityType)type, level);
  }
  
  public Fireball(EntityType<? extends Fireball> type, double x, double y, double z, Vec3 direction, Level level) {
    super((EntityType)type, x, y, z, direction, level);
  }
  
  public Fireball(EntityType<? extends Fireball> type, LivingEntity mob, Vec3 direction, Level level) {
    super((EntityType)type, mob, direction, level);
  }
  
  public void setItem(ItemStack source) {
    if (source.isEmpty()) {
      getEntityData().set(DATA_ITEM_STACK, getDefaultItem());
    } else {
      getEntityData().set(DATA_ITEM_STACK, source.copyWithCount(1));
    } 
  }
  
  protected void playEntityOnFireExtinguishedSound() {}
  
  public ItemStack getItem() {
    return getEntityData().<ItemStack>get(DATA_ITEM_STACK);
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    entityData.define(DATA_ITEM_STACK, getDefaultItem());
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    output.store("Item", ItemStack.CODEC, getItem());
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    setItem(input.<ItemStack>read("Item", ItemStack.CODEC).orElse(getDefaultItem()));
  }
  
  private ItemStack getDefaultItem() {
    return new ItemStack(Items.FIRE_CHARGE);
  }
  
  public SlotAccess getSlot(int slot) {
    if (slot == 0)
      return SlotAccess.of(this::getItem, this::setItem); 
    return super.getSlot(slot);
  }
  
  public boolean shouldRenderAtSqrDistance(double distance) {
    if (this.tickCount < 2 && distance < 12.25D)
      return false; 
    return super.shouldRenderAtSqrDistance(distance);
  }
}
