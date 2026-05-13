package net.minecraft.world.entity.projectile.throwableitemprojectile;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public abstract class ThrowableItemProjectile extends ThrowableProjectile implements ItemSupplier {
  private static final EntityDataAccessor<ItemStack> DATA_ITEM_STACK = SynchedEntityData.defineId(ThrowableItemProjectile.class, EntityDataSerializers.ITEM_STACK);
  
  public ThrowableItemProjectile(EntityType<? extends ThrowableItemProjectile> type, Level level) {
    super((EntityType)type, level);
  }
  
  public ThrowableItemProjectile(EntityType<? extends ThrowableItemProjectile> type, double x, double y, double z, Level level, ItemStack itemStack) {
    super((EntityType)type, x, y, z, level);
    setItem(itemStack);
  }
  
  public ThrowableItemProjectile(EntityType<? extends ThrowableItemProjectile> type, LivingEntity owner, Level level, ItemStack itemStack) {
    this(type, owner.getX(), owner.getEyeY() - 0.10000000149011612D, owner.getZ(), level, itemStack);
    setOwner(owner);
  }
  
  public void setItem(ItemStack source) {
    getEntityData().set(DATA_ITEM_STACK, source.copyWithCount(1));
  }
  
  protected abstract Item getDefaultItem();
  
  public ItemStack getItem() {
    return getEntityData().<ItemStack>get(DATA_ITEM_STACK);
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    entityData.define(DATA_ITEM_STACK, new ItemStack(getDefaultItem()));
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    output.store("Item", ItemStack.CODEC, getItem());
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    setItem(input.<ItemStack>read("Item", ItemStack.CODEC).orElseGet(() -> new ItemStack(getDefaultItem())));
  }
}
