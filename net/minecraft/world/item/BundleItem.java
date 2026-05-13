package net.minecraft.world.item;

import java.util.Optional;
import java.util.function.Function;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import org.apache.commons.lang3.math.Fraction;

public class BundleItem extends Item {
  public static final int MAX_SHOWN_GRID_ITEMS_X = 4;
  
  public static final int MAX_SHOWN_GRID_ITEMS_Y = 3;
  
  public static final int MAX_SHOWN_GRID_ITEMS = 12;
  
  public static final int OVERFLOWING_MAX_SHOWN_GRID_ITEMS = 11;
  
  private static final int FULL_BAR_COLOR = ARGB.colorFromFloat(1.0F, 1.0F, 0.33F, 0.33F);
  
  private static final int BAR_COLOR = ARGB.colorFromFloat(1.0F, 0.44F, 0.53F, 1.0F);
  
  private static final int TICKS_AFTER_FIRST_THROW = 10;
  
  private static final int TICKS_BETWEEN_THROWS = 2;
  
  private static final int TICKS_MAX_THROW_DURATION = 200;
  
  public BundleItem(Item.Properties properties) {
    super(properties);
  }
  
  private static Fraction getWeightSafe(BundleContents contents) {
    assert false : "Decompilation failed at line #47 -> offsets [0, 78]";
    assert false : "Decompilation failed at line #48 -> offsets [54]";
    assert false : "Decompilation failed at line #49 -> offsets [69]";
  }
  
  public static float getFullnessDisplay(ItemStack itemStack) {
    BundleContents contents = itemStack.<BundleContents>getOrDefault(DataComponents.BUNDLE_CONTENTS, BundleContents.EMPTY);
    return getWeightSafe(contents).floatValue();
  }
  
  public boolean overrideStackedOnOther(ItemStack self, Slot slot, ClickAction clickAction, Player player) {
    BundleContents initialContents = self.<BundleContents>get(DataComponents.BUNDLE_CONTENTS);
    if (initialContents == null)
      return false; 
    ItemStack other = slot.getItem();
    BundleContents.Mutable contents = new BundleContents.Mutable(initialContents);
    if (clickAction == ClickAction.PRIMARY && !other.isEmpty()) {
      if (contents.tryTransfer(slot, player) > 0) {
        playInsertSound(player);
      } else {
        playInsertFailSound(player);
      } 
      self.set(DataComponents.BUNDLE_CONTENTS, contents.toImmutable());
      broadcastChangesOnContainerMenu(player);
      return true;
    } 
    if (clickAction == ClickAction.SECONDARY && other.isEmpty()) {
      ItemStack itemStack = contents.removeOne();
      if (itemStack != null) {
        ItemStack remainder = slot.safeInsert(itemStack);
        if (remainder.getCount() > 0) {
          contents.tryInsert(remainder);
        } else {
          playRemoveOneSound(player);
        } 
      } 
      self.set(DataComponents.BUNDLE_CONTENTS, contents.toImmutable());
      broadcastChangesOnContainerMenu(player);
      return true;
    } 
    return false;
  }
  
  public boolean overrideOtherStackedOnMe(ItemStack self, ItemStack other, Slot slot, ClickAction clickAction, Player player, SlotAccess carriedItem) {
    if (clickAction == ClickAction.PRIMARY && other.isEmpty()) {
      toggleSelectedItem(self, -1);
      return false;
    } 
    BundleContents initialContents = self.<BundleContents>get(DataComponents.BUNDLE_CONTENTS);
    if (initialContents == null)
      return false; 
    BundleContents.Mutable contents = new BundleContents.Mutable(initialContents);
    if (clickAction == ClickAction.PRIMARY && !other.isEmpty()) {
      if (slot.allowModification(player) && contents.tryInsert(other) > 0) {
        playInsertSound(player);
      } else {
        playInsertFailSound(player);
      } 
      self.set(DataComponents.BUNDLE_CONTENTS, contents.toImmutable());
      broadcastChangesOnContainerMenu(player);
      return true;
    } 
    if (clickAction == ClickAction.SECONDARY && other.isEmpty()) {
      if (slot.allowModification(player)) {
        ItemStack removed = contents.removeOne();
        if (removed != null) {
          playRemoveOneSound(player);
          carriedItem.set(removed);
        } 
      } 
      self.set(DataComponents.BUNDLE_CONTENTS, contents.toImmutable());
      broadcastChangesOnContainerMenu(player);
      return true;
    } 
    toggleSelectedItem(self, -1);
    return false;
  }
  
  public InteractionResult use(Level level, Player player, InteractionHand hand) {
    player.startUsingItem(hand);
    return InteractionResult.SUCCESS;
  }
  
  private void dropContent(Level level, Player player, ItemStack itemStack) {
    if (dropContent(itemStack, player)) {
      playDropContentsSound(level, player);
      player.awardStat(Stats.ITEM_USED.get(this));
    } 
  }
  
  public boolean isBarVisible(ItemStack stack) {
    BundleContents contents = stack.<BundleContents>getOrDefault(DataComponents.BUNDLE_CONTENTS, BundleContents.EMPTY);
    return (getWeightSafe(contents).compareTo(Fraction.ZERO) > 0);
  }
  
  public int getBarWidth(ItemStack stack) {
    BundleContents contents = stack.<BundleContents>getOrDefault(DataComponents.BUNDLE_CONTENTS, BundleContents.EMPTY);
    return Math.min(1 + Mth.mulAndTruncate(getWeightSafe(contents), 12), 13);
  }
  
  public int getBarColor(ItemStack stack) {
    BundleContents contents = stack.<BundleContents>getOrDefault(DataComponents.BUNDLE_CONTENTS, BundleContents.EMPTY);
    return (getWeightSafe(contents).compareTo(Fraction.ONE) >= 0) ? FULL_BAR_COLOR : BAR_COLOR;
  }
  
  public static void toggleSelectedItem(ItemStack stack, int selectedItem) {
    BundleContents initialContents = stack.<BundleContents>get(DataComponents.BUNDLE_CONTENTS);
    if (initialContents == null)
      return; 
    BundleContents.Mutable contents = new BundleContents.Mutable(initialContents);
    contents.toggleSelectedItem(selectedItem);
    stack.set(DataComponents.BUNDLE_CONTENTS, contents.toImmutable());
  }
  
  public static int getSelectedItemIndex(ItemStack stack) {
    return stack.<BundleContents>getOrDefault(DataComponents.BUNDLE_CONTENTS, BundleContents.EMPTY).getSelectedItemIndex();
  }
  
  public static ItemStackTemplate getSelectedItem(ItemStack stack) {
    return stack.<BundleContents>getOrDefault(DataComponents.BUNDLE_CONTENTS, BundleContents.EMPTY).getSelectedItem();
  }
  
  public static int getNumberOfItemsToShow(ItemStack stack) {
    BundleContents contents = stack.<BundleContents>getOrDefault(DataComponents.BUNDLE_CONTENTS, BundleContents.EMPTY);
    return contents.getNumberOfItemsToShow();
  }
  
  private boolean dropContent(ItemStack bundle, Player player) {
    BundleContents contents = bundle.<BundleContents>get(DataComponents.BUNDLE_CONTENTS);
    if (contents == null || contents.isEmpty())
      return false; 
    Optional<ItemStack> itemStack = removeOneItemFromBundle(bundle, player, contents);
    if (itemStack.isPresent()) {
      player.drop(itemStack.get(), true);
      return true;
    } 
    return false;
  }
  
  private static Optional<ItemStack> removeOneItemFromBundle(ItemStack self, Player player, BundleContents initialContents) {
    BundleContents.Mutable contents = new BundleContents.Mutable(initialContents);
    ItemStack removed = contents.removeOne();
    if (removed != null) {
      playRemoveOneSound(player);
      self.set(DataComponents.BUNDLE_CONTENTS, contents.toImmutable());
      return Optional.of(removed);
    } 
    return Optional.empty();
  }
  
  public void onUseTick(Level level, LivingEntity livingEntity, ItemStack itemStack, int ticksRemaining) {
    if (livingEntity instanceof Player) {
      Player player = (Player)livingEntity;
      int useDuration = getUseDuration(itemStack, livingEntity);
      boolean isFirstTick = (ticksRemaining == useDuration);
      if (isFirstTick || (ticksRemaining < useDuration - 10 && ticksRemaining % 2 == 0))
        dropContent(level, player, itemStack); 
    } 
  }
  
  public int getUseDuration(ItemStack itemStack, LivingEntity entity) {
    return 200;
  }
  
  public ItemUseAnimation getUseAnimation(ItemStack itemStack) {
    return ItemUseAnimation.BUNDLE;
  }
  
  public Optional<TooltipComponent> getTooltipImage(ItemStack bundle) {
    TooltipDisplay display = bundle.<TooltipDisplay>getOrDefault(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT);
    if (!display.shows(DataComponents.BUNDLE_CONTENTS))
      return Optional.empty(); 
    return Optional.<BundleContents>ofNullable(bundle.<BundleContents>get(DataComponents.BUNDLE_CONTENTS)).map(net.minecraft.world.inventory.tooltip.BundleTooltip::new);
  }
  
  public void onDestroyed(ItemEntity entity) {
    BundleContents contents = entity.getItem().<BundleContents>get(DataComponents.BUNDLE_CONTENTS);
    if (contents == null)
      return; 
    entity.getItem().set(DataComponents.BUNDLE_CONTENTS, BundleContents.EMPTY);
    ItemUtils.onContainerDestroyed(entity, contents.itemCopyStream());
  }
  
  private static void playRemoveOneSound(Entity entity) {
    entity.playSound(SoundEvents.BUNDLE_REMOVE_ONE, 0.8F, 0.8F + entity.level().getRandom().nextFloat() * 0.4F);
  }
  
  private static void playInsertSound(Entity entity) {
    entity.playSound(SoundEvents.BUNDLE_INSERT, 0.8F, 0.8F + entity.level().getRandom().nextFloat() * 0.4F);
  }
  
  private static void playInsertFailSound(Entity entity) {
    entity.playSound(SoundEvents.BUNDLE_INSERT_FAIL, 1.0F, 1.0F);
  }
  
  private static void playDropContentsSound(Level level, Entity entity) {
    level.playSound(null, entity.blockPosition(), SoundEvents.BUNDLE_DROP_CONTENTS, SoundSource.PLAYERS, 0.8F, 0.8F + entity.level().getRandom().nextFloat() * 0.4F);
  }
  
  private void broadcastChangesOnContainerMenu(Player player) {
    AbstractContainerMenu containerMenu = player.containerMenu;
    if (containerMenu != null)
      containerMenu.slotsChanged(player.getInventory()); 
  }
}
