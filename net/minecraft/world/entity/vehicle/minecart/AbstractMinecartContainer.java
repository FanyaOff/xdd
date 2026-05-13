package net.minecraft.world.entity.vehicle.minecart;

import net.minecraft.core.NonNullList;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.ContainerEntity;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;

public abstract class AbstractMinecartContainer extends AbstractMinecart implements ContainerEntity {
  private NonNullList<ItemStack> itemStacks = NonNullList.withSize(36, ItemStack.EMPTY);
  
  private ResourceKey<LootTable> lootTable;
  
  private long lootTableSeed;
  
  protected AbstractMinecartContainer(EntityType<?> type, Level level) {
    super(type, level);
  }
  
  public void destroy(ServerLevel level, DamageSource source) {
    super.destroy(level, source);
    chestVehicleDestroyed(source, level, this);
  }
  
  public ItemStack getItem(int slot) {
    return getChestVehicleItem(slot);
  }
  
  public ItemStack removeItem(int slot, int count) {
    return removeChestVehicleItem(slot, count);
  }
  
  public ItemStack removeItemNoUpdate(int slot) {
    return removeChestVehicleItemNoUpdate(slot);
  }
  
  public void setItem(int slot, ItemStack itemStack) {
    setChestVehicleItem(slot, itemStack);
  }
  
  public SlotAccess getSlot(int slot) {
    return getChestVehicleSlot(slot);
  }
  
  public void setChanged() {}
  
  public boolean stillValid(Player player) {
    return isChestVehicleStillValid(player);
  }
  
  public void remove(Entity.RemovalReason reason) {
    if (!level().isClientSide() && reason.shouldDestroy())
      Containers.dropContents(level(), this, this); 
    super.remove(reason);
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    addChestVehicleSaveData(output);
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    readChestVehicleSaveData(input);
  }
  
  public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
    return interactWithContainerVehicle(player);
  }
  
  protected Vec3 applyNaturalSlowdown(Vec3 deltaMovement) {
    float keep = 0.98F;
    if (this.lootTable == null) {
      int emptiness = 15 - AbstractContainerMenu.getRedstoneSignalFromContainer(this);
      keep += (float)emptiness * 0.001F;
    } 
    if (isInWater())
      keep *= 0.95F; 
    return deltaMovement.multiply((double)keep, 0.0D, (double)keep);
  }
  
  public void clearContent() {
    clearChestVehicleContent();
  }
  
  public void setLootTable(ResourceKey<LootTable> lootTable, long seed) {
    this.lootTable = lootTable;
    this.lootTableSeed = seed;
  }
  
  public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
    if (this.lootTable == null || !player.isSpectator()) {
      unpackChestVehicleLootTable(inventory.player);
      return createMenu(containerId, inventory);
    } 
    return null;
  }
  
  protected abstract AbstractContainerMenu createMenu(int paramInt, Inventory paramInventory);
  
  public ResourceKey<LootTable> getContainerLootTable() {
    return this.lootTable;
  }
  
  public void setContainerLootTable(ResourceKey<LootTable> lootTable) {
    this.lootTable = lootTable;
  }
  
  public long getContainerLootTableSeed() {
    return this.lootTableSeed;
  }
  
  public void setContainerLootTableSeed(long lootTableSeed) {
    this.lootTableSeed = lootTableSeed;
  }
  
  public NonNullList<ItemStack> getItemStacks() {
    return this.itemStacks;
  }
  
  public void clearItemStacks() {
    this.itemStacks = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
  }
}
