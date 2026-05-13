package net.minecraft.world.level.block.entity;

import java.util.List;
import java.util.function.BooleanSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.WorldlyContainerHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.HopperMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

public class HopperBlockEntity extends RandomizableContainerBlockEntity implements Hopper {
  public static final int MOVE_ITEM_SPEED = 8;
  
  public static final int HOPPER_CONTAINER_SIZE = 5;
  
  private static final int[][] CACHED_SLOTS = new int[54][];
  
  private static final int NO_COOLDOWN_TIME = -1;
  
  private static final Component DEFAULT_NAME = Component.translatable("container.hopper");
  
  private NonNullList<ItemStack> items = NonNullList.withSize(5, ItemStack.EMPTY);
  
  private int cooldownTime = -1;
  
  private long tickedGameTime;
  
  private Direction facing;
  
  public HopperBlockEntity(BlockPos worldPosition, BlockState blockState) {
    super(BlockEntityTypes.HOPPER, worldPosition, blockState);
    this.facing = (Direction)blockState.getValue(HopperBlock.FACING);
  }
  
  protected void loadAdditional(ValueInput input) {
    super.loadAdditional(input);
    this.items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
    if (!tryLoadLootTable(input))
      ContainerHelper.loadAllItems(input, this.items); 
    this.cooldownTime = input.getIntOr("TransferCooldown", -1);
  }
  
  protected void saveAdditional(ValueOutput output) {
    super.saveAdditional(output);
    if (!trySaveLootTable(output))
      ContainerHelper.saveAllItems(output, this.items); 
    output.putInt("TransferCooldown", this.cooldownTime);
  }
  
  public int getContainerSize() {
    return this.items.size();
  }
  
  public ItemStack removeItem(int slot, int count) {
    unpackLootTable(null);
    return ContainerHelper.removeItem(getItems(), slot, count);
  }
  
  public void setItem(int slot, ItemStack itemStack) {
    unpackLootTable(null);
    getItems().set(slot, itemStack);
    itemStack.limitSize(getMaxStackSize(itemStack));
  }
  
  public void setBlockState(BlockState blockState) {
    super.setBlockState(blockState);
    this.facing = (Direction)blockState.getValue(HopperBlock.FACING);
  }
  
  protected Component getDefaultName() {
    return DEFAULT_NAME;
  }
  
  public static void pushItemsTick(Level level, BlockPos pos, BlockState state, HopperBlockEntity entity) {
    entity.cooldownTime--;
    entity.tickedGameTime = level.getGameTime();
    if (!entity.isOnCooldown()) {
      entity.setCooldown(0);
      tryMoveItems(level, pos, state, entity, () -> suckInItems(level, entity));
    } 
  }
  
  private static boolean tryMoveItems(Level level, BlockPos pos, BlockState state, HopperBlockEntity entity, BooleanSupplier action) {
    if (level.isClientSide())
      return false; 
    if (!entity.isOnCooldown() && (Boolean)state.getValue(HopperBlock.ENABLED)) {
      boolean changed = false;
      if (!entity.isEmpty())
        changed = ejectItems(level, pos, entity); 
      if (!entity.inventoryFull())
        changed |= action.getAsBoolean(); 
      if (changed) {
        entity.setCooldown(8);
        setChanged(level, pos, state);
        return true;
      } 
    } 
    return false;
  }
  
  private boolean inventoryFull() {
    for (ItemStack itemStack : this.items) {
      if (itemStack.isEmpty() || itemStack.getCount() != itemStack.getMaxStackSize())
        return false; 
    } 
    return true;
  }
  
  private static boolean ejectItems(Level level, BlockPos blockPos, HopperBlockEntity self) {
    Container container = getAttachedContainer(level, blockPos, self);
    if (container == null)
      return false; 
    Direction direction = self.facing.getOpposite();
    if (isFullContainer(container, direction))
      return false; 
    for (int slot = 0; slot < self.getContainerSize(); slot++) {
      ItemStack itemStack = self.getItem(slot);
      if (!itemStack.isEmpty()) {
        int originalCount = itemStack.getCount();
        ItemStack result = addItem(self, container, self.removeItem(slot, 1), direction);
        if (result.isEmpty()) {
          container.setChanged();
          return true;
        } 
        itemStack.setCount(originalCount);
        if (originalCount == 1)
          self.setItem(slot, itemStack); 
      } 
    } 
    return false;
  }
  
  private static int[] getSlots(Container container, Direction direction) {
    if (container instanceof WorldlyContainer) {
      WorldlyContainer worldlyContainer = (WorldlyContainer)container;
      return worldlyContainer.getSlotsForFace(direction);
    } 
    int containerSize = container.getContainerSize();
    if (containerSize < CACHED_SLOTS.length) {
      int[] cachedSlots = CACHED_SLOTS[containerSize];
      if (cachedSlots != null)
        return cachedSlots; 
      int[] slots = createFlatSlots(containerSize);
      CACHED_SLOTS[containerSize] = slots;
      return slots;
    } 
    return createFlatSlots(containerSize);
  }
  
  private static int[] createFlatSlots(int containerSize) {
    int[] slots = new int[containerSize];
    for (int i = 0; i < slots.length; i++)
      slots[i] = i; 
    return slots;
  }
  
  private static boolean isFullContainer(Container container, Direction direction) {
    int[] slots = getSlots(container, direction);
    for (int slot : slots) {
      ItemStack itemStack = container.getItem(slot);
      if (itemStack.getCount() < itemStack.getMaxStackSize())
        return false; 
    } 
    return true;
  }
  
  public static boolean suckInItems(Level level, Hopper hopper) {
    BlockPos blockPos = BlockPos.containing(hopper.getLevelX(), hopper.getLevelY() + 1.0D, hopper.getLevelZ());
    BlockState blockState = level.getBlockState(blockPos);
    Container container = getSourceContainer(level, hopper, blockPos, blockState);
    if (container != null) {
      Direction direction = Direction.DOWN;
      for (int slot : getSlots(container, direction)) {
        if (tryTakeInItemFromSlot(hopper, container, slot, direction))
          return true; 
      } 
      return false;
    } 
    boolean isBlocked = (hopper.isGridAligned() && blockState.isCollisionShapeFullBlock(level, blockPos) && !blockState.is(BlockTags.DOES_NOT_BLOCK_HOPPERS));
    if (!isBlocked)
      for (ItemEntity entity : getItemsAtAndAbove(level, hopper)) {
        if (addItem(hopper, entity))
          return true; 
      }  
    return false;
  }
  
  private static boolean tryTakeInItemFromSlot(Hopper hopper, Container container, int slot, Direction direction) {
    ItemStack itemStack = container.getItem(slot);
    if (!itemStack.isEmpty() && canTakeItemFromContainer(hopper, container, itemStack, slot, direction)) {
      int originalCount = itemStack.getCount();
      ItemStack result = addItem(container, hopper, container.removeItem(slot, 1), null);
      if (result.isEmpty()) {
        container.setChanged();
        return true;
      } 
      itemStack.setCount(originalCount);
      if (originalCount == 1)
        container.setItem(slot, itemStack); 
    } 
    return false;
  }
  
  public static boolean addItem(Container container, ItemEntity entity) {
    boolean changed = false;
    ItemStack copy = entity.getItem().copy();
    ItemStack result = addItem(null, container, copy, null);
    if (result.isEmpty()) {
      changed = true;
      entity.setItem(ItemStack.EMPTY);
      entity.discard();
    } else {
      entity.setItem(result);
    } 
    return changed;
  }
  
  public static ItemStack addItem(Container from, Container container, ItemStack itemStack, Direction direction) {
    if (container instanceof WorldlyContainer) {
      WorldlyContainer worldly = (WorldlyContainer)container;
      if (direction != null) {
        int[] slots = worldly.getSlotsForFace(direction);
        for (int j = 0; j < slots.length && !itemStack.isEmpty(); j++)
          itemStack = tryMoveInItem(from, container, itemStack, slots[j], direction); 
        return itemStack;
      } 
    } 
    int size = container.getContainerSize();
    for (int i = 0; i < size && !itemStack.isEmpty(); i++)
      itemStack = tryMoveInItem(from, container, itemStack, i, direction); 
    return itemStack;
  }
  
  private static boolean canPlaceItemInContainer(Container container, ItemStack itemStack, int slot, Direction direction) {
    if (!container.canPlaceItem(slot, itemStack))
      return false; 
    if (container instanceof WorldlyContainer) {
      WorldlyContainer worldly = (WorldlyContainer)container;
      return worldly.canPlaceItemThroughFace(slot, itemStack, direction);
    } 
  }
  
  private static boolean canTakeItemFromContainer(Container into, Container from, ItemStack itemStack, int slot, Direction direction) {
    if (!from.canTakeItem(into, slot, itemStack))
      return false; 
    if (from instanceof WorldlyContainer) {
      WorldlyContainer worldly = (WorldlyContainer)from;
      return worldly.canTakeItemThroughFace(slot, itemStack, direction);
    } 
  }
  
  private static ItemStack tryMoveInItem(Container from, Container container, ItemStack itemStack, int slot, Direction direction) {
    ItemStack current = container.getItem(slot);
    if (canPlaceItemInContainer(container, itemStack, slot, direction)) {
      boolean success = false;
      boolean wasEmpty = container.isEmpty();
      if (current.isEmpty()) {
        container.setItem(slot, itemStack);
        itemStack = ItemStack.EMPTY;
        success = true;
      } else if (canMergeItems(current, itemStack)) {
        int space = itemStack.getMaxStackSize() - current.getCount();
        int count = Math.min(itemStack.getCount(), space);
        itemStack.shrink(count);
        current.grow(count);
        success = (count > 0);
      } 
      if (success) {
        if (wasEmpty && container instanceof HopperBlockEntity) {
          HopperBlockEntity hopperBlockEntity = (HopperBlockEntity)container;
          if (!hopperBlockEntity.isOnCustomCooldown()) {
            int skipTickCount = 0;
            if (from instanceof HopperBlockEntity) {
              HopperBlockEntity fromHopper = (HopperBlockEntity)from;
              if (hopperBlockEntity.tickedGameTime >= fromHopper.tickedGameTime)
                skipTickCount = 1; 
            } 
            hopperBlockEntity.setCooldown(8 - skipTickCount);
          } 
        } 
        container.setChanged();
      } 
    } 
    return itemStack;
  }
  
  private static Container getAttachedContainer(Level level, BlockPos blockPos, HopperBlockEntity self) {
    return getContainerAt(level, blockPos.relative(self.facing));
  }
  
  private static Container getSourceContainer(Level level, Hopper hopper, BlockPos pos, BlockState state) {
    return getContainerAt(level, pos, state, hopper.getLevelX(), hopper.getLevelY() + 1.0D, hopper.getLevelZ());
  }
  
  public static List<ItemEntity> getItemsAtAndAbove(Level level, Hopper hopper) {
    AABB aabb = hopper.getSuckAabb().move(hopper.getLevelX() - 0.5D, hopper.getLevelY() - 0.5D, hopper.getLevelZ() - 0.5D);
    return (List)level.getEntitiesOfClass((Class)ItemEntity.class, aabb, EntitySelector.ENTITY_STILL_ALIVE);
  }
  
  public static Container getContainerAt(Level level, BlockPos pos) {
    return getContainerAt(level, pos, level.getBlockState(pos), (double)pos.getX() + 0.5D, (double)pos.getY() + 0.5D, (double)pos.getZ() + 0.5D);
  }
  
  private static Container getContainerAt(Level level, BlockPos pos, BlockState state, double x, double y, double z) {
    Container result = getBlockContainer(level, pos, state);
    if (result == null)
      result = getEntityContainer(level, x, y, z); 
    return result;
  }
  
  private static Container getBlockContainer(Level level, BlockPos pos, BlockState state) {
    Block block = state.getBlock();
    if (block instanceof WorldlyContainerHolder) {
      WorldlyContainerHolder worldlyContainerHolder = (WorldlyContainerHolder)block;
      return worldlyContainerHolder.getContainer(state, level, pos);
    } 
    if (state.hasBlockEntity()) {
      BlockEntity entity = level.getBlockEntity(pos);
      if (entity instanceof Container) {
        Container container = (Container)entity;
        if (container instanceof ChestBlockEntity && 
          block instanceof ChestBlock) {
          ChestBlock chestBlock = (ChestBlock)block;
          container = ChestBlock.getContainer(chestBlock, state, level, pos, true);
        } 
        return container;
      } 
    } 
    return null;
  }
  
  private static Container getEntityContainer(Level level, double x, double y, double z) {
    List<Entity> entities = level.getEntities((Entity)null, new AABB(x - 0.5D, y - 0.5D, z - 0.5D, x + 0.5D, y + 0.5D, z + 0.5D), EntitySelector.CONTAINER_ENTITY_SELECTOR);
    if (!entities.isEmpty())
      return (Container)entities.get(level.getRandom().nextInt(entities.size())); 
    return null;
  }
  
  private static boolean canMergeItems(ItemStack a, ItemStack b) {
    return (a.getCount() <= a.getMaxStackSize() && ItemStack.isSameItemSameComponents(a, b));
  }
  
  public double getLevelX() {
    return (double)this.worldPosition.getX() + 0.5D;
  }
  
  public double getLevelY() {
    return (double)this.worldPosition.getY() + 0.5D;
  }
  
  public double getLevelZ() {
    return (double)this.worldPosition.getZ() + 0.5D;
  }
  
  public boolean isGridAligned() {
    return true;
  }
  
  private void setCooldown(int time) {
    this.cooldownTime = time;
  }
  
  private boolean isOnCooldown() {
    return (this.cooldownTime > 0);
  }
  
  private boolean isOnCustomCooldown() {
    return (this.cooldownTime > 8);
  }
  
  protected NonNullList<ItemStack> getItems() {
    return this.items;
  }
  
  protected void setItems(NonNullList<ItemStack> items) {
    this.items = items;
  }
  
  public static void entityInside(Level level, BlockPos pos, BlockState blockState, Entity entity, HopperBlockEntity hopper) {
    if (entity instanceof ItemEntity) {
      ItemEntity itemEntity = (ItemEntity)entity;
      if (!itemEntity.getItem().isEmpty() && 
        entity.getBoundingBox().move((double)-pos.getX(), (double)-pos.getY(), (double)-pos.getZ()).intersects(hopper.getSuckAabb()))
        tryMoveItems(level, pos, blockState, hopper, () -> addItem(hopper, itemEntity)); 
    } 
  }
  
  protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
    return new HopperMenu(containerId, inventory, this);
  }
}
