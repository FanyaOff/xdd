package net.minecraft.world.inventory;

import com.google.common.base.Supplier;
import com.google.common.base.Suppliers;
import com.google.common.collect.HashBasedTable;
import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import com.mojang.logging.LogUtils;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import net.minecraft.CrashReport;
import net.minecraft.CrashReportCategory;
import net.minecraft.CrashReportDetail;
import net.minecraft.ReportedException;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.HashedStack;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.item.BundleItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.slf4j.Logger;

public abstract class AbstractContainerMenu {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  public static final int SLOT_CLICKED_OUTSIDE = -999;
  
  public static final int QUICKCRAFT_TYPE_CHARITABLE = 0;
  
  public static final int QUICKCRAFT_TYPE_GREEDY = 1;
  
  public static final int QUICKCRAFT_TYPE_CLONE = 2;
  
  public static final int QUICKCRAFT_HEADER_START = 0;
  
  public static final int QUICKCRAFT_HEADER_CONTINUE = 1;
  
  public static final int QUICKCRAFT_HEADER_END = 2;
  
  public static final int CARRIED_SLOT_SIZE = 2147483647;
  
  public static final int SLOTS_PER_ROW = 9;
  
  public static final int SLOT_SIZE = 18;
  
  private final NonNullList<ItemStack> lastSlots = NonNullList.create();
  
  public final NonNullList<Slot> slots = NonNullList.create();
  
  private final List<DataSlot> dataSlots = Lists.newArrayList();
  
  private ItemStack carried = ItemStack.EMPTY;
  
  private final NonNullList<RemoteSlot> remoteSlots = NonNullList.create();
  
  private final IntList remoteDataSlots = new IntArrayList();
  
  private RemoteSlot remoteCarried = RemoteSlot.PLACEHOLDER;
  
  private int stateId;
  
  private final MenuType<?> menuType;
  
  public final int containerId;
  
  private int quickcraftType = -1;
  
  private int quickcraftStatus;
  
  private final Set<Slot> quickcraftSlots = Sets.newHashSet();
  
  private final List<ContainerListener> containerListeners = Lists.newArrayList();
  
  private ContainerSynchronizer synchronizer;
  
  private boolean suppressRemoteUpdates;
  
  protected AbstractContainerMenu(MenuType<?> menuType, int containerId) {
    this.menuType = menuType;
    this.containerId = containerId;
  }
  
  protected void addInventoryHotbarSlots(Container inventory, int left, int top) {
    for (int x = 0; x < 9; x++)
      addSlot(new Slot(inventory, x, left + x * 18, top)); 
  }
  
  protected void addInventoryExtendedSlots(Container inventory, int left, int top) {
    for (int y = 0; y < 3; y++) {
      for (int x = 0; x < 9; x++)
        addSlot(new Slot(inventory, x + (y + 1) * 9, left + x * 18, top + y * 18)); 
    } 
  }
  
  protected void addStandardInventorySlots(Container container, int left, int top) {
    addInventoryExtendedSlots(container, left, top);
    int hotbarSeparator = 4;
    int topToHotbar = 58;
    addInventoryHotbarSlots(container, left, top + 58);
  }
  
  protected static boolean stillValid(ContainerLevelAccess access, Player player, Block block) {
    return access.evaluate((level, pos) -> {
          if (!level.getBlockState(pos).is(block))
            return false; 
          return player.isWithinBlockInteractionRange(pos, 4.0D);
        }, Boolean.valueOf(true));
  }
  
  public MenuType<?> getType() {
    if (this.menuType == null)
      throw new UnsupportedOperationException("Unable to construct this menu by type"); 
    return this.menuType;
  }
  
  protected static void checkContainerSize(Container container, int expected) {
    int actual = container.getContainerSize();
    if (actual < expected)
      throw new IllegalArgumentException("Container size " + actual + " is smaller than expected " + expected); 
  }
  
  protected static void checkContainerDataCount(ContainerData data, int expected) {
    int actual = data.getCount();
    if (actual < expected)
      throw new IllegalArgumentException("Container data count " + actual + " is smaller than expected " + expected); 
  }
  
  public boolean isValidSlotIndex(int slotIndex) {
    return (slotIndex == -1 || slotIndex == -999 || slotIndex < this.slots.size());
  }
  
  protected Slot addSlot(Slot slot) {
    slot.index = this.slots.size();
    this.slots.add(slot);
    this.lastSlots.add(ItemStack.EMPTY);
    this.remoteSlots.add((this.synchronizer != null) ? this.synchronizer.createSlot() : RemoteSlot.PLACEHOLDER);
    return slot;
  }
  
  protected DataSlot addDataSlot(DataSlot dataSlot) {
    this.dataSlots.add(dataSlot);
    this.remoteDataSlots.add(0);
    return dataSlot;
  }
  
  protected void addDataSlots(ContainerData container) {
    for (int i = 0; i < container.getCount(); i++)
      addDataSlot(DataSlot.forContainer(container, i)); 
  }
  
  public void addSlotListener(ContainerListener listener) {
    if (this.containerListeners.contains(listener))
      return; 
    this.containerListeners.add(listener);
    broadcastChanges();
  }
  
  public void setSynchronizer(ContainerSynchronizer synchronizer) {
    this.synchronizer = synchronizer;
    this.remoteCarried = synchronizer.createSlot();
    this.remoteSlots.replaceAll(ignored -> synchronizer.createSlot());
    sendAllDataToRemote();
  }
  
  public void sendAllDataToRemote() {
    List<ItemStack> itemsToSend = new ArrayList<>(this.slots.size());
    for (int i = 0, slotsSize = this.slots.size(); i < slotsSize; i++) {
      ItemStack slotContents = this.slots.get(i).getItem();
      itemsToSend.add(slotContents.copy());
      this.remoteSlots.get(i).force(slotContents);
    } 
    ItemStack carried = getCarried();
    this.remoteCarried.force(carried);
    for (int j = 0, k = this.dataSlots.size(); j < k; j++)
      this.remoteDataSlots.set(j, this.dataSlots.get(j).get()); 
    if (this.synchronizer != null)
      this.synchronizer.sendInitialData(this, itemsToSend, carried.copy(), this.remoteDataSlots.toIntArray()); 
  }
  
  public void removeSlotListener(ContainerListener listener) {
    this.containerListeners.remove(listener);
  }
  
  public NonNullList<ItemStack> getItems() {
    NonNullList<ItemStack> itemStacks = NonNullList.create();
    for (Slot slot : this.slots)
      itemStacks.add(slot.getItem()); 
    return itemStacks;
  }
  
  public void broadcastChanges() {
    for (int j = 0; j < this.slots.size(); j++) {
      ItemStack current = this.slots.get(j).getItem();
      Objects.requireNonNull(current);
      Supplier supplier = Suppliers.memoize(current::copy);
      triggerSlotListeners(j, current, (java.util.function.Supplier<ItemStack>)supplier);
      synchronizeSlotToRemote(j, current, (java.util.function.Supplier<ItemStack>)supplier);
    } 
    synchronizeCarriedToRemote();
    for (int i = 0; i < this.dataSlots.size(); i++) {
      DataSlot current = this.dataSlots.get(i);
      int currentValue = current.get();
      if (current.checkAndClearUpdateFlag())
        updateDataSlotListeners(i, currentValue); 
      synchronizeDataSlotToRemote(i, currentValue);
    } 
  }
  
  public void broadcastFullState() {
    for (int j = 0; j < this.slots.size(); j++) {
      ItemStack current = this.slots.get(j).getItem();
      Objects.requireNonNull(current);
      triggerSlotListeners(j, current, current::copy);
    } 
    for (int i = 0; i < this.dataSlots.size(); i++) {
      DataSlot current = this.dataSlots.get(i);
      if (current.checkAndClearUpdateFlag())
        updateDataSlotListeners(i, current.get()); 
    } 
    sendAllDataToRemote();
  }
  
  private void updateDataSlotListeners(int id, int currentValue) {
    for (ContainerListener containerListener : this.containerListeners)
      containerListener.dataChanged(this, id, currentValue); 
  }
  
  private void triggerSlotListeners(int i, ItemStack current, java.util.function.Supplier<ItemStack> currentCopy) {
    ItemStack localExpected = this.lastSlots.get(i);
    if (!ItemStack.matches(localExpected, current)) {
      ItemStack newItem = currentCopy.get();
      this.lastSlots.set(i, newItem);
      for (ContainerListener containerListener : this.containerListeners)
        containerListener.slotChanged(this, i, newItem); 
    } 
  }
  
  private void synchronizeSlotToRemote(int i, ItemStack current, java.util.function.Supplier<ItemStack> currentCopy) {
    if (this.suppressRemoteUpdates)
      return; 
    RemoteSlot remoteExpected = this.remoteSlots.get(i);
    if (!remoteExpected.matches(current)) {
      remoteExpected.force(current);
      if (this.synchronizer != null)
        this.synchronizer.sendSlotChange(this, i, currentCopy.get()); 
    } 
  }
  
  private void synchronizeDataSlotToRemote(int i, int current) {
    if (this.suppressRemoteUpdates)
      return; 
    int remoteExpected = this.remoteDataSlots.getInt(i);
    if (remoteExpected != current) {
      this.remoteDataSlots.set(i, current);
      if (this.synchronizer != null)
        this.synchronizer.sendDataChange(this, i, current); 
    } 
  }
  
  private void synchronizeCarriedToRemote() {
    if (this.suppressRemoteUpdates)
      return; 
    ItemStack carriedItem = getCarried();
    if (!this.remoteCarried.matches(carriedItem)) {
      this.remoteCarried.force(carriedItem);
      if (this.synchronizer != null)
        this.synchronizer.sendCarriedChange(this, carriedItem.copy()); 
    } 
  }
  
  public void setRemoteSlot(int slot, ItemStack itemStack) {
    this.remoteSlots.get(slot).force(itemStack);
  }
  
  public void setRemoteSlotUnsafe(int slot, HashedStack itemStack) {
    if (slot < 0 || slot >= this.remoteSlots.size()) {
      LOGGER.debug("Incorrect slot index: {} available slots: {}", Integer.valueOf(slot), Integer.valueOf(this.remoteSlots.size()));
      return;
    } 
    this.remoteSlots.get(slot).receive(itemStack);
  }
  
  public void setRemoteCarried(HashedStack carriedItem) {
    this.remoteCarried.receive(carriedItem);
  }
  
  public boolean clickMenuButton(Player player, int buttonId) {
    return false;
  }
  
  public Slot getSlot(int index) {
    return this.slots.get(index);
  }
  
  public void setSelectedBundleItemIndex(int slotIndex, int selectedItemIndex) {
    if (slotIndex >= 0 && slotIndex < this.slots.size()) {
      ItemStack itemStack = this.slots.get(slotIndex).getItem();
      BundleItem.toggleSelectedItem(itemStack, selectedItemIndex);
    } 
  }
  
  public void clicked(int slotIndex, int buttonNum, ContainerInput containerInput, Player player) {
    try {
      doClick(slotIndex, buttonNum, containerInput, player);
    } catch (Exception e) {
      CrashReport report = CrashReport.forThrowable(e, "Container click");
      CrashReportCategory category = report.addCategory("Click info");
      category.setDetail("Menu Type", (CrashReportDetail<String>)(() -> (this.menuType != null) ? BuiltInRegistries.MENU.getKey(this.menuType).toString() : "<no type>"));
      category.setDetail("Menu Class", (CrashReportDetail<String>)(() -> getClass().getCanonicalName()));
      category.setDetail("Slot Count", Integer.valueOf(this.slots.size()));
      category.setDetail("Slot", Integer.valueOf(slotIndex));
      category.setDetail("Button", Integer.valueOf(buttonNum));
      category.setDetail("Type", containerInput);
      throw new ReportedException(report);
    } 
  }
  
  private void doClick(int slotIndex, int buttonNum, ContainerInput containerInput, Player player) {
    Inventory inventory = player.getInventory();
    if (containerInput == ContainerInput.QUICK_CRAFT) {
      int expectedStatus = this.quickcraftStatus;
      this.quickcraftStatus = getQuickcraftHeader(buttonNum);
      if ((expectedStatus != 1 || this.quickcraftStatus != 2) && expectedStatus != this.quickcraftStatus) {
        resetQuickCraft();
      } else if (getCarried().isEmpty()) {
        resetQuickCraft();
      } else if (this.quickcraftStatus == 0) {
        this.quickcraftType = getQuickcraftType(buttonNum);
        if (isValidQuickcraftType(this.quickcraftType, player)) {
          this.quickcraftStatus = 1;
          this.quickcraftSlots.clear();
        } else {
          resetQuickCraft();
        } 
      } else if (this.quickcraftStatus == 1) {
        Slot slot = this.slots.get(slotIndex);
        ItemStack carriedItemStack = getCarried();
        if (canItemQuickReplace(slot, carriedItemStack, true) && slot.mayPlace(carriedItemStack) && (this.quickcraftType == 2 || carriedItemStack.getCount() > this.quickcraftSlots.size()) && canDragTo(slot))
          this.quickcraftSlots.add(slot); 
      } else if (this.quickcraftStatus == 2) {
        if (!this.quickcraftSlots.isEmpty()) {
          if (this.quickcraftSlots.size() == 1) {
            int slot = ((Slot)this.quickcraftSlots.iterator().next()).index;
            resetQuickCraft();
            doClick(slot, this.quickcraftType, ContainerInput.PICKUP, player);
            return;
          } 
          ItemStack source = getCarried().copy();
          if (source.isEmpty()) {
            resetQuickCraft();
            return;
          } 
          int remaining = getCarried().getCount();
          for (Slot slot : this.quickcraftSlots) {
            ItemStack carriedItemStack = getCarried();
            if (slot != null && canItemQuickReplace(slot, carriedItemStack, true) && slot.mayPlace(carriedItemStack) && (this.quickcraftType == 2 || carriedItemStack.getCount() >= this.quickcraftSlots.size()) && canDragTo(slot)) {
              int carry = slot.hasItem() ? slot.getItem().getCount() : 0;
              int maxSize = Math.min(source.getMaxStackSize(), slot.getMaxStackSize(source));
              int newCount = Math.min(getQuickCraftPlaceCount(this.quickcraftSlots.size(), this.quickcraftType, source) + carry, maxSize);
              remaining -= newCount - carry;
              slot.setByPlayer(source.copyWithCount(newCount));
            } 
          } 
          source.setCount(remaining);
          setCarried(source);
        } 
        resetQuickCraft();
      } else {
        resetQuickCraft();
      } 
    } else if (this.quickcraftStatus != 0) {
      resetQuickCraft();
    } else if ((containerInput == ContainerInput.PICKUP || containerInput == ContainerInput.QUICK_MOVE) && (buttonNum == 0 || buttonNum == 1)) {
      ClickAction clickAction = (buttonNum == 0) ? ClickAction.PRIMARY : ClickAction.SECONDARY;
      if (slotIndex == -999) {
        if (!getCarried().isEmpty())
          if (clickAction == ClickAction.PRIMARY) {
            player.drop(getCarried(), true);
            setCarried(ItemStack.EMPTY);
          } else {
            player.drop(getCarried().split(1), true);
          }  
      } else if (containerInput == ContainerInput.QUICK_MOVE) {
        if (slotIndex < 0)
          return; 
        Slot slot = this.slots.get(slotIndex);
        if (!slot.mayPickup(player))
          return; 
        ItemStack clicked = quickMoveStack(player, slotIndex);
        while (!clicked.isEmpty() && ItemStack.isSameItem(slot.getItem(), clicked))
          clicked = quickMoveStack(player, slotIndex); 
      } else {
        if (slotIndex < 0)
          return; 
        Slot slot = this.slots.get(slotIndex);
        ItemStack clicked = slot.getItem();
        ItemStack carried = getCarried();
        player.updateTutorialInventoryAction(carried, slot.getItem(), clickAction);
        if (!tryItemClickBehaviourOverride(player, clickAction, slot, clicked, carried))
          if (clicked.isEmpty()) {
            if (!carried.isEmpty()) {
              int amount = (clickAction == ClickAction.PRIMARY) ? carried.getCount() : 1;
              setCarried(slot.safeInsert(carried, amount));
            } 
          } else if (slot.mayPickup(player)) {
            if (carried.isEmpty()) {
              int amount = (clickAction == ClickAction.PRIMARY) ? clicked.getCount() : ((clicked.getCount() + 1) / 2);
              Optional<ItemStack> newCarried = slot.tryRemove(amount, Integer.MAX_VALUE, player);
              newCarried.ifPresent(itemsTaken -> {
                    setCarried(itemsTaken);
                    slot.onTake(player, itemsTaken);
                  });
            } else if (slot.mayPlace(carried)) {
              if (ItemStack.isSameItemSameComponents(clicked, carried)) {
                int amount = (clickAction == ClickAction.PRIMARY) ? carried.getCount() : 1;
                setCarried(slot.safeInsert(carried, amount));
              } else if (carried.getCount() <= slot.getMaxStackSize(carried)) {
                setCarried(clicked);
                slot.setByPlayer(carried);
              } 
            } else if (ItemStack.isSameItemSameComponents(clicked, carried)) {
              Optional<ItemStack> newCarried = slot.tryRemove(clicked.getCount(), carried.getMaxStackSize() - carried.getCount(), player);
              newCarried.ifPresent(itemsTaken -> {
                    carried.grow(itemsTaken.getCount());
                    slot.onTake(player, itemsTaken);
                  });
            } 
          }  
        slot.setChanged();
      } 
    } else if (containerInput == ContainerInput.SWAP && ((buttonNum >= 0 && buttonNum < 9) || buttonNum == 40)) {
      ItemStack source = inventory.getItem(buttonNum);
      Slot target = this.slots.get(slotIndex);
      ItemStack targetItemStack = target.getItem();
      if (!source.isEmpty() || !targetItemStack.isEmpty())
        if (source.isEmpty()) {
          if (target.mayPickup(player)) {
            inventory.setItem(buttonNum, targetItemStack);
            target.onSwapCraft(targetItemStack.getCount());
            target.setByPlayer(ItemStack.EMPTY);
            target.onTake(player, targetItemStack);
          } 
        } else if (targetItemStack.isEmpty()) {
          if (target.mayPlace(source)) {
            int maxStackSize = target.getMaxStackSize(source);
            if (source.getCount() > maxStackSize) {
              target.setByPlayer(source.split(maxStackSize));
            } else {
              inventory.setItem(buttonNum, ItemStack.EMPTY);
              target.setByPlayer(source);
            } 
          } 
        } else if (target.mayPickup(player) && target.mayPlace(source)) {
          int maxStackSize = target.getMaxStackSize(source);
          if (source.getCount() > maxStackSize) {
            target.setByPlayer(source.split(maxStackSize));
            target.onTake(player, targetItemStack);
            if (!inventory.add(targetItemStack))
              player.drop(targetItemStack, true); 
          } else {
            inventory.setItem(buttonNum, targetItemStack);
            target.setByPlayer(source);
            target.onTake(player, targetItemStack);
          } 
        }  
    } else if (containerInput == ContainerInput.CLONE && player.hasInfiniteMaterials() && getCarried().isEmpty() && slotIndex >= 0) {
      Slot slot = this.slots.get(slotIndex);
      if (slot.hasItem()) {
        ItemStack item = slot.getItem();
        setCarried(item.copyWithCount(item.getMaxStackSize()));
      } 
    } else if (containerInput == ContainerInput.THROW && getCarried().isEmpty() && slotIndex >= 0) {
      Slot slot = this.slots.get(slotIndex);
      int amount = (buttonNum == 0) ? 1 : slot.getItem().getCount();
      if (!player.canDropItems())
        return; 
      ItemStack itemStack = slot.safeTake(amount, Integer.MAX_VALUE, player);
      player.drop(itemStack, true);
      player.handleCreativeModeItemDrop(itemStack);
      if (buttonNum == 1)
        while (!itemStack.isEmpty() && ItemStack.isSameItem(slot.getItem(), itemStack)) {
          if (!player.canDropItems())
            return; 
          itemStack = slot.safeTake(amount, Integer.MAX_VALUE, player);
          player.drop(itemStack, true);
          player.handleCreativeModeItemDrop(itemStack);
        }  
    } else if (containerInput == ContainerInput.PICKUP_ALL && slotIndex >= 0) {
      Slot slot = this.slots.get(slotIndex);
      ItemStack carried = getCarried();
      if (!carried.isEmpty() && (!slot.hasItem() || !slot.mayPickup(player))) {
        int start = (buttonNum == 0) ? 0 : (this.slots.size() - 1);
        int step = (buttonNum == 0) ? 1 : -1;
        for (int pass = 0; pass < 2; pass++) {
          for (int i = start; i >= 0 && i < this.slots.size() && carried.getCount() < carried.getMaxStackSize(); i += step) {
            Slot target = this.slots.get(i);
            if (target.hasItem() && canItemQuickReplace(target, carried, true) && target.mayPickup(player) && canTakeItemForPickAll(carried, target)) {
              ItemStack itemStack = target.getItem();
              if (pass != 0 || itemStack.getCount() != itemStack.getMaxStackSize()) {
                ItemStack removed = target.safeTake(itemStack.getCount(), carried.getMaxStackSize() - carried.getCount(), player);
                carried.grow(removed.getCount());
              } 
            } 
          } 
        } 
      } 
    } 
  }
  
  private boolean tryItemClickBehaviourOverride(Player player, ClickAction clickAction, Slot slot, ItemStack clicked, ItemStack carried) {
    FeatureFlagSet enabledFeatures = player.level().enabledFeatures();
    if (carried.isItemEnabled(enabledFeatures) && carried.overrideStackedOnOther(slot, clickAction, player))
      return true; 
    return (clicked.isItemEnabled(enabledFeatures) && clicked.overrideOtherStackedOnMe(carried, slot, clickAction, player, createCarriedSlotAccess()));
  }
  
  private SlotAccess createCarriedSlotAccess() {
    return new SlotAccess() {
        public ItemStack get() {
          return AbstractContainerMenu.this.getCarried();
        }
        
        public boolean set(ItemStack itemStack) {
          AbstractContainerMenu.this.setCarried(itemStack);
          return true;
        }
      };
  }
  
  public boolean canTakeItemForPickAll(ItemStack carried, Slot target) {
    return true;
  }
  
  public void removed(Player player) {
    if (!(player instanceof net.minecraft.server.level.ServerPlayer))
      return; 
    ItemStack carried = getCarried();
    if (!carried.isEmpty()) {
      dropOrPlaceInInventory(player, carried);
      setCarried(ItemStack.EMPTY);
    } 
  }
  
  private static void dropOrPlaceInInventory(Player player, ItemStack carried) {
    assert false : "Decompilation failed at line #627 -> offsets [0]";
    assert false : "Decompilation failed at line #628 -> offsets [23]";
    assert false : "Decompilation failed at line #629 -> offsets [50]";
    assert false : "Decompilation failed at line #630 -> offsets [58]";
    assert false : "Decompilation failed at line #631 -> offsets [68]";
    assert false : "Decompilation failed at line #632 -> offsets [75]";
    assert false : "Decompilation failed at line #634 -> offsets [83]";
  }
  
  protected void clearContainer(Player player, Container container) {
    for (int i = 0; i < container.getContainerSize(); i++)
      dropOrPlaceInInventory(player, container.removeItemNoUpdate(i)); 
  }
  
  public void slotsChanged(Container container) {
    broadcastChanges();
  }
  
  public void setItem(int slot, int stateId, ItemStack itemStack) {
    getSlot(slot).set(itemStack);
    this.stateId = stateId;
  }
  
  public void initializeContents(int stateId, List<ItemStack> items, ItemStack carried) {
    for (int i = 0; i < items.size(); i++)
      getSlot(i).set(items.get(i)); 
    this.carried = carried;
    this.stateId = stateId;
  }
  
  public void setData(int id, int value) {
    this.dataSlots.get(id).set(value);
  }
  
  protected boolean moveItemStackTo(ItemStack itemStack, int startSlot, int endSlot, boolean backwards) {
    boolean anythingChanged = false;
    int destSlot = startSlot;
    if (backwards)
      destSlot = endSlot - 1; 
    if (itemStack.isStackable())
      while (!itemStack.isEmpty() && (backwards ? (destSlot >= startSlot) : (destSlot < endSlot))) {
        Slot slot = this.slots.get(destSlot);
        ItemStack target = slot.getItem();
        if (!target.isEmpty() && ItemStack.isSameItemSameComponents(itemStack, target)) {
          int totalStack = target.getCount() + itemStack.getCount();
          int maxStackSize = slot.getMaxStackSize(target);
          if (totalStack <= maxStackSize) {
            itemStack.setCount(0);
            target.setCount(totalStack);
            slot.setChanged();
            anythingChanged = true;
          } else if (target.getCount() < maxStackSize) {
            itemStack.shrink(maxStackSize - target.getCount());
            target.setCount(maxStackSize);
            slot.setChanged();
            anythingChanged = true;
          } 
        } 
        if (backwards) {
          destSlot--;
          continue;
        } 
        destSlot++;
      }  
    if (!itemStack.isEmpty()) {
      if (backwards) {
        destSlot = endSlot - 1;
      } else {
        destSlot = startSlot;
      } 
      while (backwards ? (destSlot >= startSlot) : (destSlot < endSlot)) {
        Slot slot = this.slots.get(destSlot);
        ItemStack target = slot.getItem();
        if (target.isEmpty() && slot.mayPlace(itemStack)) {
          int maxStackSize = slot.getMaxStackSize(itemStack);
          slot.setByPlayer(itemStack.split(Math.min(itemStack.getCount(), maxStackSize)));
          slot.setChanged();
          anythingChanged = true;
          break;
        } 
        if (backwards) {
          destSlot--;
          continue;
        } 
        destSlot++;
      } 
    } 
    return anythingChanged;
  }
  
  public static int getQuickcraftType(int mask) {
    return mask >> 2 & 0x3;
  }
  
  public static int getQuickcraftHeader(int mask) {
    return mask & 0x3;
  }
  
  public static int getQuickcraftMask(int header, int type) {
    return header & 0x3 | (type & 0x3) << 2;
  }
  
  public static boolean isValidQuickcraftType(int type, Player player) {
    if (type == 0)
      return true; 
    if (type == 1)
      return true; 
    if (type == 2 && player.hasInfiniteMaterials())
      return true; 
    return false;
  }
  
  protected void resetQuickCraft() {
    this.quickcraftStatus = 0;
    this.quickcraftSlots.clear();
  }
  
  public static boolean canItemQuickReplace(Slot slot, ItemStack itemStack, boolean ignoreSize) {
    boolean slotIsEmpty = (slot == null || !slot.hasItem());
    if (!slotIsEmpty && ItemStack.isSameItemSameComponents(itemStack, slot.getItem()))
      return (slot.getItem().getCount() + (ignoreSize ? 0 : itemStack.getCount()) <= itemStack.getMaxStackSize()); 
    return slotIsEmpty;
  }
  
  public static int getQuickCraftPlaceCount(int quickCraftSlotsSize, int quickCraftingType, ItemStack itemStack) {
    switch (quickCraftingType) {
      case 0:
      
      case 1:
      
      case 2:
      
      default:
        break;
    } 
    return 


      
      itemStack.getCount();
  }
  
  public boolean canDragTo(Slot slot) {
    return true;
  }
  
  public static int getRedstoneSignalFromBlockEntity(BlockEntity blockEntity) {
    if (blockEntity instanceof Container) {
      Container container = (Container)blockEntity;
      return getRedstoneSignalFromContainer(container);
    } 
    return 0;
  }
  
  public static int getRedstoneSignalFromContainer(Container container) {
    if (container == null)
      return 0; 
    float totalPercent = 0.0F;
    for (int i = 0; i < container.getContainerSize(); i++) {
      ItemStack itemStack = container.getItem(i);
      if (!itemStack.isEmpty())
        totalPercent += (float)itemStack.getCount() / (float)container.getMaxStackSize(itemStack); 
    } 
    totalPercent /= (float)container.getContainerSize();
    return Mth.lerpDiscrete(totalPercent, 0, 15);
  }
  
  public void setCarried(ItemStack carried) {
    this.carried = carried;
  }
  
  public ItemStack getCarried() {
    return this.carried;
  }
  
  public void suppressRemoteUpdates() {
    this.suppressRemoteUpdates = true;
  }
  
  public void resumeRemoteUpdates() {
    this.suppressRemoteUpdates = false;
  }
  
  public void transferState(AbstractContainerMenu otherContainer) {
    HashBasedTable hashBasedTable = HashBasedTable.create();
    for (int i = 0; i < otherContainer.slots.size(); i++) {
      Slot slot = otherContainer.slots.get(i);
      hashBasedTable.put(slot.container, Integer.valueOf(slot.getContainerSlot()), Integer.valueOf(i));
    } 
    for (int slotIndex = 0; slotIndex < this.slots.size(); slotIndex++) {
      Slot slot = this.slots.get(slotIndex);
      Integer otherSlotIndex = (Integer)hashBasedTable.get(slot.container, Integer.valueOf(slot.getContainerSlot()));
      if (otherSlotIndex != null) {
        this.lastSlots.set(slotIndex, otherContainer.lastSlots.get(otherSlotIndex.intValue()));
        RemoteSlot sourceRemoteSlot = otherContainer.remoteSlots.get(otherSlotIndex.intValue());
        RemoteSlot targetRemoteSlot = this.remoteSlots.get(slotIndex);
        if (sourceRemoteSlot instanceof RemoteSlot.Synchronized) {
          RemoteSlot.Synchronized synchronizedSource = (RemoteSlot.Synchronized)sourceRemoteSlot;
          if (targetRemoteSlot instanceof RemoteSlot.Synchronized) {
            RemoteSlot.Synchronized synchronizedTarget = (RemoteSlot.Synchronized)targetRemoteSlot;
            synchronizedTarget.copyFrom(synchronizedSource);
          } 
        } 
      } 
    } 
  }
  
  public OptionalInt findSlot(Container inventory, int slotIndex) {
    for (int i = 0; i < this.slots.size(); i++) {
      Slot slot = this.slots.get(i);
      if (slot.container == inventory && slotIndex == slot.getContainerSlot())
        return OptionalInt.of(i); 
    } 
    return OptionalInt.empty();
  }
  
  public int getStateId() {
    return this.stateId;
  }
  
  public int incrementStateId() {
    this.stateId = this.stateId + 1 & 0x7FFF;
    return this.stateId;
  }
  
  public abstract ItemStack quickMoveStack(Player paramPlayer, int paramInt);
  
  public abstract boolean stillValid(Player paramPlayer);
}
