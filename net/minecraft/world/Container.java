package net.minecraft.world;

import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.SlotProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

public interface Container extends Clearable, Iterable<ItemStack>, SlotProvider {
  public static final float DEFAULT_DISTANCE_BUFFER = 4.0F;
  
  default int getMaxStackSize() {
    return 99;
  }
  
  default int getMaxStackSize(ItemStack itemStack) {
    return Math.min(getMaxStackSize(), itemStack.getMaxStackSize());
  }
  
  default void startOpen(ContainerUser containerUser) {}
  
  default void stopOpen(ContainerUser containerUser) {}
  
  default List<ContainerUser> getEntitiesWithContainerOpen() {
    return List.of();
  }
  
  default boolean canPlaceItem(int slot, ItemStack itemStack) {
    return true;
  }
  
  default boolean canTakeItem(Container into, int slot, ItemStack itemStack) {
    return true;
  }
  
  default int countItem(Item item) {
    int count = 0;
    for (ItemStack slotItem : (Iterable<ItemStack>)this) {
      if (slotItem.getItem().equals(item))
        count += slotItem.getCount(); 
    } 
    return count;
  }
  
  default boolean hasAnyOf(Set<Item> item) {
    return hasAnyMatching(stack -> (!stack.isEmpty() && item.contains(stack.getItem())));
  }
  
  default boolean hasAnyMatching(Predicate<ItemStack> predicate) {
    for (ItemStack slotItem : (Iterable<ItemStack>)this) {
      if (predicate.test(slotItem))
        return true; 
    } 
    return false;
  }
  
  static boolean stillValidBlockEntity(BlockEntity blockEntity, Player player) {
    return stillValidBlockEntity(blockEntity, player, 4.0F);
  }
  
  static boolean stillValidBlockEntity(BlockEntity blockEntity, Player player, float distanceBuffer) {
    Level level = blockEntity.getLevel();
    BlockPos worldPosition = blockEntity.getBlockPos();
    if (level == null)
      return false; 
    if (level.getBlockEntity(worldPosition) != blockEntity)
      return false; 
    return player.isWithinBlockInteractionRange(worldPosition, (double)distanceBuffer);
  }
  
  default SlotAccess getSlot(final int slot) {
    if (slot < 0 || slot >= getContainerSize())
      return null; 
    return new SlotAccess() {
        public ItemStack get() {
          return Container.this.getItem(slot);
        }
        
        public boolean set(ItemStack itemStack) {
          Container.this.setItem(slot, itemStack);
          return true;
        }
      };
  }
  
  public static class ContainerIterator implements Iterator<ItemStack> {
    private final Container container;
    
    private int index;
    
    private final int size;
    
    public ContainerIterator(Container container) {
      this.container = container;
      this.size = container.getContainerSize();
    }
    
    public boolean hasNext() {
      return (this.index < this.size);
    }
    
    public ItemStack next() {
      if (!hasNext())
        throw new NoSuchElementException(); 
      return this.container.getItem(this.index++);
    }
  }
  
  default Iterator<ItemStack> iterator() {
    return new ContainerIterator(this);
  }
  
  int getContainerSize();
  
  boolean isEmpty();
  
  ItemStack getItem(int paramInt);
  
  ItemStack removeItem(int paramInt1, int paramInt2);
  
  ItemStack removeItemNoUpdate(int paramInt);
  
  void setItem(int paramInt, ItemStack paramItemStack);
  
  void setChanged();
  
  boolean stillValid(Player paramPlayer);
}
