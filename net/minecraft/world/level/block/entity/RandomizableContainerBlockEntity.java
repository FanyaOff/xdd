package net.minecraft.world.level.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.SeededContainerLoot;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;

public abstract class RandomizableContainerBlockEntity extends BaseContainerBlockEntity implements RandomizableContainer {
  protected ResourceKey<LootTable> lootTable;
  
  protected long lootTableSeed = 0L;
  
  protected RandomizableContainerBlockEntity(BlockEntityType<?> type, BlockPos worldPosition, BlockState blockState) {
    super(type, worldPosition, blockState);
  }
  
  public ResourceKey<LootTable> getLootTable() {
    return this.lootTable;
  }
  
  public void setLootTable(ResourceKey<LootTable> lootTable) {
    this.lootTable = lootTable;
  }
  
  public long getLootTableSeed() {
    return this.lootTableSeed;
  }
  
  public void setLootTableSeed(long lootTableSeed) {
    this.lootTableSeed = lootTableSeed;
  }
  
  public boolean isEmpty() {
    unpackLootTable(null);
    return super.isEmpty();
  }
  
  public ItemStack getItem(int slot) {
    unpackLootTable(null);
    return super.getItem(slot);
  }
  
  public ItemStack removeItem(int slot, int count) {
    unpackLootTable(null);
    return super.removeItem(slot, count);
  }
  
  public ItemStack removeItemNoUpdate(int slot) {
    unpackLootTable(null);
    return super.removeItemNoUpdate(slot);
  }
  
  public void setItem(int slot, ItemStack itemStack) {
    unpackLootTable(null);
    super.setItem(slot, itemStack);
  }
  
  public boolean canOpen(Player player) {
    return ((this.lootTable == null || !player.isSpectator()) && super.canOpen(player));
  }
  
  public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
    if (canOpen(player)) {
      unpackLootTable(inventory.player);
      return createMenu(containerId, inventory);
    } 
    if (!player.isSpectator())
      BaseContainerBlockEntity.sendChestLockedNotifications(Vec3.atCenterOf(getBlockPos()), player, getDisplayName()); 
    return null;
  }
  
  protected void applyImplicitComponents(DataComponentGetter components) {
    super.applyImplicitComponents(components);
    SeededContainerLoot loot = components.<SeededContainerLoot>get(DataComponents.CONTAINER_LOOT);
    if (loot != null) {
      this.lootTable = loot.lootTable();
      this.lootTableSeed = loot.seed();
    } 
  }
  
  protected void collectImplicitComponents(DataComponentMap.Builder components) {
    super.collectImplicitComponents(components);
    if (this.lootTable != null)
      components.set(DataComponents.CONTAINER_LOOT, new SeededContainerLoot(this.lootTable, this.lootTableSeed)); 
  }
  
  public void removeComponentsFromTag(ValueOutput output) {
    super.removeComponentsFromTag(output);
    output.discard("LootTable");
    output.discard("LootTableSeed");
  }
}
