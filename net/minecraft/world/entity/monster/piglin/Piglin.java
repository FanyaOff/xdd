package net.minecraft.world.entity.monster.piglin;

import java.util.Collection;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.util.VisibleForDebug;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.entity.EntityAttachments;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.sensing.SensorType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.CrossbowAttackMob;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.InventoryCarrier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class Piglin extends AbstractPiglin implements CrossbowAttackMob, InventoryCarrier {
  private static final EntityDataAccessor<Boolean> DATA_BABY_ID = SynchedEntityData.defineId(Piglin.class, EntityDataSerializers.BOOLEAN);
  
  private static final EntityDataAccessor<Boolean> DATA_IS_CHARGING_CROSSBOW = SynchedEntityData.defineId(Piglin.class, EntityDataSerializers.BOOLEAN);
  
  private static final EntityDataAccessor<Boolean> DATA_IS_DANCING = SynchedEntityData.defineId(Piglin.class, EntityDataSerializers.BOOLEAN);
  
  private static final Identifier SPEED_MODIFIER_BABY_ID = Identifier.withDefaultNamespace("baby");
  
  private static final AttributeModifier SPEED_MODIFIER_BABY = new AttributeModifier(SPEED_MODIFIER_BABY_ID, 0.20000000298023224D, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
  
  private static final int MAX_HEALTH = 16;
  
  private static final float MOVEMENT_SPEED_WHEN_FIGHTING = 0.35F;
  
  private static final int ATTACK_DAMAGE = 5;
  
  private static final float CHANCE_OF_WEARING_EACH_ARMOUR_ITEM = 0.1F;
  
  private static final int MAX_PASSENGERS_ON_ONE_HOGLIN = 3;
  
  private static final float PROBABILITY_OF_SPAWNING_AS_BABY = 0.2F;
  
  private static final EntityDimensions BABY_DIMENSIONS = EntityDimensions.scalable(0.49F, 0.98F)
    .withEyeHeight(0.78F)
    .withAttachments(EntityAttachments.builder()
      .attach(EntityAttachment.VEHICLE, 0.0F, 0.1875F, 0.0F));
  
  private static final double PROBABILITY_OF_SPAWNING_WITH_CROSSBOW_INSTEAD_OF_SWORD = 0.5D;
  
  private static final boolean DEFAULT_IS_BABY = false;
  
  private static final boolean DEFAULT_CANNOT_HUNT = false;
  
  private static final int INVENTORY_SLOT_OFFSET = 300;
  
  private static final int INVENTORY_SIZE = 8;
  
  private final SimpleContainer inventory = new SimpleContainer(8);
  
  private boolean cannotHunt = false;
  
  private static final Brain.Provider<Piglin> BRAIN_PROVIDER = Brain.provider(
      List.of(MemoryModuleType.UNIVERSAL_ANGER, MemoryModuleType.ATE_RECENTLY, MemoryModuleType.SPEAR_FLEEING_TIME, MemoryModuleType.SPEAR_FLEEING_POSITION, MemoryModuleType.SPEAR_CHARGE_POSITION, MemoryModuleType.SPEAR_ENGAGE_TIME), 






      
      (Collection)List.of(SensorType.NEAREST_LIVING_ENTITIES, SensorType.NEAREST_PLAYERS, SensorType.NEAREST_ITEMS, SensorType.HURT_BY, SensorType.PIGLIN_SPECIFIC_SENSOR), PiglinAi::getActivities);
  
  public Piglin(EntityType<? extends AbstractPiglin> type, Level level) {
    super(type, level);
    this.xpReward = 5;
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    output.putBoolean("IsBaby", isBaby());
    output.putBoolean("CannotHunt", this.cannotHunt);
    writeInventoryToTag(output);
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    setBaby(input.getBooleanOr("IsBaby", false));
    setCannotHunt(input.getBooleanOr("CannotHunt", false));
    readInventoryFromTag(input);
  }
  
  @VisibleForDebug
  public SimpleContainer getInventory() {
    return this.inventory;
  }
  
  protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean killedByPlayer) {
    super.dropCustomDeathLoot(level, source, killedByPlayer);
    this.inventory.removeAllItems().forEach(itemStack -> spawnAtLocation(level, itemStack));
  }
  
  protected ItemStack addToInventory(ItemStack itemStack) {
    return this.inventory.addItem(itemStack);
  }
  
  protected boolean canAddToInventory(ItemStack itemStack) {
    return this.inventory.canAddItem(itemStack);
  }
  
  public SlotAccess getSlot(int slot) {
    int inventorySlot = slot - 300;
    if (inventorySlot >= 0 && inventorySlot < this.inventory.getContainerSize())
      return this.inventory.getSlot(inventorySlot); 
    return super.getSlot(slot);
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    super.defineSynchedData(entityData);
    entityData.define(DATA_BABY_ID, Boolean.valueOf(false));
    entityData.define(DATA_IS_CHARGING_CROSSBOW, Boolean.valueOf(false));
    entityData.define(DATA_IS_DANCING, Boolean.valueOf(false));
  }
  
  public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
    super.onSyncedDataUpdated(accessor);
    if (DATA_BABY_ID.equals(accessor))
      refreshDimensions(); 
  }
  
  public static AttributeSupplier.Builder createAttributes() {
    return Monster.createMonsterAttributes()
      .add(Attributes.MAX_HEALTH, 16.0D)
      .add(Attributes.MOVEMENT_SPEED, 0.3499999940395355D)
      .add(Attributes.ATTACK_DAMAGE, 5.0D);
  }
  
  public static boolean checkPiglinSpawnRules(EntityType<Piglin> type, LevelAccessor level, EntitySpawnReason spawnReason, BlockPos pos, RandomSource random) {
    return !level.getBlockState(pos.below()).is(Blocks.NETHER_WART_BLOCK);
  }
  
  public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason, SpawnGroupData groupData) {
    RandomSource random = level.getRandom();
    if (spawnReason != EntitySpawnReason.STRUCTURE)
      if (random.nextFloat() < 0.2F) {
        setBaby(true);
      } else if (isAdult()) {
        setItemSlot(EquipmentSlot.MAINHAND, createSpawnWeapon());
      }  
    PiglinAi.initMemories(this, level.getRandom());
    populateDefaultEquipmentSlots(random, difficulty);
    populateDefaultEquipmentEnchantments(level, random, difficulty);
    return super.finalizeSpawn(level, difficulty, spawnReason, groupData);
  }
  
  public boolean removeWhenFarAway(double distSqr) {
    return !isPersistenceRequired();
  }
  
  protected void populateDefaultEquipmentSlots(RandomSource random, DifficultyInstance difficulty) {
    if (isAdult()) {
      maybeWearArmor(EquipmentSlot.HEAD, new ItemStack(Items.GOLDEN_HELMET), random);
      maybeWearArmor(EquipmentSlot.CHEST, new ItemStack(Items.GOLDEN_CHESTPLATE), random);
      maybeWearArmor(EquipmentSlot.LEGS, new ItemStack(Items.GOLDEN_LEGGINGS), random);
      maybeWearArmor(EquipmentSlot.FEET, new ItemStack(Items.GOLDEN_BOOTS), random);
    } 
  }
  
  private void maybeWearArmor(EquipmentSlot slot, ItemStack itemStack, RandomSource random) {
    if (random.nextFloat() < 0.1F)
      setItemSlot(slot, itemStack); 
  }
  
  protected Brain<Piglin> makeBrain(Brain.Packed packedBrain) {
    return BRAIN_PROVIDER.makeBrain(this, packedBrain);
  }
  
  public Brain<Piglin> getBrain() {
    return (Brain)super.getBrain();
  }
  
  public InteractionResult mobInteract(Player player, InteractionHand hand) {
    InteractionResult interactionResult = super.mobInteract(player, hand);
    if (interactionResult.consumesAction())
      return interactionResult; 
    Level level = level();
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      return PiglinAi.mobInteract(serverLevel, this, player, hand);
    } 
    boolean canAdmire = (PiglinAi.canAdmire(this, player.getItemInHand(hand)) && getArmPose() != PiglinArmPose.ADMIRING_ITEM);
    return canAdmire ? InteractionResult.SUCCESS : InteractionResult.PASS;
  }
  
  public EntityDimensions getDefaultDimensions(Pose pose) {
    return isBaby() ? BABY_DIMENSIONS : super.getDefaultDimensions(pose);
  }
  
  public void setBaby(boolean baby) {
    getEntityData().set(DATA_BABY_ID, Boolean.valueOf(baby));
    if (!level().isClientSide()) {
      AttributeInstance speed = getAttribute(Attributes.MOVEMENT_SPEED);
      speed.removeModifier(SPEED_MODIFIER_BABY.id());
      if (baby)
        speed.addTransientModifier(SPEED_MODIFIER_BABY); 
    } 
  }
  
  public boolean isBaby() {
    return getEntityData().get(DATA_BABY_ID);
  }
  
  private void setCannotHunt(boolean cannotHunt) {
    this.cannotHunt = cannotHunt;
  }
  
  protected boolean canHunt() {
    return !this.cannotHunt;
  }
  
  protected void customServerAiStep(ServerLevel level) {
    ProfilerFiller profiler = Profiler.get();
    profiler.push("piglinBrain");
    getBrain().tick(level, this);
    profiler.pop();
    PiglinAi.updateActivity(this);
    super.customServerAiStep(level);
  }
  
  protected int getBaseExperienceReward(ServerLevel level) {
    return this.xpReward;
  }
  
  protected void finishConversion(ServerLevel level) {
    PiglinAi.cancelAdmiring(level, this);
    this.inventory.removeAllItems().forEach(itemStack -> spawnAtLocation(level, itemStack));
    super.finishConversion(level);
  }
  
  private ItemStack createSpawnWeapon() {
    if ((double)this.random.nextFloat() < 0.5D)
      return new ItemStack(Items.CROSSBOW); 
    return new ItemStack((this.random.nextInt(10) == 0) ? Items.GOLDEN_SPEAR : Items.GOLDEN_SWORD);
  }
  
  public TagKey<Item> getPreferredWeaponType() {
    if (isBaby())
      return null; 
    return ItemTags.PIGLIN_PREFERRED_WEAPONS;
  }
  
  private boolean isChargingCrossbow() {
    return this.entityData.get(DATA_IS_CHARGING_CROSSBOW);
  }
  
  public void setChargingCrossbow(boolean isCharging) {
    this.entityData.set(DATA_IS_CHARGING_CROSSBOW, Boolean.valueOf(isCharging));
  }
  
  public void onCrossbowAttackPerformed() {
    this.noActionTime = 0;
  }
  
  public PiglinArmPose getArmPose() {
    if (isDancing())
      return PiglinArmPose.DANCING; 
    if (PiglinAi.isLovedItem(getOffhandItem()))
      return PiglinArmPose.ADMIRING_ITEM; 
    if (isAggressive() && isHoldingMeleeWeapon())
      return PiglinArmPose.ATTACKING_WITH_MELEE_WEAPON; 
    if (isChargingCrossbow())
      return PiglinArmPose.CROSSBOW_CHARGE; 
    if (isHolding(Items.CROSSBOW) && CrossbowItem.isCharged(getWeaponItem()))
      return PiglinArmPose.CROSSBOW_HOLD; 
    return PiglinArmPose.DEFAULT;
  }
  
  public boolean isDancing() {
    return this.entityData.get(DATA_IS_DANCING);
  }
  
  public void setDancing(boolean dancing) {
    this.entityData.set(DATA_IS_DANCING, Boolean.valueOf(dancing));
  }
  
  public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
    boolean wasHurt = super.hurtServer(level, source, damage);
    if (wasHurt) {
      Entity entity = source.getEntity();
      if (entity instanceof LivingEntity) {
        LivingEntity sourceEntity = (LivingEntity)entity;
        PiglinAi.wasHurtBy(level, this, sourceEntity);
      } 
    } 
    return wasHurt;
  }
  
  public void performRangedAttack(LivingEntity target, float power) {
    performCrossbowAttack(this, 1.6F);
  }
  
  public boolean canUseNonMeleeWeapon(ItemStack item) {
    return (item.getItem() == Items.CROSSBOW || item.has(DataComponents.KINETIC_WEAPON));
  }
  
  protected void holdInMainHand(ItemStack itemStack) {
    setItemSlotAndDropWhenKilled(EquipmentSlot.MAINHAND, itemStack);
    setPersistenceRequired();
  }
  
  protected void holdInOffHand(ItemStack itemStack) {
    setItemSlotAndDropWhenKilled(EquipmentSlot.OFFHAND, itemStack);
    if (!itemStack.is(PiglinAi.BARTERING_ITEM))
      setPersistenceRequired(); 
  }
  
  public boolean wantsToPickUp(ServerLevel level, ItemStack itemStack) {
    return (level.getGameRules().get(GameRules.MOB_GRIEFING) && canPickUpLoot() && PiglinAi.wantsToPickup(this, itemStack));
  }
  
  protected boolean canReplaceCurrentItem(ItemStack newItemStack) {
    EquipmentSlot slot = getEquipmentSlotForItem(newItemStack);
    ItemStack currentItemStackInCorrespondingSlot = getItemBySlot(slot);
    return canReplaceCurrentItem(newItemStack, currentItemStackInCorrespondingSlot, slot);
  }
  
  protected boolean canReplaceCurrentItem(ItemStack newItemStack, ItemStack currentItemStack, EquipmentSlot slot) {
    if (EnchantmentHelper.has(currentItemStack, EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE))
      return false; 
    TagKey<Item> preferredWeaponType = getPreferredWeaponType();
    boolean newItemWanted = (PiglinAi.isLovedItem(newItemStack) || (preferredWeaponType != null && newItemStack.is(preferredWeaponType)));
    boolean currentItemWanted = (PiglinAi.isLovedItem(currentItemStack) || (preferredWeaponType != null && currentItemStack.is(preferredWeaponType)));
    if (newItemWanted && !currentItemWanted)
      return true; 
    if (!newItemWanted && currentItemWanted)
      return false; 
    return super.canReplaceCurrentItem(newItemStack, currentItemStack, slot);
  }
  
  protected void pickUpItem(ServerLevel level, ItemEntity entity) {
    onItemPickup(entity);
    PiglinAi.pickUpItem(level, this, entity);
  }
  
  public boolean startRiding(Entity entityToRide, boolean force, boolean sendEventAndTriggers) {
    if (isBaby() && entityToRide.is(EntityTypes.HOGLIN))
      entityToRide = getTopPassenger(entityToRide, 3); 
    return super.startRiding(entityToRide, force, sendEventAndTriggers);
  }
  
  private Entity getTopPassenger(Entity vehicle, int counter) {
    List<Entity> passengers = vehicle.getPassengers();
    if (counter == 1 || passengers.isEmpty())
      return vehicle; 
    return getTopPassenger(passengers.getFirst(), counter - 1);
  }
  
  protected SoundEvent getAmbientSound() {
    if (level().isClientSide())
      return null; 
    return PiglinAi.getSoundForCurrentActivity(this).orElse(null);
  }
  
  protected SoundEvent getHurtSound(DamageSource source) {
    return SoundEvents.PIGLIN_HURT;
  }
  
  protected SoundEvent getDeathSound() {
    return SoundEvents.PIGLIN_DEATH;
  }
  
  protected void playStepSound(BlockPos pos, BlockState blockState) {
    playSound(SoundEvents.PIGLIN_STEP, 0.15F, 1.0F);
  }
  
  protected void playConvertedSound() {
    makeSound(SoundEvents.PIGLIN_CONVERTED_TO_ZOMBIFIED);
  }
}
