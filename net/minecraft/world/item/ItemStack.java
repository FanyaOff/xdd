package net.minecraft.world.item;

import com.google.common.collect.Lists;
import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.datafixers.util.Function3;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.handler.codec.DecoderException;
import io.netty.handler.codec.EncoderException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentHolder;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.component.PatchedDataComponentMap;
import net.minecraft.core.component.TypedDataComponent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.Mth;
import net.minecraft.util.NullOps;
import net.minecraft.util.StringUtil;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.DamageResistant;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.component.KineticWeapon;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.item.component.UseCooldown;
import net.minecraft.world.item.component.UseEffects;
import net.minecraft.world.item.component.UseRemainder;
import net.minecraft.world.item.component.Weapon;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.enchantment.Repairable;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.Spawner;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.pattern.BlockInWorld;
import net.minecraft.world.level.gameevent.GameEvent;
import org.apache.commons.lang3.function.TriConsumer;
import org.apache.commons.lang3.mutable.MutableBoolean;
import org.slf4j.Logger;

public final class ItemStack implements DataComponentHolder, ItemInstance {
  private static final List<Component> OP_NBT_WARNING = List.of(
      Component.translatable("item.op_warning.line1").withStyle(new ChatFormatting[] { ChatFormatting.RED, ChatFormatting.BOLD }), Component.translatable("item.op_warning.line2").withStyle(ChatFormatting.RED), 
      Component.translatable("item.op_warning.line3").withStyle(ChatFormatting.RED));
  
  private static final Component UNBREAKABLE_TOOLTIP = Component.translatable("item.unbreakable").withStyle(ChatFormatting.BLUE);
  
  private static final Component INTANGIBLE_TOOLTIP = Component.translatable("item.intangible").withStyle(ChatFormatting.GRAY);
  
  public static final MapCodec<ItemStack> MAP_CODEC = MapCodec.recursive("ItemStack", subCodec -> RecordCodecBuilder.mapCodec(i -> i.group((App)
          Item.CODEC_WITH_BOUND_COMPONENTS.fieldOf("id").forGetter(ItemStack::typeHolder), 
          
          (App)ExtraCodecs.optionalAlwaysPresentFieldOf(ExtraCodecs.intRange(1, 99), "count", Integer.valueOf(1)).forGetter(ItemStack::getCount), (App)
          DataComponentPatch.CODEC.optionalFieldOf("components", DataComponentPatch.EMPTY).forGetter(s -> s.components.asPatch()))
        .apply((Applicative)i, ItemStack::new)));
  
  public static final Codec<ItemStack> CODEC = Codec.lazyInitialized(MAP_CODEC::codec);
  
  static {
    Objects.requireNonNull(MAP_CODEC);
  }
  
  public static DataResult<ItemStack> validateStrict(ItemStack itemStack) {
    DataResult<?> result = validateComponents(itemStack.getComponents());
    if (result.isError())
      return result.map(unit -> itemStack); 
    if (itemStack.getCount() > itemStack.getMaxStackSize())
      return DataResult.error(() -> "Item stack with stack size of " + itemStack.getCount() + " was larger than maximum: " + itemStack.getMaxStackSize()); 
    return DataResult.success(itemStack);
  }
  
  public static final Codec<ItemStack> OPTIONAL_CODEC = ExtraCodecs.optionalEmptyMap(CODEC).xmap(itemStack -> 
      itemStack.orElse(EMPTY), itemStack -> 
      itemStack.isEmpty() ? Optional.empty() : Optional.<ItemStack>of(itemStack));
  
  public static final StreamCodec<RegistryFriendlyByteBuf, ItemStack> OPTIONAL_STREAM_CODEC = createOptionalStreamCodec(DataComponentPatch.STREAM_CODEC);
  
  public static final StreamCodec<RegistryFriendlyByteBuf, ItemStack> OPTIONAL_UNTRUSTED_STREAM_CODEC = createOptionalStreamCodec(DataComponentPatch.DELIMITED_STREAM_CODEC);
  
  private static StreamCodec<RegistryFriendlyByteBuf, ItemStack> createOptionalStreamCodec(final StreamCodec<RegistryFriendlyByteBuf, DataComponentPatch> patchCodec) {
    return new StreamCodec<>() {
        public ItemStack decode(RegistryFriendlyByteBuf input) {
          int count = input.readVarInt();
          if (count <= 0)
            return ItemStack.EMPTY; 
          Holder<Item> item = Item.STREAM_CODEC.decode(input);
          DataComponentPatch patch = (DataComponentPatch)patchCodec.decode(input);
          return new ItemStack(item, count, patch);
        }
        
        public void encode(RegistryFriendlyByteBuf output, ItemStack itemStack) {
          if (itemStack.isEmpty()) {
            output.writeVarInt(0);
            return;
          } 
          output.writeVarInt(itemStack.getCount());
          Item.STREAM_CODEC.encode(output, itemStack.typeHolder());
          patchCodec.encode(output, itemStack.components.asPatch());
        }
      };
  }
  
  public static final StreamCodec<RegistryFriendlyByteBuf, ItemStack> STREAM_CODEC = new StreamCodec<>() {
      public ItemStack decode(RegistryFriendlyByteBuf input) {
        ItemStack itemStack = ItemStack.OPTIONAL_STREAM_CODEC.decode(input);
        if (itemStack.isEmpty())
          throw new DecoderException("Empty ItemStack not allowed"); 
        return itemStack;
      }
      
      public void encode(RegistryFriendlyByteBuf output, ItemStack itemStack) {
        if (itemStack.isEmpty())
          throw new EncoderException("Empty ItemStack not allowed"); 
        ItemStack.OPTIONAL_STREAM_CODEC.encode(output, itemStack);
      }
    };
  
  public static final StreamCodec<RegistryFriendlyByteBuf, List<ItemStack>> OPTIONAL_LIST_STREAM_CODEC = OPTIONAL_STREAM_CODEC.apply(ByteBufCodecs.collection(NonNullList::createWithCapacity));
  
  public static StreamCodec<RegistryFriendlyByteBuf, ItemStack> validatedStreamCodec(final StreamCodec<RegistryFriendlyByteBuf, ItemStack> codec) {
    return new StreamCodec<>() {
        public ItemStack decode(RegistryFriendlyByteBuf input) {
          ItemStack itemStack = (ItemStack)codec.decode(input);
          if (!itemStack.isEmpty()) {
            RegistryOps<Unit> ops = input.registryAccess().createSerializationContext(NullOps.INSTANCE);
            ItemStack.CODEC.encodeStart(ops, itemStack).getOrThrow(DecoderException::new);
          } 
          return itemStack;
        }
        
        public void encode(RegistryFriendlyByteBuf output, ItemStack value) {
          codec.encode(output, value);
        }
      };
  }
  
  private static final Logger LOGGER = LogUtils.getLogger();
  
  public static final ItemStack EMPTY = new ItemStack((Void)null);
  
  private static final Component DISABLED_ITEM_TOOLTIP = Component.translatable("item.disabled").withStyle(ChatFormatting.RED);
  
  private int count;
  
  private int popTime;
  
  @Deprecated
  private final Holder<Item> item;
  
  private final PatchedDataComponentMap components;
  
  public Optional<TooltipComponent> getTooltipImage() {
    return getItem().getTooltipImage(this);
  }
  
  public DataComponentMap getComponents() {
    return !isEmpty() ? this.components : DataComponentMap.EMPTY;
  }
  
  public DataComponentMap getPrototype() {
    return !isEmpty() ? typeHolder().components() : DataComponentMap.EMPTY;
  }
  
  public DataComponentPatch getComponentsPatch() {
    return !isEmpty() ? this.components.asPatch() : DataComponentPatch.EMPTY;
  }
  
  public DataComponentMap immutableComponents() {
    return !isEmpty() ? this.components.toImmutableMap() : DataComponentMap.EMPTY;
  }
  
  public boolean hasNonDefault(DataComponentType<?> type) {
    return (!isEmpty() && this.components.hasNonDefault(type));
  }
  
  public ItemStack(ItemLike item, int count) {
    this(item.asItem().builtInRegistryHolder(), count);
  }
  
  public ItemStack(ItemLike item) {
    this(item.asItem().builtInRegistryHolder(), 1);
  }
  
  public ItemStack(Holder<Item> item, int count) {
    this(item, count, new PatchedDataComponentMap(item.components()));
  }
  
  public ItemStack(Holder<Item> item) {
    this(item, 1);
  }
  
  public ItemStack(Holder<Item> item, int count, DataComponentPatch components) {
    this(item, count, PatchedDataComponentMap.fromPatch(item.components(), components));
  }
  
  private ItemStack(Holder<Item> item, int count, PatchedDataComponentMap components) {
    this.item = item;
    this.count = count;
    this.components = components;
  }
  
  private ItemStack(Void nullMarker) {
    this.item = null;
    this.components = new PatchedDataComponentMap(DataComponentMap.EMPTY);
  }
  
  private static DataResult<?> validateComponents(DataComponentMap components) {
    if (components.has(DataComponents.MAX_DAMAGE) && components.getOrDefault(DataComponents.MAX_STACK_SIZE, Integer.valueOf(1)) > 1)
      return DataResult.error(() -> "Item cannot be both damageable and stackable"); 
    ItemContainerContents container = components.<ItemContainerContents>get(DataComponents.CONTAINER);
    if (container != null) {
      DataResult<?> validationContents = validateContainedItemSizes(container.nonEmptyItems());
      if (validationContents.isError())
        return validationContents; 
    } 
    BundleContents bundle = components.<BundleContents>get(DataComponents.BUNDLE_CONTENTS);
    if (bundle != null) {
      DataResult<?> validationResult = validateContainedItemSizes(bundle.items());
      if (validationResult.isError())
        return validationResult; 
      validationResult = bundle.weight();
      if (validationResult.isError())
        return validationResult; 
    } 
    ChargedProjectiles chargedProjectiles = components.<ChargedProjectiles>get(DataComponents.CHARGED_PROJECTILES);
    if (chargedProjectiles != null) {
      DataResult<?> validationResult = validateContainedItemSizes(chargedProjectiles.items());
      if (validationResult.isError())
        return validationResult; 
    } 
    return DataResult.success(Unit.INSTANCE);
  }
  
  private static DataResult<?> validateContainedItemSizes(Iterable<? extends ItemInstance> items) {
    for (ItemInstance item : items) {
      int itemCount = item.count();
      int maxStackSize = item.getMaxStackSize();
      if (itemCount > maxStackSize)
        return DataResult.error(() -> "Item stack with count of " + itemCount + " was larger than maximum: " + maxStackSize); 
    } 
    return DataResult.success(Unit.INSTANCE);
  }
  
  public boolean isEmpty() {
    return (this == EMPTY || this.item.value() == Items.AIR || this.count <= 0);
  }
  
  public boolean isItemEnabled(FeatureFlagSet enabledFeatures) {
    return (isEmpty() || getItem().isEnabled(enabledFeatures));
  }
  
  public ItemStack split(int amount) {
    int realAmount = Math.min(amount, getCount());
    ItemStack result = copyWithCount(realAmount);
    shrink(realAmount);
    return result;
  }
  
  public ItemStack copyAndClear() {
    if (isEmpty())
      return EMPTY; 
    ItemStack result = copy();
    setCount(0);
    return result;
  }
  
  public Item getItem() {
    return typeHolder().value();
  }
  
  public Holder<Item> typeHolder() {
    return isEmpty() ? Items.AIR.builtInRegistryHolder() : this.item;
  }
  
  public boolean is(Predicate<Holder<Item>> item) {
    return item.test(typeHolder());
  }
  
  public InteractionResult useOn(UseOnContext context) {
    Player player = context.getPlayer();
    BlockPos pos = context.getClickedPos();
    if (player != null && !(player.getAbilities()).mayBuild && !canPlaceOnBlockInAdventureMode(new BlockInWorld(context.getLevel(), pos, false)))
      return InteractionResult.PASS; 
    Item usedItem = getItem();
    InteractionResult result = usedItem.useOn(context);
    if (player != null && result instanceof InteractionResult.Success) {
      InteractionResult.Success success = (InteractionResult.Success)result;
      if (success.wasItemInteraction())
        player.awardStat(Stats.ITEM_USED.get(usedItem)); 
    } 
    return result;
  }
  
  public float getDestroySpeed(BlockState state) {
    return getItem().getDestroySpeed(this, state);
  }
  
  public InteractionResult use(Level level, Player player, InteractionHand hand) {
    ItemStack stackBeforeUse = copy();
    boolean isInstantlyUsed = (getUseDuration(player) <= 0);
    InteractionResult result = getItem().use(level, player, hand);
    if (isInstantlyUsed && result instanceof InteractionResult.Success) {
      InteractionResult.Success success = (InteractionResult.Success)result;
      return success.heldItemTransformedTo((success.heldItemTransformedTo() == null) ? 
          applyAfterUseComponentSideEffects(player, stackBeforeUse) : 
          success.heldItemTransformedTo().applyAfterUseComponentSideEffects(player, stackBeforeUse));
    } 
    return result;
  }
  
  public ItemStack finishUsingItem(Level level, LivingEntity livingEntity) {
    ItemStack stackBeforeUse = copy();
    ItemStack result = getItem().finishUsingItem(this, level, livingEntity);
    return result.applyAfterUseComponentSideEffects(livingEntity, stackBeforeUse);
  }
  
  private ItemStack applyAfterUseComponentSideEffects(LivingEntity user, ItemStack stackBeforeUsing) {
    UseRemainder useRemainder = stackBeforeUsing.<UseRemainder>get(DataComponents.USE_REMAINDER);
    UseCooldown useCooldown = stackBeforeUsing.<UseCooldown>get(DataComponents.USE_COOLDOWN);
    int stackCountBeforeUsing = stackBeforeUsing.getCount();
    ItemStack result = this;
    if (useRemainder != null) {
      Objects.requireNonNull(user);
      result = useRemainder.convertIntoRemainder(result, stackCountBeforeUsing, user.hasInfiniteMaterials(), user::handleExtraItemsCreatedOnUse);
    } 
    if (useCooldown != null)
      useCooldown.apply(stackBeforeUsing, user); 
    return result;
  }
  
  public boolean isStackable() {
    return (getMaxStackSize() > 1 && (!isDamageableItem() || !isDamaged()));
  }
  
  public boolean isDamageableItem() {
    return (has(DataComponents.MAX_DAMAGE) && !has(DataComponents.UNBREAKABLE) && has(DataComponents.DAMAGE));
  }
  
  public boolean isDamaged() {
    return (isDamageableItem() && getDamageValue() > 0);
  }
  
  public int getDamageValue() {
    return Mth.clamp(getOrDefault(DataComponents.DAMAGE, Integer.valueOf(0)).intValue(), 0, getMaxDamage());
  }
  
  public void setDamageValue(int value) {
    set(DataComponents.DAMAGE, Integer.valueOf(Mth.clamp(value, 0, getMaxDamage())));
  }
  
  public int getMaxDamage() {
    return getOrDefault(DataComponents.MAX_DAMAGE, Integer.valueOf(0));
  }
  
  public boolean isBroken() {
    return (isDamageableItem() && getDamageValue() >= getMaxDamage());
  }
  
  public boolean nextDamageWillBreak() {
    return (isDamageableItem() && getDamageValue() >= getMaxDamage() - 1);
  }
  
  public void hurtAndBreak(int amount, ServerLevel level, ServerPlayer player, Consumer<Item> onBreak) {
    int newAmount = processDurabilityChange(amount, level, player);
    if (newAmount != 0)
      applyDamage(getDamageValue() + newAmount, player, onBreak); 
  }
  
  private int processDurabilityChange(int amount, ServerLevel level, ServerPlayer player) {
    if (!isDamageableItem())
      return 0; 
    if (player != null && player.hasInfiniteMaterials())
      return 0; 
    if (amount > 0)
      return EnchantmentHelper.processDurabilityChange(level, this, amount); 
    return amount;
  }
  
  private void applyDamage(int newDamage, ServerPlayer player, Consumer<Item> onBreak) {
    if (player != null)
      CriteriaTriggers.ITEM_DURABILITY_CHANGED.trigger(player, this, newDamage); 
    setDamageValue(newDamage);
    if (isBroken()) {
      Item item = getItem();
      shrink(1);
      onBreak.accept(item);
    } 
  }
  
  public void hurtWithoutBreaking(int amount, Player player) {
    if (player instanceof ServerPlayer) {
      ServerPlayer serverPlayer = (ServerPlayer)player;
      int newAmount = processDurabilityChange(amount, serverPlayer.level(), serverPlayer);
      if (newAmount == 0)
        return; 
      int newDamage = Math.min(getDamageValue() + newAmount, getMaxDamage() - 1);
      applyDamage(newDamage, serverPlayer, i -> {
          
          });
    } 
  }
  
  public void hurtAndBreak(int amount, LivingEntity owner, InteractionHand hand) {
    hurtAndBreak(amount, owner, hand.asEquipmentSlot());
  }
  
  public void hurtAndBreak(int amount, LivingEntity owner, EquipmentSlot slot) {
    Level level = owner.level();
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      ServerPlayer player = (ServerPlayer)owner;
      hurtAndBreak(amount, serverLevel, (owner instanceof ServerPlayer) ? player : null, brokenItem -> owner.onEquippedItemBroken(brokenItem, slot));
    } 
  }
  
  public ItemStack hurtAndConvertOnBreak(int amount, ItemLike newItem, LivingEntity owner, EquipmentSlot slot) {
    hurtAndBreak(amount, owner, slot);
    if (isEmpty()) {
      ItemStack replacement = transmuteCopyIgnoreEmpty(newItem, 1);
      if (replacement.isDamageableItem())
        replacement.setDamageValue(0); 
      return replacement;
    } 
    return this;
  }
  
  public boolean isBarVisible() {
    return getItem().isBarVisible(this);
  }
  
  public int getBarWidth() {
    return getItem().getBarWidth(this);
  }
  
  public int getBarColor() {
    return getItem().getBarColor(this);
  }
  
  public boolean overrideStackedOnOther(Slot slot, ClickAction clickAction, Player player) {
    return getItem().overrideStackedOnOther(this, slot, clickAction, player);
  }
  
  public boolean overrideOtherStackedOnMe(ItemStack other, Slot slot, ClickAction clickAction, Player player, SlotAccess carriedItem) {
    return getItem().overrideOtherStackedOnMe(this, other, slot, clickAction, player, carriedItem);
  }
  
  public boolean hurtEnemy(LivingEntity mob, LivingEntity attacker) {
    Item usedItem = getItem();
    usedItem.hurtEnemy(this, mob, attacker);
    if (has(DataComponents.WEAPON)) {
      if (attacker instanceof Player) {
        Player player = (Player)attacker;
        player.awardStat(Stats.ITEM_USED.get(usedItem));
      } 
      return true;
    } 
    return false;
  }
  
  public void postHurtEnemy(LivingEntity mob, LivingEntity attacker) {
    getItem().postHurtEnemy(this, mob, attacker);
    Weapon weapon = get(DataComponents.WEAPON);
    if (weapon != null)
      hurtAndBreak(weapon.itemDamagePerAttack(), attacker, EquipmentSlot.MAINHAND); 
  }
  
  public void mineBlock(Level level, BlockState state, BlockPos pos, Player owner) {
    Item usedItem = getItem();
    if (usedItem.mineBlock(this, level, state, pos, owner))
      owner.awardStat(Stats.ITEM_USED.get(usedItem)); 
  }
  
  public boolean isCorrectToolForDrops(BlockState state) {
    return getItem().isCorrectToolForDrops(this, state);
  }
  
  public InteractionResult interactLivingEntity(Player player, LivingEntity target, InteractionHand hand) {
    Equippable equippable = get(DataComponents.EQUIPPABLE);
    if (equippable != null && equippable.equipOnInteract()) {
      InteractionResult result = equippable.equipOnTarget(player, target, this);
      if (result != InteractionResult.PASS)
        return result; 
    } 
    return getItem().interactLivingEntity(this, player, target, hand);
  }
  
  public ItemStack copy() {
    if (isEmpty())
      return EMPTY; 
    ItemStack copy = new ItemStack(typeHolder(), this.count, this.components.copy());
    copy.setPopTime(getPopTime());
    return copy;
  }
  
  public ItemStack copyWithCount(int count) {
    if (isEmpty())
      return EMPTY; 
    ItemStack copy = copy();
    copy.setCount(count);
    return copy;
  }
  
  public ItemStack transmuteCopy(ItemLike newItem) {
    return transmuteCopy(newItem, getCount());
  }
  
  public ItemStack transmuteCopy(ItemLike newItem, int newCount) {
    if (isEmpty())
      return EMPTY; 
    return transmuteCopyIgnoreEmpty(newItem, newCount);
  }
  
  private ItemStack transmuteCopyIgnoreEmpty(ItemLike newItem, int newCount) {
    return new ItemStack(newItem.asItem().builtInRegistryHolder(), newCount, this.components.asPatch());
  }
  
  public static boolean matches(ItemStack a, ItemStack b) {
    if (a == b)
      return true; 
    if (a.getCount() != b.getCount())
      return false; 
    return isSameItemSameComponents(a, b);
  }
  
  @Deprecated
  public static boolean listMatches(List<ItemStack> left, List<ItemStack> right) {
    if (left.size() != right.size())
      return false; 
    for (int i = 0; i < left.size(); i++) {
      if (!matches(left.get(i), right.get(i)))
        return false; 
    } 
    return true;
  }
  
  public static boolean isSameItem(ItemStack a, ItemStack b) {
    return a.is(b.getItem());
  }
  
  public static boolean isSameItemSameComponents(ItemStack a, ItemStack b) {
    if (!a.is(b.getItem()))
      return false; 
    if (a.isEmpty() && b.isEmpty())
      return true; 
    return Objects.equals(a.components, b.components);
  }
  
  public static boolean matchesIgnoringComponents(ItemStack a, ItemStack b, Predicate<DataComponentType<?>> ignoredPredicate) {
    if (a == b)
      return true; 
    if (a.getCount() != b.getCount())
      return false; 
    if (!a.is(b.getItem()))
      return false; 
    if (a.isEmpty() && b.isEmpty())
      return true; 
    if (a.components.size() != b.components.size())
      return false; 
    for (DataComponentType<?> type : a.components.keySet()) {
      Object componentA = a.components.get(type);
      Object componentB = b.components.get(type);
      if (componentA == null || componentB == null)
        return false; 
      if (!Objects.equals(componentA, componentB) && !ignoredPredicate.test(type))
        return false; 
    } 
    return true;
  }
  
  public static MapCodec<ItemStack> lenientOptionalFieldOf(String name) {
    return CODEC.lenientOptionalFieldOf(name).xmap(itemStack -> 
        itemStack.orElse(EMPTY), itemStack -> 
        itemStack.isEmpty() ? Optional.empty() : Optional.<ItemStack>of(itemStack));
  }
  
  public static int hashItemAndComponents(ItemStack item) {
    if (item != null) {
      int result = 31 + item.getItem().hashCode();
      return 31 * result + item.getComponents().hashCode();
    } 
    return 0;
  }
  
  @Deprecated
  public static int hashStackList(List<ItemStack> items) {
    int result = 0;
    for (ItemStack item : items)
      result = result * 31 + hashItemAndComponents(item); 
    return result;
  }
  
  public String toString() {
    return "" + getCount() + " " + getCount();
  }
  
  public void inventoryTick(Level level, Entity owner, EquipmentSlot slot) {
    if (this.popTime > 0)
      this.popTime--; 
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      getItem().inventoryTick(this, serverLevel, owner, slot);
    } 
  }
  
  public void onCraftedBy(Player player, int craftCount) {
    player.awardStat(Stats.ITEM_CRAFTED.get(getItem()), craftCount);
    getItem().onCraftedBy(this, player);
  }
  
  public void onCraftedBySystem(Level level) {
    getItem().onCraftedPostProcess(this, level);
  }
  
  public int getUseDuration(LivingEntity user) {
    return getItem().getUseDuration(this, user);
  }
  
  public ItemUseAnimation getUseAnimation() {
    return getItem().getUseAnimation(this);
  }
  
  public void releaseUsing(Level level, LivingEntity entity, int remainingTime) {
    ItemStack stackBeforeUsing = copy();
    if (getItem().releaseUsing(this, level, entity, remainingTime)) {
      ItemStack withSideEffects = applyAfterUseComponentSideEffects(entity, stackBeforeUsing);
      if (withSideEffects != this)
        entity.setItemInHand(entity.getUsedItemHand(), withSideEffects); 
    } 
  }
  
  public void causeUseVibration(Entity causer, Holder.Reference<GameEvent> event) {
    UseEffects useEffects = get(DataComponents.USE_EFFECTS);
    if (useEffects != null && useEffects.interactVibrations())
      causer.gameEvent(event); 
  }
  
  public boolean useOnRelease() {
    return getItem().useOnRelease(this);
  }
  
  public <T> T set(DataComponentType<T> type, T value) {
    return this.components.set(type, value);
  }
  
  public <T> T set(TypedDataComponent<T> value) {
    return this.components.set(value);
  }
  
  public <T> void copyFrom(DataComponentType<T> type, DataComponentGetter source) {
    set(type, source.get(type));
  }
  
  public <T, U> T update(DataComponentType<T> type, T defaultValue, U value, BiFunction<T, U, T> combiner) {
    return set(type, combiner.apply(getOrDefault(type, defaultValue), value));
  }
  
  public <T> T update(DataComponentType<T> type, T defaultValue, UnaryOperator<T> function) {
    T value = getOrDefault(type, defaultValue);
    return set(type, function.apply(value));
  }
  
  public <T> T remove(DataComponentType<? extends T> type) {
    return this.components.remove(type);
  }
  
  public void applyComponentsAndValidate(DataComponentPatch patch) {
    DataComponentPatch oldPatch = this.components.asPatch();
    this.components.applyPatch(patch);
    Optional<DataResult.Error<ItemStack>> validationError = validateStrict(this).error();
    if (validationError.isPresent()) {
      LOGGER.error("Failed to apply component patch '{}' to item: '{}'", patch, validationError.get().message());
      this.components.restorePatch(oldPatch);
    } 
  }
  
  public void applyComponents(DataComponentPatch patch) {
    this.components.applyPatch(patch);
  }
  
  public void applyComponents(DataComponentMap components) {
    this.components.setAll(components);
  }
  
  public Component getHoverName() {
    Component customName = getCustomName();
    if (customName != null)
      return customName; 
    return getItemName();
  }
  
  public Component getCustomName() {
    Component customName = get(DataComponents.CUSTOM_NAME);
    if (customName != null)
      return customName; 
    WrittenBookContent content = get(DataComponents.WRITTEN_BOOK_CONTENT);
    if (content != null) {
      String title = content.title().raw();
      if (!StringUtil.isBlank(title))
        return Component.literal(title); 
    } 
    return null;
  }
  
  public Component getItemName() {
    return getItem().getName(this);
  }
  
  public Component getStyledHoverName() {
    MutableComponent hoverName = Component.empty().append(getHoverName()).withStyle(getRarity().color());
    if (has(DataComponents.CUSTOM_NAME))
      hoverName.withStyle(ChatFormatting.ITALIC); 
    return hoverName;
  }
  
  public <T extends net.minecraft.world.item.component.TooltipProvider> void addToTooltip(DataComponentType<T> type, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> consumer, TooltipFlag flag) {
    T component = get(type);
    if (component != null && display.shows(type))
      component.addToTooltip(context, consumer, flag, this.components); 
  }
  
  public List<Component> getTooltipLines(Item.TooltipContext context, Player player, TooltipFlag tooltipFlag) {
    TooltipDisplay display = getOrDefault(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT);
    if (!tooltipFlag.isCreative() && display.hideTooltip()) {
      boolean shouldPrintOpWarning = getItem().shouldPrintOpWarning(this, player);
      return shouldPrintOpWarning ? OP_NBT_WARNING : List.<Component>of();
    } 
    List<Component> lines = Lists.newArrayList();
    lines.add(getStyledHoverName());
    Objects.requireNonNull(lines);
    addDetailsToTooltip(context, display, player, tooltipFlag, lines::add);
    return lines;
  }
  
  public void addDetailsToTooltip(Item.TooltipContext context, TooltipDisplay display, Player player, TooltipFlag tooltipFlag, Consumer<Component> builder) {
    getItem().appendHoverText(this, context, display, builder, tooltipFlag);
    addToTooltip(DataComponents.TROPICAL_FISH_PATTERN, context, display, builder, tooltipFlag);
    addToTooltip(DataComponents.INSTRUMENT, context, display, builder, tooltipFlag);
    addToTooltip(DataComponents.MAP_ID, context, display, builder, tooltipFlag);
    addToTooltip(DataComponents.BEES, context, display, builder, tooltipFlag);
    addToTooltip(DataComponents.CONTAINER_LOOT, context, display, builder, tooltipFlag);
    addToTooltip(DataComponents.CONTAINER, context, display, builder, tooltipFlag);
    addToTooltip(DataComponents.BANNER_PATTERNS, context, display, builder, tooltipFlag);
    addToTooltip(DataComponents.POT_DECORATIONS, context, display, builder, tooltipFlag);
    addToTooltip(DataComponents.WRITTEN_BOOK_CONTENT, context, display, builder, tooltipFlag);
    addToTooltip(DataComponents.CHARGED_PROJECTILES, context, display, builder, tooltipFlag);
    addToTooltip(DataComponents.FIREWORKS, context, display, builder, tooltipFlag);
    addToTooltip(DataComponents.FIREWORK_EXPLOSION, context, display, builder, tooltipFlag);
    addToTooltip(DataComponents.POTION_CONTENTS, context, display, builder, tooltipFlag);
    addToTooltip(DataComponents.JUKEBOX_PLAYABLE, context, display, builder, tooltipFlag);
    addToTooltip(DataComponents.TRIM, context, display, builder, tooltipFlag);
    addToTooltip(DataComponents.STORED_ENCHANTMENTS, context, display, builder, tooltipFlag);
    addToTooltip(DataComponents.ENCHANTMENTS, context, display, builder, tooltipFlag);
    addToTooltip(DataComponents.DYED_COLOR, context, display, builder, tooltipFlag);
    addToTooltip(DataComponents.PROFILE, context, display, builder, tooltipFlag);
    addToTooltip(DataComponents.LORE, context, display, builder, tooltipFlag);
    addToTooltip(DataComponents.SULFUR_CUBE_CONTENT, context, display, builder, tooltipFlag);
    addAttributeTooltips(builder, display, player);
    addUnitComponentToTooltip(DataComponents.INTANGIBLE_PROJECTILE, INTANGIBLE_TOOLTIP, display, builder);
    addUnitComponentToTooltip(DataComponents.UNBREAKABLE, UNBREAKABLE_TOOLTIP, display, builder);
    addToTooltip(DataComponents.OMINOUS_BOTTLE_AMPLIFIER, context, display, builder, tooltipFlag);
    addToTooltip(DataComponents.SUSPICIOUS_STEW_EFFECTS, context, display, builder, tooltipFlag);
    addToTooltip(DataComponents.BLOCK_STATE, context, display, builder, tooltipFlag);
    addToTooltip(DataComponents.ENTITY_DATA, context, display, builder, tooltipFlag);
    if ((is(Items.SPAWNER) || is(Items.TRIAL_SPAWNER)) && display.shows(DataComponents.BLOCK_ENTITY_DATA)) {
      TypedEntityData<BlockEntityType<?>> blockEntityData = get(DataComponents.BLOCK_ENTITY_DATA);
      Spawner.appendHoverText(blockEntityData, builder, "SpawnData");
    } 
    AdventureModePredicate canBreak = get(DataComponents.CAN_BREAK);
    if (canBreak != null && display.shows(DataComponents.CAN_BREAK)) {
      builder.accept(CommonComponents.EMPTY);
      builder.accept(AdventureModePredicate.CAN_BREAK_HEADER);
      canBreak.addToTooltip(builder);
    } 
    AdventureModePredicate canPlaceOn = get(DataComponents.CAN_PLACE_ON);
    if (canPlaceOn != null && display.shows(DataComponents.CAN_PLACE_ON)) {
      builder.accept(CommonComponents.EMPTY);
      builder.accept(AdventureModePredicate.CAN_PLACE_HEADER);
      canPlaceOn.addToTooltip(builder);
    } 
    if (tooltipFlag.isAdvanced()) {
      if (isDamaged() && display.shows(DataComponents.DAMAGE))
        builder.accept(Component.translatable("item.durability", new Object[] { getMaxDamage() - getDamageValue(), getMaxDamage() })); 
      builder.accept(Component.literal(BuiltInRegistries.ITEM.getKey(getItem()).toString()).withStyle(ChatFormatting.DARK_GRAY));
      int count = this.components.size();
      if (count > 0)
        builder.accept(Component.translatable("item.components", new Object[] { count }).withStyle(ChatFormatting.DARK_GRAY)); 
    } 
    if (player != null && !getItem().isEnabled(player.level().enabledFeatures()))
      builder.accept(DISABLED_ITEM_TOOLTIP); 
    boolean shouldPrintOpWarning = getItem().shouldPrintOpWarning(this, player);
    if (shouldPrintOpWarning)
      OP_NBT_WARNING.forEach(builder); 
  }
  
  private void addUnitComponentToTooltip(DataComponentType<?> dataComponentType, Component component, TooltipDisplay display, Consumer<Component> builder) {
    if (has(dataComponentType) && display.shows(dataComponentType))
      builder.accept(component); 
  }
  
  private void addAttributeTooltips(Consumer<Component> consumer, TooltipDisplay display, Player player) {
    if (!display.shows(DataComponents.ATTRIBUTE_MODIFIERS))
      return; 
    for (EquipmentSlotGroup slot : EquipmentSlotGroup.values()) {
      MutableBoolean first = new MutableBoolean(true);
      forEachModifier(slot, (attribute, modifier, tooltip) -> {
            if (tooltip == ItemAttributeModifiers.Display.hidden())
              return; 
            if (first.isTrue()) {
              consumer.accept(CommonComponents.EMPTY);
              consumer.accept(Component.translatable("item.modifiers." + slot.getSerializedName()).withStyle(ChatFormatting.GRAY));
              first.setFalse();
            } 
            tooltip.apply(consumer, player, attribute, modifier);
          });
    } 
  }
  
  public boolean hasFoil() {
    Boolean enchantmentGlintOverride = get(DataComponents.ENCHANTMENT_GLINT_OVERRIDE);
    if (enchantmentGlintOverride != null)
      return enchantmentGlintOverride; 
    return getItem().isFoil(this);
  }
  
  public Rarity getRarity() {
    Rarity baseRarity = getOrDefault(DataComponents.RARITY, Rarity.COMMON);
    if (!isEnchanted())
      return baseRarity; 
    switch (baseRarity) {
      case COMMON:
      case UNCOMMON:
      
      case RARE:
      
      default:
        break;
    } 
    return 

      
      baseRarity;
  }
  
  public boolean isEnchantable() {
    if (!has(DataComponents.ENCHANTABLE))
      return false; 
    ItemEnchantments enchantments = get(DataComponents.ENCHANTMENTS);
    return (enchantments != null && enchantments.isEmpty());
  }
  
  public void enchant(Holder<Enchantment> enchantment, int level) {
    EnchantmentHelper.updateEnchantments(this, enchantments -> enchantments.upgrade(enchantment, level));
  }
  
  public boolean isEnchanted() {
    return !getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY).isEmpty();
  }
  
  public ItemEnchantments getEnchantments() {
    return getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
  }
  
  public void forEachModifier(EquipmentSlotGroup slot, TriConsumer<Holder<Attribute>, AttributeModifier, ItemAttributeModifiers.Display> consumer) {
    ItemAttributeModifiers modifiers = getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
    modifiers.forEach(slot, consumer);
    EnchantmentHelper.forEachModifier(this, slot, (a, b) -> consumer.accept(a, b, ItemAttributeModifiers.Display.attributeModifiers()));
  }
  
  public void forEachModifier(EquipmentSlot slot, BiConsumer<Holder<Attribute>, AttributeModifier> consumer) {
    ItemAttributeModifiers modifiers = getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
    modifiers.forEach(slot, consumer);
    EnchantmentHelper.forEachModifier(this, slot, consumer);
  }
  
  public Component getDisplayName() {
    MutableComponent hoverName = Component.empty().append(getHoverName());
    if (has(DataComponents.CUSTOM_NAME))
      hoverName.withStyle(ChatFormatting.ITALIC); 
    MutableComponent result = ComponentUtils.wrapInSquareBrackets(hoverName);
    if (!isEmpty())
      result.withStyle(getRarity().color()).withStyle((UnaryOperator<Style>)(s -> s.withHoverEvent(new HoverEvent.ShowItem(ItemStackTemplate.fromNonEmptyStack(this))))); 
    return result;
  }
  
  public SwingAnimation getSwingAnimation() {
    return getOrDefault(DataComponents.SWING_ANIMATION, SwingAnimation.DEFAULT);
  }
  
  public boolean canPlaceOnBlockInAdventureMode(BlockInWorld blockInWorld) {
    AdventureModePredicate canPlaceOn = get(DataComponents.CAN_PLACE_ON);
    return (canPlaceOn != null && canPlaceOn.test(blockInWorld));
  }
  
  public boolean canBreakBlockInAdventureMode(BlockInWorld blockInWorld) {
    AdventureModePredicate canBreak = get(DataComponents.CAN_BREAK);
    return (canBreak != null && canBreak.test(blockInWorld));
  }
  
  public int getPopTime() {
    return this.popTime;
  }
  
  public void setPopTime(int popTime) {
    this.popTime = popTime;
  }
  
  public int getCount() {
    return isEmpty() ? 0 : this.count;
  }
  
  public int count() {
    return getCount();
  }
  
  public void setCount(int count) {
    this.count = count;
  }
  
  public void limitSize(int maxStackSize) {
    if (!isEmpty() && getCount() > maxStackSize)
      setCount(maxStackSize); 
  }
  
  public void grow(int amount) {
    setCount(getCount() + amount);
  }
  
  public void shrink(int amount) {
    grow(-amount);
  }
  
  public void consume(int amount, LivingEntity owner) {
    if (owner == null || !owner.hasInfiniteMaterials())
      shrink(amount); 
  }
  
  public ItemStack consumeAndReturn(int amount, LivingEntity owner) {
    ItemStack split = copyWithCount(amount);
    consume(amount, owner);
    return split;
  }
  
  public void onUseTick(Level level, LivingEntity livingEntity, int ticksRemaining) {
    Consumable consumable = get(DataComponents.CONSUMABLE);
    if (consumable != null && consumable.shouldEmitParticlesAndSounds(ticksRemaining))
      consumable.emitParticlesAndSounds(livingEntity.getRandom(), livingEntity, this, 5); 
    KineticWeapon kineticWeapon = get(DataComponents.KINETIC_WEAPON);
    if (kineticWeapon != null && !level.isClientSide()) {
      kineticWeapon.damageEntities(this, ticksRemaining, livingEntity, livingEntity.getUsedItemHand().asEquipmentSlot());
      return;
    } 
    getItem().onUseTick(level, livingEntity, this, ticksRemaining);
  }
  
  public void onDestroyed(ItemEntity itemEntity) {
    getItem().onDestroyed(itemEntity);
  }
  
  public boolean canBeHurtBy(DamageSource source) {
    DamageResistant damageResistant = get(DataComponents.DAMAGE_RESISTANT);
    return (damageResistant == null || !damageResistant.isResistantTo(source));
  }
  
  public boolean isValidRepairItem(ItemStack repairItem) {
    Repairable repairable = get(DataComponents.REPAIRABLE);
    return (repairable != null && repairable.isValidRepairItem(repairItem));
  }
  
  public boolean canDestroyBlock(BlockState state, Level level, BlockPos pos, Player player) {
    return getItem().canDestroyBlock(this, state, level, pos, player);
  }
  
  public DamageSource getDamageSource(LivingEntity attacker) {
    Objects.requireNonNull(attacker);
    return Optional.<Holder>ofNullable(get(DataComponents.DAMAGE_TYPE)).map(type -> new DamageSource(type, attacker)).or(() -> Optional.ofNullable(getItem().getItemDamageSource(attacker))).orElseGet(attacker::createDamageSource);
  }
}
