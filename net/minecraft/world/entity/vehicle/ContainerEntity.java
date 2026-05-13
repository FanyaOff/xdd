package net.minecraft.world.entity.vehicle;

import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.NonNullList;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.monster.piglin.PiglinAi;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public interface ContainerEntity extends Container, MenuProvider {
  Vec3 position();
  
  AABB getBoundingBox();
  
  ResourceKey<LootTable> getContainerLootTable();
  
  void setContainerLootTable(ResourceKey<LootTable> paramResourceKey);
  
  long getContainerLootTableSeed();
  
  void setContainerLootTableSeed(long paramLong);
  
  NonNullList<ItemStack> getItemStacks();
  
  void clearItemStacks();
  
  Level level();
  
  boolean isRemoved();
  
  default boolean isEmpty() {
    return isChestVehicleEmpty();
  }
  
  default void addChestVehicleSaveData(ValueOutput output) {
    if (getContainerLootTable() != null) {
      output.putString("LootTable", getContainerLootTable().identifier().toString());
      if (getContainerLootTableSeed() != 0L)
        output.putLong("LootTableSeed", getContainerLootTableSeed()); 
    } else {
      ContainerHelper.saveAllItems(output, getItemStacks());
    } 
  }
  
  default void readChestVehicleSaveData(ValueInput input) {
    clearItemStacks();
    ResourceKey<LootTable> lootTable = input.<ResourceKey<LootTable>>read("LootTable", LootTable.KEY_CODEC).orElse(null);
    setContainerLootTable(lootTable);
    setContainerLootTableSeed(input.getLongOr("LootTableSeed", 0L));
    if (lootTable == null)
      ContainerHelper.loadAllItems(input, getItemStacks()); 
  }
  
  default void chestVehicleDestroyed(DamageSource source, ServerLevel level, Entity entity) {
    if (!level.getGameRules().get(GameRules.ENTITY_DROPS))
      return; 
    Containers.dropContents(level, entity, this);
    Entity directEntity = source.getDirectEntity();
    if (directEntity instanceof Player) {
      Player player = (Player)directEntity;
      PiglinAi.angerNearbyPiglins(level, player, true);
    } 
  }
  
  default InteractionResult interactWithContainerVehicle(Player player) {
    player.openMenu(this);
    return InteractionResult.SUCCESS;
  }
  
  default void unpackChestVehicleLootTable(Player player) {
    MinecraftServer server = level().getServer();
    if (getContainerLootTable() != null && server != null) {
      LootTable lootTable = server.reloadableRegistries().getLootTable(getContainerLootTable());
      if (player != null)
        CriteriaTriggers.GENERATE_LOOT.trigger((ServerPlayer)player, getContainerLootTable()); 
      setContainerLootTable(null);
      LootParams.Builder builder = new LootParams.Builder((ServerLevel)level())
        .withParameter(LootContextParams.ORIGIN, position());
      if (player != null)
        builder.withLuck(player.getLuck()).withParameter(LootContextParams.THIS_ENTITY, player); 
      lootTable.fill(this, builder.create(LootContextParamSets.CHEST), getContainerLootTableSeed());
    } 
  }
  
  default void clearChestVehicleContent() {
    unpackChestVehicleLootTable(null);
    getItemStacks().clear();
  }
  
  default boolean isChestVehicleEmpty() {
    for (ItemStack itemStack : getItemStacks()) {
      if (!itemStack.isEmpty())
        return false; 
    } 
    return true;
  }
  
  default ItemStack removeChestVehicleItemNoUpdate(int slot) {
    unpackChestVehicleLootTable(null);
    ItemStack itemStack = getItemStacks().get(slot);
    if (itemStack.isEmpty())
      return ItemStack.EMPTY; 
    getItemStacks().set(slot, ItemStack.EMPTY);
    return itemStack;
  }
  
  default ItemStack getChestVehicleItem(int slot) {
    unpackChestVehicleLootTable(null);
    return getItemStacks().get(slot);
  }
  
  default ItemStack removeChestVehicleItem(int slot, int count) {
    unpackChestVehicleLootTable(null);
    return ContainerHelper.removeItem(getItemStacks(), slot, count);
  }
  
  default void setChestVehicleItem(int slot, ItemStack itemStack) {
    unpackChestVehicleLootTable(null);
    getItemStacks().set(slot, itemStack);
    itemStack.limitSize(getMaxStackSize(itemStack));
  }
  
  default SlotAccess getChestVehicleSlot(final int slot) {
    if (slot >= 0 && slot < getContainerSize())
      return new SlotAccess() {
          public ItemStack get() {
            return ContainerEntity.this.getChestVehicleItem(slot);
          }
          
          public boolean set(ItemStack itemStack) {
            ContainerEntity.this.setChestVehicleItem(slot, itemStack);
            return true;
          }
        }; 
    return null;
  }
  
  default boolean isChestVehicleStillValid(Player player) {
    return (!isRemoved() && player.isWithinEntityInteractionRange(getBoundingBox(), 4.0D));
  }
}
