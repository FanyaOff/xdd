package net.minecraft.world.entity.vehicle.boat;

import java.util.function.Supplier;
import net.minecraft.core.NonNullList;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HasCustomInventoryScreen;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.monster.piglin.PiglinAi;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.ContainerEntity;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;

public abstract class AbstractChestBoat extends AbstractBoat implements HasCustomInventoryScreen, ContainerEntity {
  private static final int CONTAINER_SIZE = 27;
  
  private NonNullList<ItemStack> itemStacks = NonNullList.withSize(27, ItemStack.EMPTY);
  
  private ResourceKey<LootTable> lootTable;
  
  private long lootTableSeed;
  
  public AbstractChestBoat(EntityType<? extends AbstractChestBoat> type, Level level, Supplier<Item> dropItem) {
    super((EntityType)type, level, dropItem);
  }
  
  protected float getSinglePassengerXOffset() {
    return 0.15F;
  }
  
  protected int getMaxPassengers() {
    return 1;
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    addChestVehicleSaveData(output);
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    readChestVehicleSaveData(input);
  }
  
  public void destroy(ServerLevel level, DamageSource source) {
    destroy(level, getDropItem());
    chestVehicleDestroyed(source, level, this);
  }
  
  public void remove(Entity.RemovalReason reason) {
    if (!level().isClientSide() && reason.shouldDestroy())
      Containers.dropContents(level(), this, this); 
    super.remove(reason);
  }
  
  public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
    InteractionResult superInteraction = super.interact(player, hand, location);
    if (superInteraction != InteractionResult.PASS)
      return superInteraction; 
    if (!canAddPassenger(player) || player.isSecondaryUseActive()) {
      InteractionResult result = interactWithContainerVehicle(player);
      if (result.consumesAction()) {
        Level level = player.level();
        if (level instanceof ServerLevel) {
          ServerLevel serverLevel = (ServerLevel)level;
          gameEvent(GameEvent.CONTAINER_OPEN, player);
          PiglinAi.angerNearbyPiglins(serverLevel, player, true);
        } 
      } 
      return result;
    } 
    return InteractionResult.PASS;
  }
  
  public void openCustomInventoryScreen(Player player) {
    player.openMenu(this);
    Level level = player.level();
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      gameEvent(GameEvent.CONTAINER_OPEN, player);
      PiglinAi.angerNearbyPiglins(serverLevel, player, true);
    } 
  }
  
  public void clearContent() {
    clearChestVehicleContent();
  }
  
  public int getContainerSize() {
    return 27;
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
  
  public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
    if (this.lootTable == null || !player.isSpectator()) {
      unpackLootTable(inventory.player);
      return ChestMenu.threeRows(containerId, inventory, this);
    } 
    return null;
  }
  
  public void unpackLootTable(Player player) {
    unpackChestVehicleLootTable(player);
  }
  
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
  
  public void stopOpen(ContainerUser containerUser) {
    level().gameEvent(GameEvent.CONTAINER_CLOSE, position(), GameEvent.Context.of(containerUser.getLivingEntity()));
  }
}
