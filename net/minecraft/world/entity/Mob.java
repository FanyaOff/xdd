package net.minecraft.world.entity;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.collect.Maps;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Vec3i;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.VisibleForDebug;
import net.minecraft.util.debug.DebugBrainDump;
import net.minecraft.util.debug.DebugGoalInfo;
import net.minecraft.util.debug.DebugPathInfo;
import net.minecraft.util.debug.DebugSubscriptions;
import net.minecraft.util.debug.DebugValueSource;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.Container;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.ai.control.JumpControl;
import net.minecraft.world.entity.ai.control.LookControl;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.sensing.Sensing;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.component.AttackRange;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.UseRemainder;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.enchantment.providers.VanillaEnchantmentProviders;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.ticks.ContainerSingleItem;

public abstract class Mob extends LivingEntity implements Targeting, EquipmentUser, Leashable {
  private static final EntityDataAccessor<Byte> DATA_MOB_FLAGS_ID = SynchedEntityData.defineId(Mob.class, EntityDataSerializers.BYTE);
  
  private static final int MOB_FLAG_NO_AI = 1;
  
  private static final int MOB_FLAG_LEFTHANDED = 2;
  
  private static final int MOB_FLAG_AGGRESSIVE = 4;
  
  protected static final int PICKUP_REACH = 1;
  
  private static final Vec3i ITEM_PICKUP_REACH = new Vec3i(1, 0, 1);
  
  private static final List<EquipmentSlot> EQUIPMENT_POPULATION_ORDER = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
  
  public static final float MAX_WEARING_ARMOR_CHANCE = 0.15F;
  
  public static final float WEARING_ARMOR_UPGRADE_MATERIAL_CHANCE = 0.1087F;
  
  public static final float WEARING_ARMOR_UPGRADE_MATERIAL_ATTEMPTS = 3.0F;
  
  public static final float MAX_PICKUP_LOOT_CHANCE = 0.55F;
  
  public static final float MAX_ENCHANTED_ARMOR_CHANCE = 0.5F;
  
  public static final float MAX_ENCHANTED_WEAPON_CHANCE = 0.25F;
  
  public static final int UPDATE_GOAL_SELECTOR_EVERY_N_TICKS = 2;
  
  private static final double DEFAULT_ATTACK_REACH = Math.sqrt(2.0399999618530273D) - 0.6000000238418579D;
  
  private static final boolean DEFAULT_CAN_PICK_UP_LOOT = false;
  
  private static final boolean DEFAULT_PERSISTENCE_REQUIRED = false;
  
  private static final boolean DEFAULT_LEFT_HANDED = false;
  
  private static final boolean DEFAULT_NO_AI = false;
  
  protected static final Identifier RANDOM_SPAWN_BONUS_ID = Identifier.withDefaultNamespace("random_spawn_bonus");
  
  public static final String TAG_DROP_CHANCES = "drop_chances";
  
  public static final String TAG_LEFT_HANDED = "LeftHanded";
  
  public static final String TAG_CAN_PICK_UP_LOOT = "CanPickUpLoot";
  
  public static final String TAG_NO_AI = "NoAI";
  
  public static final String TAG_PERSISTENCE_REQUIRED = "PersistenceRequired";
  
  public int ambientSoundTime;
  
  protected int xpReward;
  
  protected LookControl lookControl;
  
  protected MoveControl moveControl;
  
  protected JumpControl jumpControl;
  
  private final BodyRotationControl bodyRotationControl;
  
  protected PathNavigation navigation;
  
  protected final GoalSelector goalSelector;
  
  protected final GoalSelector targetSelector;
  
  private LivingEntity target;
  
  private final Sensing sensing;
  
  private DropChances dropChances = DropChances.DEFAULT;
  
  private boolean canPickUpLoot = false;
  
  private boolean persistenceRequired = false;
  
  private final Map<PathType, Float> pathfindingMalus = Maps.newEnumMap(PathType.class);
  
  private Optional<ResourceKey<LootTable>> lootTable = Optional.empty();
  
  private long lootTableSeed;
  
  private Leashable.LeashData leashData;
  
  private BlockPos homePosition = BlockPos.ZERO;
  
  private int homeRadius = -1;
  
  protected Mob(EntityType<? extends Mob> type, Level level) {
    super((EntityType)type, level);
    this.goalSelector = new GoalSelector();
    this.targetSelector = new GoalSelector();
    this.lookControl = new LookControl(this);
    this.moveControl = new MoveControl(this);
    this.jumpControl = new JumpControl(this);
    this.bodyRotationControl = createBodyControl();
    this.navigation = createNavigation(level);
    this.sensing = new Sensing(this);
    if (level instanceof ServerLevel)
      registerGoals(); 
  }
  
  protected void registerGoals() {}
  
  public static AttributeSupplier.Builder createMobAttributes() {
    return LivingEntity.createLivingAttributes()
      .add(Attributes.FOLLOW_RANGE, 16.0D);
  }
  
  protected PathNavigation createNavigation(Level level) {
    return new GroundPathNavigation(this, level);
  }
  
  protected boolean shouldPassengersInheritMalus() {
    return false;
  }
  
  public float getPathfindingMalus(PathType pathType) {
    assert false : "Decompilation failed at line #203 -> offsets [0]";
    assert false : "Decompilation failed at line #204 -> offsets [27]";
    assert false : "Decompilation failed at line #206 -> offsets [32]";
    assert false : "Decompilation failed at line #209 -> offsets [34]";
    assert false : "Decompilation failed at line #210 -> offsets [48]";
  }
  
  public void setPathfindingMalus(PathType pathType, float cost) {
    this.pathfindingMalus.put(pathType, Float.valueOf(cost));
  }
  
  public void onPathfindingStart() {}
  
  public void onPathfindingDone() {}
  
  protected BodyRotationControl createBodyControl() {
    return new BodyRotationControl(this);
  }
  
  public LookControl getLookControl() {
    return this.lookControl;
  }
  
  public MoveControl getMoveControl() {
    Entity entity = getControlledVehicle();
    if (entity instanceof Mob) {
      Mob riding = (Mob)entity;
      return riding.getMoveControl();
    } 
    return this.moveControl;
  }
  
  public JumpControl getJumpControl() {
    return this.jumpControl;
  }
  
  public PathNavigation getNavigation() {
    Entity entity = getControlledVehicle();
    if (entity instanceof Mob) {
      Mob riding = (Mob)entity;
      return riding.getNavigation();
    } 
    return this.navigation;
  }
  
  public LivingEntity getControllingPassenger() {
    Entity firstPassenger = getFirstPassenger();
    if (!isNoAi() && firstPassenger instanceof Mob) {
      Mob passenger = (Mob)firstPassenger;
      if (firstPassenger.canControlVehicle())
        return passenger; 
    } 
    return null;
  }
  
  public Sensing getSensing() {
    return this.sensing;
  }
  
  public LivingEntity getTarget() {
    return asValidTarget(this.target);
  }
  
  public LivingEntity getTargetUnchecked() {
    return this.target;
  }
  
  protected LivingEntity asValidTarget(LivingEntity target) {
    if (target instanceof Player) {
      Player player = (Player)target;
      if (player.isCreative() || player.isSpectator())
        return null; 
    } 
    if (target != null && !canAttack(target))
      return null; 
    return target;
  }
  
  protected final LivingEntity getTargetFromBrain() {
    return asValidTarget(getBrain().<LivingEntity>getMemory(MemoryModuleType.ATTACK_TARGET).orElse(null));
  }
  
  public void setTarget(LivingEntity target) {
    this.target = asValidTarget(target);
  }
  
  public boolean canAttack(LivingEntity target) {
    return (!target.is(EntityTypes.GHAST) && super.canAttack(target));
  }
  
  public boolean canUseNonMeleeWeapon(ItemStack item) {
    return false;
  }
  
  public void ate() {
    gameEvent(GameEvent.EAT);
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    super.defineSynchedData(entityData);
    entityData.define(DATA_MOB_FLAGS_ID, Byte.valueOf((byte)0));
  }
  
  public int getAmbientSoundInterval() {
    return 80;
  }
  
  public void playAmbientSound() {
    makeSound(getAmbientSound());
  }
  
  public void baseTick() {
    super.baseTick();
    ProfilerFiller profiler = Profiler.get();
    profiler.push("mobBaseTick");
    if (isAlive() && this.random.nextInt(1000) < this.ambientSoundTime++) {
      resetAmbientSoundTime();
      playAmbientSound();
    } 
    profiler.pop();
  }
  
  protected void playHurtSound(DamageSource source) {
    resetAmbientSoundTime();
    super.playHurtSound(source);
  }
  
  private void resetAmbientSoundTime() {
    this.ambientSoundTime = -getAmbientSoundInterval();
  }
  
  protected int getBaseExperienceReward(ServerLevel level) {
    if (this.xpReward > 0) {
      int result = this.xpReward;
      for (EquipmentSlot slot : EquipmentSlot.VALUES) {
        if (!slot.canIncreaseExperience())
          continue; 
        ItemStack item = getItemBySlot(slot);
        if (!item.isEmpty() && this.dropChances.byEquipment(slot) <= 1.0F)
          result += 1 + this.random.nextInt(3); 
      } 
      return result;
    } 
    return this.xpReward;
  }
  
  public void spawnAnim() {
    if (level().isClientSide()) {
      makePoofParticles();
    } else {
      level().broadcastEntityEvent(this, (byte)20);
    } 
  }
  
  public void handleEntityEvent(byte id) {
    if (id == 20) {
      spawnAnim();
    } else {
      super.handleEntityEvent(id);
    } 
  }
  
  public void tick() {
    super.tick();
    if (!level().isClientSide() && 
      this.tickCount % 5 == 0)
      updateControlFlags(); 
  }
  
  protected void updateControlFlags() {
    boolean noController = !(getControllingPassenger() instanceof Mob);
    boolean notInBoat = !(getVehicle() instanceof net.minecraft.world.entity.vehicle.boat.AbstractBoat);
    this.goalSelector.setControlFlag(Goal.Flag.MOVE, noController);
    this.goalSelector.setControlFlag(Goal.Flag.JUMP, (noController && notInBoat));
    this.goalSelector.setControlFlag(Goal.Flag.LOOK, noController);
  }
  
  protected void tickHeadTurn(float yBodyRotT) {
    this.bodyRotationControl.clientTick();
  }
  
  protected SoundEvent getAmbientSound() {
    return null;
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    output.putBoolean("CanPickUpLoot", canPickUpLoot());
    output.putBoolean("PersistenceRequired", this.persistenceRequired);
    if (!this.dropChances.equals(DropChances.DEFAULT))
      output.store("drop_chances", DropChances.CODEC, this.dropChances); 
    writeLeashData(output, this.leashData);
    if (hasHome()) {
      output.putInt("home_radius", this.homeRadius);
      output.store("home_pos", BlockPos.CODEC, this.homePosition);
    } 
    output.putBoolean("LeftHanded", isLeftHanded());
    this.lootTable.ifPresent(lootTable -> output.store("DeathLootTable", LootTable.KEY_CODEC, lootTable));
    if (this.lootTableSeed != 0L)
      output.putLong("DeathLootTableSeed", this.lootTableSeed); 
    if (isNoAi())
      output.putBoolean("NoAI", isNoAi()); 
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    setCanPickUpLoot(input.getBooleanOr("CanPickUpLoot", false));
    this.persistenceRequired = input.getBooleanOr("PersistenceRequired", false);
    this.dropChances = input.<DropChances>read("drop_chances", DropChances.CODEC).orElse(DropChances.DEFAULT);
    readLeashData(input);
    this.homeRadius = input.getIntOr("home_radius", -1);
    if (this.homeRadius >= 0)
      this.homePosition = input.<BlockPos>read("home_pos", BlockPos.CODEC).orElse(BlockPos.ZERO); 
    setLeftHanded(input.getBooleanOr("LeftHanded", false));
    this.lootTable = input.read("DeathLootTable", LootTable.KEY_CODEC);
    this.lootTableSeed = input.getLongOr("DeathLootTableSeed", 0L);
    setNoAi(input.getBooleanOr("NoAI", false));
  }
  
  protected void dropFromLootTable(ServerLevel level, DamageSource source, boolean playerKilled) {
    super.dropFromLootTable(level, source, playerKilled);
    this.lootTable = Optional.empty();
  }
  
  public final Optional<ResourceKey<LootTable>> getLootTable() {
    if (this.lootTable.isPresent())
      return this.lootTable; 
    return super.getLootTable();
  }
  
  public long getLootTableSeed() {
    return this.lootTableSeed;
  }
  
  public void setZza(float zza) {
    this.zza = zza;
  }
  
  public void setYya(float yya) {
    this.yya = yya;
  }
  
  public void setXxa(float xxa) {
    this.xxa = xxa;
  }
  
  public void setSpeed(float speed) {
    super.setSpeed(speed);
    setZza(speed);
  }
  
  public void stopInPlace() {
    getNavigation().stop();
    setXxa(0.0F);
    setYya(0.0F);
    setSpeed(0.0F);
    setDeltaMovement(0.0D, 0.0D, 0.0D);
    resetAngularLeashMomentum();
  }
  
  public void aiStep() {
    super.aiStep();
    if (is(EntityTypeTags.BURN_IN_DAYLIGHT))
      burnUndead(); 
    ProfilerFiller profiler = Profiler.get();
    profiler.push("looting");
    Level level = level();
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      if (canPickUpLoot() && isAlive() && !this.dead && serverLevel.getGameRules().get(GameRules.MOB_GRIEFING)) {
        Vec3i pickupReach = getPickupReach();
        List<ItemEntity> entities = level().getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate((double)pickupReach.getX(), (double)pickupReach.getY(), (double)pickupReach.getZ()));
        for (ItemEntity entity : entities) {
          if (entity.isRemoved() || entity.getItem().isEmpty() || entity.hasPickUpDelay())
            continue; 
          if (wantsToPickUp(serverLevel, entity.getItem()))
            pickUpItem(serverLevel, entity); 
        } 
      } 
    } 
    profiler.pop();
  }
  
  protected EquipmentSlot sunProtectionSlot() {
    return EquipmentSlot.HEAD;
  }
  
  private void burnUndead() {
    if (!isAlive() || !isSunBurnTick())
      return; 
    EquipmentSlot slot = sunProtectionSlot();
    ItemStack sunBlocker = getItemBySlot(slot);
    if (!sunBlocker.isEmpty()) {
      if (sunBlocker.isDamageableItem()) {
        Item sunBlockerItem = sunBlocker.getItem();
        sunBlocker.setDamageValue(sunBlocker.getDamageValue() + this.random.nextInt(2));
        if (sunBlocker.getDamageValue() >= sunBlocker.getMaxDamage()) {
          onEquippedItemBroken(sunBlockerItem, slot);
          setItemSlot(slot, ItemStack.EMPTY);
        } 
      } 
      return;
    } 
    igniteForSeconds(8.0F);
  }
  
  private boolean isSunBurnTick() {
    if (!level().isClientSide() && level().environmentAttributes().getValue(EnvironmentAttributes.MONSTERS_BURN, position())) {
      float br = getLightLevelDependentMagicValue();
      BlockPos roundedPos = BlockPos.containing(getX(), getEyeY(), getZ());
      boolean isInNonBurnableBlock = (isInWaterOrRain() || this.isInPowderSnow || this.wasInPowderSnow);
      if (br > 0.5F && this.random.nextFloat() * 30.0F < (br - 0.4F) * 2.0F && !isInNonBurnableBlock && level().canSeeSky(roundedPos))
        return true; 
    } 
    return false;
  }
  
  protected Vec3i getPickupReach() {
    return ITEM_PICKUP_REACH;
  }
  
  protected void pickUpItem(ServerLevel level, ItemEntity entity) {
    ItemStack itemStack = entity.getItem();
    ItemStack equippedWithStack = equipItemIfPossible(level, itemStack.copy());
    if (!equippedWithStack.isEmpty()) {
      onItemPickup(entity);
      take(entity, equippedWithStack.getCount());
      itemStack.shrink(equippedWithStack.getCount());
      if (itemStack.isEmpty())
        entity.discard(); 
    } 
  }
  
  public ItemStack equipItemIfPossible(ServerLevel level, ItemStack itemStack) {
    EquipmentSlot slot = getEquipmentSlotForItem(itemStack);
    if (!isEquippableInSlot(itemStack, slot))
      return ItemStack.EMPTY; 
    ItemStack current = getItemBySlot(slot);
    boolean canReplace = canReplaceCurrentItem(itemStack, current, slot);
    if (slot.isArmor() && !canReplace) {
      slot = EquipmentSlot.MAINHAND;
      current = getItemBySlot(slot);
      canReplace = current.isEmpty();
    } 
    if (canReplace && canHoldItem(itemStack)) {
      double dropChance = (double)this.dropChances.byEquipment(slot);
      if (!current.isEmpty() && (double)Math.max(this.random.nextFloat() - 0.1F, 0.0F) < dropChance)
        spawnAtLocation(level, current); 
      ItemStack toEquip = slot.limit(itemStack);
      setItemSlotAndDropWhenKilled(slot, toEquip);
      this.persistenceRequired = true;
      return toEquip;
    } 
    return ItemStack.EMPTY;
  }
  
  protected void setItemSlotAndDropWhenKilled(EquipmentSlot slot, ItemStack itemStack) {
    setItemSlot(slot, itemStack);
    setGuaranteedDrop(slot);
  }
  
  protected boolean canShearEquipment(Player player) {
    return !isVehicle();
  }
  
  protected boolean attemptToShearEquipment(Player player, InteractionHand hand, ItemStack heldItem) {
    for (EquipmentSlot slot : EquipmentSlot.VALUES) {
      ItemStack itemStack = getItemBySlot(slot);
      Equippable equippable = itemStack.<Equippable>get(DataComponents.EQUIPPABLE);
      if (equippable != null && equippable.canBeSheared() && (!EnchantmentHelper.has(itemStack, EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE) || player.isCreative())) {
        shearItem(player, hand, heldItem, slot, itemStack);
        playSound(equippable.shearingSound().value());
        return true;
      } 
    } 
    return false;
  }
  
  protected void shearItem(Player player, InteractionHand hand, ItemStack heldItem, EquipmentSlot slot, ItemStack itemStackToShear) {
    heldItem.hurtAndBreak(1, player, hand.asEquipmentSlot());
    Vec3 equipmentSpawnOffset = getAttachments().getAverage(EntityAttachment.PASSENGER);
    setItemSlot(slot, ItemStack.EMPTY);
    gameEvent(GameEvent.SHEAR, player);
    Level level = level();
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      spawnAtLocation(serverLevel, itemStackToShear, equipmentSpawnOffset);
      CriteriaTriggers.PLAYER_SHEARED_EQUIPMENT.trigger((ServerPlayer)player, itemStackToShear, this);
    } 
  }
  
  public void setGuaranteedDrop(EquipmentSlot slot) {
    this.dropChances = this.dropChances.withGuaranteedDrop(slot);
  }
  
  protected boolean canReplaceCurrentItem(ItemStack newItemStack, ItemStack currentItemStack, EquipmentSlot slot) {
    if (currentItemStack.isEmpty())
      return true; 
    if (slot.isArmor())
      return compareArmor(newItemStack, currentItemStack, slot); 
    if (slot == EquipmentSlot.MAINHAND)
      return compareWeapons(newItemStack, currentItemStack, slot); 
    return false;
  }
  
  private boolean compareArmor(ItemStack newItemStack, ItemStack currentItemStack, EquipmentSlot slot) {
    if (EnchantmentHelper.has(currentItemStack, EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE))
      return false; 
    double newDefense = getApproximateAttributeWith(newItemStack, Attributes.ARMOR, slot);
    double oldDefense = getApproximateAttributeWith(currentItemStack, Attributes.ARMOR, slot);
    double newToughness = getApproximateAttributeWith(newItemStack, Attributes.ARMOR_TOUGHNESS, slot);
    double oldToughness = getApproximateAttributeWith(currentItemStack, Attributes.ARMOR_TOUGHNESS, slot);
    if (newDefense != oldDefense)
      return (newDefense > oldDefense); 
    if (newToughness != oldToughness)
      return (newToughness > oldToughness); 
    return canReplaceEqualItem(newItemStack, currentItemStack);
  }
  
  private boolean compareWeapons(ItemStack newItemStack, ItemStack currentItemStack, EquipmentSlot slot) {
    TagKey<Item> preferredWeaponType = getPreferredWeaponType();
    if (preferredWeaponType != null) {
      if (currentItemStack.is(preferredWeaponType) && !newItemStack.is(preferredWeaponType))
        return false; 
      if (!currentItemStack.is(preferredWeaponType) && newItemStack.is(preferredWeaponType))
        return true; 
    } 
    double newAttackDamage = getApproximateAttributeWith(newItemStack, Attributes.ATTACK_DAMAGE, slot);
    double oldAttackDamage = getApproximateAttributeWith(currentItemStack, Attributes.ATTACK_DAMAGE, slot);
    if (newAttackDamage != oldAttackDamage)
      return (newAttackDamage > oldAttackDamage); 
    return canReplaceEqualItem(newItemStack, currentItemStack);
  }
  
  private double getApproximateAttributeWith(ItemStack itemStack, Holder<Attribute> attribute, EquipmentSlot slot) {
    double baseValue = getAttributes().hasAttribute(attribute) ? getAttributeBaseValue(attribute) : 0.0D;
    ItemAttributeModifiers attributeModifiers = itemStack.<ItemAttributeModifiers>getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
    return attributeModifiers.compute(attribute, baseValue, slot);
  }
  
  public boolean canReplaceEqualItem(ItemStack newItemStack, ItemStack currentItemStack) {
    Set<Object2IntMap.Entry<Holder<Enchantment>>> currentEnchantments = currentItemStack.<ItemEnchantments>getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY).entrySet();
    Set<Object2IntMap.Entry<Holder<Enchantment>>> newEnchantments = newItemStack.<ItemEnchantments>getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY).entrySet();
    if (newEnchantments.size() != currentEnchantments.size())
      return (newEnchantments.size() > currentEnchantments.size()); 
    int newDamageValue = newItemStack.getDamageValue();
    int currentDamageValue = currentItemStack.getDamageValue();
    if (newDamageValue != currentDamageValue)
      return (newDamageValue < currentDamageValue); 
    return (newItemStack.has(DataComponents.CUSTOM_NAME) && !currentItemStack.has(DataComponents.CUSTOM_NAME));
  }
  
  public boolean canHoldItem(ItemStack itemStack) {
    return true;
  }
  
  public boolean wantsToPickUp(ServerLevel level, ItemStack itemStack) {
    return canHoldItem(itemStack);
  }
  
  public TagKey<Item> getPreferredWeaponType() {
    return null;
  }
  
  public boolean removeWhenFarAway(double distSqr) {
    return true;
  }
  
  public boolean requiresCustomPersistence() {
    return (isPassenger() || isLeashed());
  }
  
  public void checkDespawn() {
    if (level().getDifficulty() == Difficulty.PEACEFUL && !getType().isAllowedInPeaceful()) {
      discard();
      return;
    } 
    if (isPersistenceRequired() || requiresCustomPersistence()) {
      this.noActionTime = 0;
      return;
    } 
    Entity player = level().getNearestPlayer(this, -1.0D);
    if (player != null) {
      double distSqr = player.distanceToSqr(this);
      int instantDespawnDistance = getType().getCategory().getDespawnDistance();
      int despawnDistanceSqr = instantDespawnDistance * instantDespawnDistance;
      if (distSqr > (double)despawnDistanceSqr && removeWhenFarAway(distSqr))
        discard(); 
      int noDespawnDistance = getType().getCategory().getNoDespawnDistance();
      int noDespawnDistanceSqr = noDespawnDistance * noDespawnDistance;
      if (this.noActionTime > 600 && this.random.nextInt(800) == 0 && distSqr > (double)noDespawnDistanceSqr && removeWhenFarAway(distSqr)) {
        discard();
      } else if (distSqr < (double)noDespawnDistanceSqr) {
        this.noActionTime = 0;
      } 
    } 
  }
  
  protected final void serverAiStep() {
    this.noActionTime++;
    ProfilerFiller profiler = Profiler.get();
    profiler.push("sensing");
    this.sensing.tick();
    profiler.pop();
    int idBasedTickCount = this.tickCount + getId();
    if (idBasedTickCount % 2 == 0 || this.tickCount <= 1) {
      profiler.push("targetSelector");
      this.targetSelector.tick();
      profiler.pop();
      profiler.push("goalSelector");
      this.goalSelector.tick();
      profiler.pop();
    } else {
      profiler.push("targetSelector");
      this.targetSelector.tickRunningGoals(false);
      profiler.pop();
      profiler.push("goalSelector");
      this.goalSelector.tickRunningGoals(false);
      profiler.pop();
    } 
    profiler.push("navigation");
    this.navigation.tick();
    profiler.pop();
    profiler.push("mob tick");
    customServerAiStep((ServerLevel)level());
    profiler.pop();
    profiler.push("controls");
    profiler.push("move");
    this.moveControl.tick();
    profiler.popPush("look");
    this.lookControl.tick();
    profiler.popPush("jump");
    this.jumpControl.tick();
    profiler.pop();
    profiler.pop();
  }
  
  protected void customServerAiStep(ServerLevel level) {}
  
  public int getMaxHeadXRot() {
    return 40;
  }
  
  public int getMaxHeadYRot() {
    return 75;
  }
  
  protected void clampHeadRotationToBody() {
    float limit = (float)getMaxHeadYRot();
    float headYRot = getYHeadRot();
    float delta = Mth.wrapDegrees(this.yBodyRot - headYRot);
    float targetDelta = Mth.clamp(Mth.wrapDegrees(this.yBodyRot - headYRot), -limit, limit);
    float newHeadYRot = headYRot + delta - targetDelta;
    setYHeadRot(newHeadYRot);
  }
  
  public int getHeadRotSpeed() {
    return 10;
  }
  
  public void lookAt(Entity entity, float yMax, float xMax) {
    double yd;
    double xd = entity.getX() - getX();
    double zd = entity.getZ() - getZ();
    if (entity instanceof LivingEntity) {
      LivingEntity mob = (LivingEntity)entity;
      yd = mob.getEyeY() - getEyeY();
    } else {
      yd = ((entity.getBoundingBox()).minY + (entity.getBoundingBox()).maxY) / 2.0D - getEyeY();
    } 
    double sd = Math.sqrt(xd * xd + zd * zd);
    float yRotD = (float)(Mth.atan2(zd, xd) * 57.2957763671875D) - 90.0F;
    float xRotD = (float)-(Mth.atan2(yd, sd) * 57.2957763671875D);
    setXRot(rotlerp(getXRot(), xRotD, xMax));
    setYRot(rotlerp(getYRot(), yRotD, yMax));
  }
  
  private float rotlerp(float a, float b, float max) {
    float diff = Mth.wrapDegrees(b - a);
    if (diff > max)
      diff = max; 
    if (diff < -max)
      diff = -max; 
    return a + diff;
  }
  
  public static boolean checkMobSpawnRules(EntityType<? extends Mob> type, LevelAccessor level, EntitySpawnReason spawnReason, BlockPos pos, RandomSource random) {
    BlockPos below = pos.below();
    return (EntitySpawnReason.isSpawner(spawnReason) || level.getBlockState(below).isValidSpawn(level, below, type));
  }
  
  public boolean checkSpawnRules(LevelAccessor level, EntitySpawnReason spawnReason) {
    return true;
  }
  
  public boolean checkSpawnObstruction(LevelReader level) {
    return (!level.containsAnyLiquid(getBoundingBox()) && level.isUnobstructed(this));
  }
  
  public int getMaxSpawnClusterSize() {
    return 4;
  }
  
  public boolean isMaxGroupSizeReached(int groupSize) {
    return false;
  }
  
  public int getMaxFallDistance() {
    if (getTarget() == null)
      return getComfortableFallDistance(0.0F); 
    int sacrifice = (int)(getHealth() - getMaxHealth() * 0.33F);
    sacrifice -= (3 - level().getDifficulty().getId()) * 4;
    if (sacrifice < 0)
      sacrifice = 0; 
    return getComfortableFallDistance((float)sacrifice);
  }
  
  public ItemStack getBodyArmorItem() {
    return getItemBySlot(EquipmentSlot.BODY);
  }
  
  public boolean isSaddled() {
    return hasValidEquippableItemForSlot(EquipmentSlot.SADDLE);
  }
  
  public boolean isWearingBodyArmor() {
    return hasValidEquippableItemForSlot(EquipmentSlot.BODY);
  }
  
  private boolean hasValidEquippableItemForSlot(EquipmentSlot slot) {
    return (hasItemInSlot(slot) && isEquippableInSlot(getItemBySlot(slot), slot));
  }
  
  public Container createEquipmentSlotContainer(final EquipmentSlot slot) {
    return new ContainerSingleItem() {
        public ItemStack getTheItem() {
          return Mob.this.getItemBySlot(slot);
        }
        
        public void setTheItem(ItemStack itemStack) {
          Mob.this.setItemSlot(slot, itemStack);
          if (!itemStack.isEmpty()) {
            Mob.this.setGuaranteedDrop(slot);
            Mob.this.setPersistenceRequired();
          } 
        }
        
        public void setChanged() {}
        
        public boolean stillValid(Player player) {
          return (player.getVehicle() == Mob.this || player.isWithinEntityInteractionRange(Mob.this, 4.0D));
        }
      };
  }
  
  protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean killedByPlayer) {
    super.dropCustomDeathLoot(level, source, killedByPlayer);
    for (EquipmentSlot slot : EquipmentSlot.VALUES) {
      ItemStack itemStack = getItemBySlot(slot);
      float dropChance = this.dropChances.byEquipment(slot);
      if (dropChance == 0.0F)
        continue; 
      boolean preserve = this.dropChances.isPreserved(slot);
      Entity entity = source.getEntity();
      if (entity instanceof LivingEntity) {
        LivingEntity livingSource = (LivingEntity)entity;
        Level level1 = level();
        if (level1 instanceof ServerLevel) {
          ServerLevel serverLevel = (ServerLevel)level1;
          dropChance = EnchantmentHelper.processEquipmentDropChance(serverLevel, livingSource, source, dropChance);
        } 
      } 
      if (!itemStack.isEmpty() && 
        !EnchantmentHelper.has(itemStack, EnchantmentEffectComponents.PREVENT_EQUIPMENT_DROP) && (killedByPlayer || preserve) && 
        
        this.random.nextFloat() < dropChance) {
        if (!preserve && itemStack.isDamageableItem())
          itemStack.setDamageValue(itemStack.getMaxDamage() - this.random.nextInt(1 + this.random.nextInt(Math.max(itemStack.getMaxDamage() - 3, 1)))); 
        spawnAtLocation(level, itemStack);
        setItemSlot(slot, ItemStack.EMPTY);
      } 
    } 
  }
  
  public DropChances getDropChances() {
    return this.dropChances;
  }
  
  public void dropPreservedEquipment(ServerLevel level) {
    dropPreservedEquipment(level, stack -> true);
  }
  
  public Set<EquipmentSlot> dropPreservedEquipment(ServerLevel level, Predicate<ItemStack> shouldDrop) {
    Set<EquipmentSlot> slotsPreventedFromDropping = new HashSet<>();
    for (EquipmentSlot slot : EquipmentSlot.VALUES) {
      ItemStack itemStack = getItemBySlot(slot);
      if (itemStack.isEmpty())
        continue; 
      if (!shouldDrop.test(itemStack)) {
        slotsPreventedFromDropping.add(slot);
        continue;
      } 
      if (this.dropChances.isPreserved(slot)) {
        setItemSlot(slot, ItemStack.EMPTY);
        spawnAtLocation(level, itemStack);
      } 
    } 
    return slotsPreventedFromDropping;
  }
  
  private LootParams createEquipmentParams(ServerLevel serverLevel) {
    return new LootParams.Builder(serverLevel)
      .<Vec3>withParameter(LootContextParams.ORIGIN, position())
      .<Entity>withParameter(LootContextParams.THIS_ENTITY, this)
      .create(LootContextParamSets.EQUIPMENT);
  }
  
  public void equip(EquipmentTable equipment) {
    equip(equipment.lootTable(), equipment.slotDropChances());
  }
  
  public void equip(ResourceKey<LootTable> lootTable, Map<EquipmentSlot, Float> dropChances) {
    Level level = level();
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      equip(lootTable, createEquipmentParams(serverLevel), dropChances);
    } 
  }
  
  protected void populateDefaultEquipmentSlots(RandomSource random, DifficultyInstance difficulty) {
    if (random.nextFloat() < 0.15F * difficulty.getSpecialMultiplier()) {
      int armorType = random.nextInt(3);
      for (int i = 1; (float)i <= 3.0F; i++) {
        if (random.nextFloat() < 0.1087F)
          armorType++; 
      } 
      float partialChance = (level().getDifficulty() == Difficulty.HARD) ? 0.1F : 0.25F;
      boolean first = true;
      for (EquipmentSlot slot : EQUIPMENT_POPULATION_ORDER) {
        ItemStack itemStack = getItemBySlot(slot);
        if (!first && random.nextFloat() < partialChance)
          break; 
        first = false;
        if (itemStack.isEmpty()) {
          Item equip = getEquipmentForSlot(slot, armorType);
          if (equip != null)
            setItemSlot(slot, new ItemStack(equip)); 
        } 
      } 
    } 
  }
  
  public static Item getEquipmentForSlot(EquipmentSlot slot, int type) {
    switch (slot) {
      case HEAD:
        if (type == 0)
          return Items.LEATHER_HELMET; 
        if (type == 1)
          return Items.COPPER_HELMET; 
        if (type == 2)
          return Items.GOLDEN_HELMET; 
        if (type == 3)
          return Items.CHAINMAIL_HELMET; 
        if (type == 4)
          return Items.IRON_HELMET; 
        if (type == 5)
          return Items.DIAMOND_HELMET; 
      case CHEST:
        if (type == 0)
          return Items.LEATHER_CHESTPLATE; 
        if (type == 1)
          return Items.COPPER_CHESTPLATE; 
        if (type == 2)
          return Items.GOLDEN_CHESTPLATE; 
        if (type == 3)
          return Items.CHAINMAIL_CHESTPLATE; 
        if (type == 4)
          return Items.IRON_CHESTPLATE; 
        if (type == 5)
          return Items.DIAMOND_CHESTPLATE; 
      case LEGS:
        if (type == 0)
          return Items.LEATHER_LEGGINGS; 
        if (type == 1)
          return Items.COPPER_LEGGINGS; 
        if (type == 2)
          return Items.GOLDEN_LEGGINGS; 
        if (type == 3)
          return Items.CHAINMAIL_LEGGINGS; 
        if (type == 4)
          return Items.IRON_LEGGINGS; 
        if (type == 5)
          return Items.DIAMOND_LEGGINGS; 
      case FEET:
        if (type == 0)
          return Items.LEATHER_BOOTS; 
        if (type == 1)
          return Items.COPPER_BOOTS; 
        if (type == 2)
          return Items.GOLDEN_BOOTS; 
        if (type == 3)
          return Items.CHAINMAIL_BOOTS; 
        if (type == 4)
          return Items.IRON_BOOTS; 
        if (type == 5)
          return Items.DIAMOND_BOOTS; 
        break;
    } 
    return null;
  }
  
  protected void populateDefaultEquipmentEnchantments(ServerLevelAccessor level, RandomSource random, DifficultyInstance localDifficulty) {
    enchantSpawnedWeapon(level, random, localDifficulty);
    for (EquipmentSlot slot : EquipmentSlot.VALUES) {
      if (slot.getType() != EquipmentSlot.Type.HUMANOID_ARMOR)
        continue; 
      enchantSpawnedArmor(level, random, slot, localDifficulty);
    } 
  }
  
  protected void enchantSpawnedWeapon(ServerLevelAccessor level, RandomSource random, DifficultyInstance difficulty) {
    enchantSpawnedEquipment(level, EquipmentSlot.MAINHAND, random, 0.25F, difficulty);
  }
  
  protected void enchantSpawnedArmor(ServerLevelAccessor level, RandomSource random, EquipmentSlot slot, DifficultyInstance difficulty) {
    enchantSpawnedEquipment(level, slot, random, 0.5F, difficulty);
  }
  
  private void enchantSpawnedEquipment(ServerLevelAccessor level, EquipmentSlot slot, RandomSource random, float chance, DifficultyInstance difficulty) {
    ItemStack itemStack = getItemBySlot(slot);
    if (!itemStack.isEmpty() && random.nextFloat() < chance * difficulty.getSpecialMultiplier()) {
      EnchantmentHelper.enchantItemFromProvider(itemStack, level.registryAccess(), VanillaEnchantmentProviders.MOB_SPAWN_EQUIPMENT, difficulty, random);
      setItemSlot(slot, itemStack);
    } 
  }
  
  public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason, SpawnGroupData groupData) {
    RandomSource random = level.getRandom();
    AttributeInstance followRange = Objects.<AttributeInstance>requireNonNull(getAttribute(Attributes.FOLLOW_RANGE));
    if (!followRange.hasModifier(RANDOM_SPAWN_BONUS_ID))
      followRange.addPermanentModifier(new AttributeModifier(RANDOM_SPAWN_BONUS_ID, random.triangle(0.0D, 0.11485000000000001D), AttributeModifier.Operation.ADD_MULTIPLIED_BASE)); 
    setLeftHanded((random.nextFloat() < 0.05F));
    return groupData;
  }
  
  public void setPersistenceRequired() {
    this.persistenceRequired = true;
  }
  
  public void setDropChance(EquipmentSlot slot, float percent) {
    this.dropChances = this.dropChances.withEquipmentChance(slot, percent);
  }
  
  public boolean canPickUpLoot() {
    return this.canPickUpLoot;
  }
  
  public void setCanPickUpLoot(boolean canPickUpLoot) {
    this.canPickUpLoot = canPickUpLoot;
  }
  
  protected boolean canDispenserEquipIntoSlot(EquipmentSlot slot) {
    return canPickUpLoot();
  }
  
  public boolean isPersistenceRequired() {
    return this.persistenceRequired;
  }
  
  public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
    if (!isAlive())
      return InteractionResult.PASS; 
    InteractionResult interactionResult = checkAndHandleImportantInteractions(player, hand);
    if (interactionResult.consumesAction()) {
      gameEvent(GameEvent.ENTITY_INTERACT, player);
      return interactionResult;
    } 
    InteractionResult superReaction = super.interact(player, hand, location);
    if (superReaction != InteractionResult.PASS)
      return superReaction; 
    interactionResult = mobInteract(player, hand);
    if (interactionResult.consumesAction()) {
      gameEvent(GameEvent.ENTITY_INTERACT, player);
      return interactionResult;
    } 
    return InteractionResult.PASS;
  }
  
  private InteractionResult checkAndHandleImportantInteractions(Player player, InteractionHand hand) {
    ItemStack itemStack = player.getItemInHand(hand);
    if (itemStack.is(Items.NAME_TAG)) {
      InteractionResult nameTagInteractionResult = itemStack.interactLivingEntity(player, this, hand);
      if (nameTagInteractionResult.consumesAction())
        return nameTagInteractionResult; 
    } 
    if (itemStack.getItem() instanceof SpawnEggItem) {
      Level level = level();
      if (level instanceof ServerLevel) {
        ServerLevel serverLevel = (ServerLevel)level;
        Optional<Mob> offspring = SpawnEggItem.spawnOffspringFromSpawnEgg(player, this, (EntityType)getType(), serverLevel, position(), itemStack);
        offspring.ifPresent(mob -> onOffspringSpawnedFromEgg(player, mob));
        if (offspring.isEmpty())
          return InteractionResult.PASS; 
      } 
      return InteractionResult.SUCCESS_SERVER;
    } 
    return InteractionResult.PASS;
  }
  
  protected void onOffspringSpawnedFromEgg(Player spawner, Mob offspring) {}
  
  protected InteractionResult mobInteract(Player player, InteractionHand hand) {
    return InteractionResult.PASS;
  }
  
  protected void usePlayerItem(Player player, InteractionHand hand, ItemStack itemStack) {
    int beforeUseCount = itemStack.getCount();
    UseRemainder useRemainder = itemStack.<UseRemainder>get(DataComponents.USE_REMAINDER);
    itemStack.consume(1, player);
    if (useRemainder != null) {
      Objects.requireNonNull(player);
      ItemStack newHandStack = useRemainder.convertIntoRemainder(itemStack, beforeUseCount, player.hasInfiniteMaterials(), player::handleExtraItemsCreatedOnUse);
      player.setItemInHand(hand, newHandStack);
    } 
  }
  
  public boolean isWithinHome() {
    return isWithinHome(blockPosition());
  }
  
  public boolean isWithinHome(BlockPos pos) {
    if (this.homeRadius == -1)
      return true; 
    return (this.homePosition.distSqr(pos) < (double)(this.homeRadius * this.homeRadius));
  }
  
  public boolean isWithinHome(Vec3 pos) {
    if (this.homeRadius == -1)
      return true; 
    return (this.homePosition.distToCenterSqr(pos) < (double)(this.homeRadius * this.homeRadius));
  }
  
  public void setHomeTo(BlockPos newCenter, int radius) {
    this.homePosition = newCenter;
    this.homeRadius = radius;
  }
  
  public BlockPos getHomePosition() {
    return this.homePosition;
  }
  
  public int getHomeRadius() {
    return this.homeRadius;
  }
  
  public void clearHome() {
    this.homeRadius = -1;
  }
  
  public boolean hasHome() {
    return (this.homeRadius != -1);
  }
  
  public <T extends Mob> T convertTo(EntityType<T> entityType, ConversionParams params, EntitySpawnReason spawnReason, ConversionParams.AfterConversion<T> afterConversion) {
    if (isRemoved())
      return null; 
    T newMob = entityType.create(level(), spawnReason);
    if (newMob == null)
      return null; 
    params.type().convert(this, newMob, params);
    afterConversion.finalizeConversion(newMob);
    Level level = level();
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      serverLevel.addFreshEntity((Entity)newMob);
    } 
    if (params.type().shouldDiscardAfterConversion())
      discard(); 
    return newMob;
  }
  
  public <T extends Mob> T convertTo(EntityType<T> entityType, ConversionParams params, ConversionParams.AfterConversion<T> afterConversion) {
    return convertTo(entityType, params, EntitySpawnReason.CONVERSION, afterConversion);
  }
  
  public Leashable.LeashData getLeashData() {
    return this.leashData;
  }
  
  private void resetAngularLeashMomentum() {
    if (this.leashData != null)
      this.leashData.angularMomentum = 0.0D; 
  }
  
  public void setLeashData(Leashable.LeashData leashData) {
    this.leashData = leashData;
  }
  
  public void onLeashRemoved() {
    if (getLeashData() == null)
      clearHome(); 
  }
  
  public void leashTooFarBehaviour() {
    Leashable.super.leashTooFarBehaviour();
    this.goalSelector.disableControlFlag(Goal.Flag.MOVE);
  }
  
  public boolean canBeLeashed() {
    return !(this instanceof net.minecraft.world.entity.monster.Enemy);
  }
  
  public boolean startRiding(Entity entity, boolean force, boolean sendEventAndTriggers) {
    boolean result = super.startRiding(entity, force, sendEventAndTriggers);
    if (result && isLeashed())
      dropLeash(); 
    return result;
  }
  
  public boolean isEffectiveAi() {
    return (super.isEffectiveAi() && !isNoAi());
  }
  
  public void setNoAi(boolean flag) {
    byte val = this.entityData.get(DATA_MOB_FLAGS_ID);
    this.entityData.set(DATA_MOB_FLAGS_ID, Byte.valueOf(flag ? (byte)(val | 0x1) : (byte)(val & 0xFFFFFFFE)));
  }
  
  public void setLeftHanded(boolean flag) {
    byte val = this.entityData.get(DATA_MOB_FLAGS_ID);
    this.entityData.set(DATA_MOB_FLAGS_ID, Byte.valueOf(flag ? (byte)(val | 0x2) : (byte)(val & 0xFFFFFFFD)));
  }
  
  public void setAggressive(boolean flag) {
    byte val = this.entityData.get(DATA_MOB_FLAGS_ID);
    this.entityData.set(DATA_MOB_FLAGS_ID, Byte.valueOf(flag ? (byte)(val | 0x4) : (byte)(val & 0xFFFFFFFB)));
  }
  
  public boolean isNoAi() {
    return ((this.entityData.get(DATA_MOB_FLAGS_ID) & 0x1) != 0);
  }
  
  public boolean isLeftHanded() {
    return ((this.entityData.get(DATA_MOB_FLAGS_ID) & 0x2) != 0);
  }
  
  public boolean isAggressive() {
    return ((this.entityData.get(DATA_MOB_FLAGS_ID) & 0x4) != 0);
  }
  
  public void setBaby(boolean baby) {}
  
  public HumanoidArm getMainArm() {
    return isLeftHanded() ? HumanoidArm.LEFT : HumanoidArm.RIGHT;
  }
  
  public boolean isWithinMeleeAttackRange(LivingEntity target) {
    double maxRange, minRange;
    AttackRange attackRange = getActiveItem().<AttackRange>get(DataComponents.ATTACK_RANGE);
    if (attackRange == null) {
      maxRange = DEFAULT_ATTACK_REACH;
      minRange = 0.0D;
    } else {
      maxRange = (double)attackRange.effectiveMaxRange(this);
      minRange = (double)attackRange.effectiveMinRange(this);
    } 
    AABB hitbox = target.getHitbox();
    return (getAttackBoundingBox(maxRange).intersects(hitbox) && (minRange <= 0.0D || !getAttackBoundingBox(minRange).intersects(hitbox)));
  }
  
  protected AABB getAttackBoundingBox(double horizontalExpansion) {
    AABB aabb;
    Entity vehicle = getVehicle();
    if (vehicle != null) {
      AABB mountAabb = vehicle.getBoundingBox();
      AABB ownAabb = getBoundingBox();
      aabb = new AABB(Math.min(ownAabb.minX, mountAabb.minX), ownAabb.minY, Math.min(ownAabb.minZ, mountAabb.minZ), Math.max(ownAabb.maxX, mountAabb.maxX), ownAabb.maxY, Math.max(ownAabb.maxZ, mountAabb.maxZ));
    } else {
      aabb = getBoundingBox();
    } 
    return aabb.inflate(horizontalExpansion, 0.0D, horizontalExpansion);
  }
  
  public boolean doHurtTarget(ServerLevel level, Entity target) {
    float dmg = (float)getAttributeValue(Attributes.ATTACK_DAMAGE);
    ItemStack weaponItem = getWeaponItem();
    DamageSource damageSource = weaponItem.getDamageSource(this);
    dmg = EnchantmentHelper.modifyDamage(level, weaponItem, target, damageSource, dmg);
    dmg += weaponItem.getItem().getAttackDamageBonus(target, dmg, damageSource);
    Vec3 oldMovement = target.getDeltaMovement();
    boolean wasHurt = target.hurtServer(level, damageSource, dmg);
    if (wasHurt) {
      causeExtraKnockback(target, getKnockback(target, damageSource), oldMovement, damageSource, dmg);
      if (target instanceof LivingEntity) {
        LivingEntity livingTarget = (LivingEntity)target;
        weaponItem.hurtEnemy(livingTarget, this);
      } 
      EnchantmentHelper.doPostAttackEffects(level, target, damageSource);
      setLastHurtMob(target);
      playAttackSound();
    } 
    postPiercingAttack();
    return wasHurt;
  }
  
  protected void jumpInLiquid(TagKey<Fluid> type) {
    if (getNavigation().canFloat()) {
      super.jumpInLiquid(type);
    } else {
      setDeltaMovement(getDeltaMovement().add(0.0D, 0.3D, 0.0D));
    } 
  }
  
  @VisibleForTesting
  public void removeFreeWill() {
    removeAllGoals(goal -> true);
    getBrain().removeAllBehaviors();
  }
  
  @VisibleForDebug
  @VisibleForTesting
  public GoalSelector getGoalSelector() {
    return this.goalSelector;
  }
  
  public void removeAllGoals(Predicate<Goal> predicate) {
    this.goalSelector.removeAllGoals(predicate);
  }
  
  protected void removeAfterChangingDimensions() {
    super.removeAfterChangingDimensions();
    for (EquipmentSlot slot : EquipmentSlot.VALUES) {
      ItemStack itemStack = getItemBySlot(slot);
      if (!itemStack.isEmpty())
        itemStack.setCount(0); 
    } 
  }
  
  public ItemStack getPickResult() {
    return SpawnEggItem.byId(getType()).<ItemStack>map(ItemStack::new).orElse(null);
  }
  
  protected void onAttributeUpdated(Holder<Attribute> attribute) {
    super.onAttributeUpdated(attribute);
    if (attribute.is(Attributes.FOLLOW_RANGE) || attribute.is(Attributes.TEMPT_RANGE))
      getNavigation().updatePathfinderMaxVisitedNodes(); 
  }
  
  public void registerDebugValues(ServerLevel level, DebugValueSource.Registration registration) {
    registration.register(DebugSubscriptions.ENTITY_PATHS, () -> {
          Path path = getNavigation().getPath();
          if (path != null && path.debugData() != null)
            return new DebugPathInfo(path.copy(), getNavigation().getMaxDistanceToWaypoint()); 
          return null;
        });
    registration.register(DebugSubscriptions.GOAL_SELECTORS, () -> {
          Set<WrappedGoal> availableGoals = this.goalSelector.getAvailableGoals();
          List<DebugGoalInfo.DebugGoal> goalInfo = new ArrayList<>(availableGoals.size());
          availableGoals.forEach(goal -> 
              goalInfo.add(new DebugGoalInfo.DebugGoal(goal.getPriority(), goal.isRunning(), goal.getGoal().getClass().getSimpleName())));
          return new DebugGoalInfo(goalInfo);
        });
    if (!this.brain.isBrainDead())
      registration.register(DebugSubscriptions.BRAINS, () -> DebugBrainDump.takeBrainDump(level, this)); 
  }
  
  public float chargeSpeedModifier() {
    return 1.0F;
  }
}
