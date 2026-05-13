package net.minecraft.world.entity.animal.equine;

import com.google.common.collect.UnmodifiableIterator;
import java.util.function.DoubleSupplier;
import java.util.function.IntUnaryOperator;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HasCustomInventoryScreen;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.PlayerRideableJumping;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStandGoal;
import net.minecraft.world.entity.ai.goal.RunAroundLikeCrazyGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.inventory.AbstractMountInventoryMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

public abstract class AbstractHorse extends Animal implements PlayerRideableJumping, HasCustomInventoryScreen, OwnableEntity {
  public static final int CHEST_SLOT_OFFSET = 499;
  
  public static final int INVENTORY_SLOT_OFFSET = 500;
  
  public static final double BREEDING_CROSS_FACTOR = 0.15D;
  
  private static final float MIN_MOVEMENT_SPEED = (float)generateSpeed(() -> 0.0D);
  
  private static final float MAX_MOVEMENT_SPEED = (float)generateSpeed(() -> 1.0D);
  
  private static final float MIN_JUMP_STRENGTH = (float)generateJumpStrength(() -> 0.0D);
  
  private static final float MAX_JUMP_STRENGTH = (float)generateJumpStrength(() -> 1.0D);
  
  private static final float MIN_HEALTH = generateMaxHealth(i -> 0);
  
  private static final float MAX_HEALTH = generateMaxHealth(i -> i - 1);
  
  private static final float BACKWARDS_MOVE_SPEED_FACTOR = 0.25F;
  
  private static final float SIDEWAYS_MOVE_SPEED_FACTOR = 0.5F;
  
  private static final TargetingConditions.Selector PARENT_HORSE_SELECTOR;
  
  static {
    PARENT_HORSE_SELECTOR = ((target, level) -> {
        if (target instanceof AbstractHorse) {
          AbstractHorse horse = (AbstractHorse)target;
          if (horse.isBred())
            return true; 
        } 
        return false;
      });
  }
  
  private static final TargetingConditions MOMMY_TARGETING = TargetingConditions.forNonCombat().range(16.0D).ignoreLineOfSight().selector(PARENT_HORSE_SELECTOR);
  
  private static final EntityDataAccessor<Byte> DATA_ID_FLAGS = SynchedEntityData.defineId(AbstractHorse.class, EntityDataSerializers.BYTE);
  
  private static final int FLAG_TAME = 2;
  
  private static final int FLAG_BRED = 8;
  
  private static final int FLAG_EATING = 16;
  
  private static final int FLAG_STANDING = 32;
  
  private static final int FLAG_OPEN_MOUTH = 64;
  
  protected static final float BABY_SCALE = 0.7F;
  
  public static final int INVENTORY_ROWS = 3;
  
  private static final int DEFAULT_TEMPER = 0;
  
  private static final boolean DEFAULT_EATING_HAYSTACK = false;
  
  private static final boolean DEFAULT_BRED = false;
  
  private static final boolean DEFAULT_TAME = false;
  
  private int eatingCounter;
  
  private int mouthCounter;
  
  private int standCounter;
  
  public int tailCounter;
  
  public int sprintCounter;
  
  protected SimpleContainer inventory;
  
  protected int temper = 0;
  
  protected float playerJumpPendingScale;
  
  protected boolean allowStandSliding;
  
  private float eatAnim;
  
  private float eatAnimO;
  
  private float standAnim;
  
  private float standAnimO;
  
  private float mouthAnim;
  
  private float mouthAnimO;
  
  protected boolean canGallop = true;
  
  protected int gallopSoundCounter;
  
  private EntityReference<LivingEntity> owner;
  
  protected AbstractHorse(EntityType<? extends AbstractHorse> type, Level level) {
    super((EntityType)type, level);
    createInventory();
  }
  
  protected void registerGoals() {
    this.goalSelector.addGoal(1, new RunAroundLikeCrazyGoal(this, 1.2D));
    this.goalSelector.addGoal(2, new BreedGoal(this, 1.0D, AbstractHorse.class));
    this.goalSelector.addGoal(4, new FollowParentGoal(this, 1.0D));
    this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.7D));
    this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 6.0F));
    this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    if (canPerformRearing())
      this.goalSelector.addGoal(9, new RandomStandGoal(this)); 
    addBehaviourGoals();
  }
  
  protected void addBehaviourGoals() {
    this.goalSelector.addGoal(0, new FloatGoal(this));
    this.goalSelector.addGoal(1, new MountPanicGoal(1.2D));
    this.goalSelector.addGoal(3, new TemptGoal(this, 1.25D, i -> i.is(ItemTags.HORSE_TEMPT_ITEMS), false));
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    super.defineSynchedData(entityData);
    entityData.define(DATA_ID_FLAGS, Byte.valueOf((byte)0));
  }
  
  protected boolean getFlag(int flag) {
    return ((this.entityData.get(DATA_ID_FLAGS) & flag) != 0);
  }
  
  protected void setFlag(int flag, boolean value) {
    byte current = this.entityData.get(DATA_ID_FLAGS);
    if (value) {
      this.entityData.set(DATA_ID_FLAGS, Byte.valueOf((byte)(current | flag)));
    } else {
      this.entityData.set(DATA_ID_FLAGS, Byte.valueOf((byte)(current & (flag ^ 0xFFFFFFFF))));
    } 
  }
  
  public boolean isTamed() {
    return getFlag(2);
  }
  
  public EntityReference<LivingEntity> getOwnerReference() {
    return this.owner;
  }
  
  public void setOwner(LivingEntity owner) {
    this.owner = EntityReference.of(owner);
  }
  
  public void setTamed(boolean flag) {
    setFlag(2, flag);
  }
  
  public void onElasticLeashPull() {
    super.onElasticLeashPull();
    if (isEating())
      setEating(false); 
  }
  
  public boolean supportQuadLeash() {
    return true;
  }
  
  public Vec3[] getQuadLeashOffsets() {
    return Leashable.createQuadLeashOffsets(this, 0.04D, 0.52D, 0.23D, 0.87D);
  }
  
  public boolean isEating() {
    return getFlag(16);
  }
  
  public boolean isStanding() {
    return getFlag(32);
  }
  
  public boolean isBred() {
    return getFlag(8);
  }
  
  public void setBred(boolean flag) {
    setFlag(8, flag);
  }
  
  public boolean canUseSlot(EquipmentSlot slot) {
    if (slot == EquipmentSlot.SADDLE)
      return (isAlive() && !isBaby() && isTamed()); 
    return super.canUseSlot(slot);
  }
  
  public void equipBodyArmor(Player player, ItemStack itemStack) {
    if (isEquippableInSlot(itemStack, EquipmentSlot.BODY))
      setItemSlotAndDropWhenKilled(EquipmentSlot.BODY, itemStack.consumeAndReturn(1, player)); 
  }
  
  protected boolean canDispenserEquipIntoSlot(EquipmentSlot slot) {
    return (((slot == EquipmentSlot.BODY || slot == EquipmentSlot.SADDLE) && isTamed()) || super.canDispenserEquipIntoSlot(slot));
  }
  
  public int getTemper() {
    return this.temper;
  }
  
  public void setTemper(int temper) {
    this.temper = temper;
  }
  
  public int modifyTemper(int amount) {
    int temper = Mth.clamp(getTemper() + amount, 0, getMaxTemper());
    setTemper(temper);
    return temper;
  }
  
  public boolean isPushable() {
    return !isVehicle();
  }
  
  private void eating() {
    openMouth();
    if (!isSilent()) {
      SoundEvent eatingSound = getEatingSound();
      if (eatingSound != null)
        level().playSound(null, getX(), getY(), getZ(), eatingSound, getSoundSource(), 1.0F, 1.0F + (this.random.nextFloat() - this.random.nextFloat()) * 0.2F); 
    } 
  }
  
  public boolean causeFallDamage(double fallDistance, float damageModifier, DamageSource damageSource) {
    if (fallDistance > 1.0D)
      playSound(isBaby() ? SoundEvents.HORSE_LAND_BABY : SoundEvents.HORSE_LAND, 0.4F, 1.0F); 
    int dmg = calculateFallDamage(fallDistance, damageModifier);
    if (dmg <= 0)
      return false; 
    hurt(damageSource, (float)dmg);
    propagateFallToPassengers(fallDistance, damageModifier, damageSource);
    playBlockFallSound();
    return true;
  }
  
  public final int getInventorySize() {
    return AbstractMountInventoryMenu.getInventorySize(getInventoryColumns());
  }
  
  protected void createInventory() {
    SimpleContainer old = this.inventory;
    this.inventory = new SimpleContainer(getInventorySize());
    if (old != null) {
      int max = Math.min(old.getContainerSize(), this.inventory.getContainerSize());
      for (int slot = 0; slot < max; slot++) {
        ItemStack itemStack = old.getItem(slot);
        if (!itemStack.isEmpty())
          this.inventory.setItem(slot, itemStack.copy()); 
      } 
    } 
  }
  
  protected Holder<SoundEvent> getEquipSound(EquipmentSlot slot, ItemStack stack, Equippable equippable) {
    if (slot == EquipmentSlot.SADDLE)
      return SoundEvents.HORSE_SADDLE; 
    return super.getEquipSound(slot, stack, equippable);
  }
  
  public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
    boolean wasHurt = super.hurtServer(level, source, damage);
    if (wasHurt && this.random.nextInt(3) == 0)
      standIfPossible(); 
    return wasHurt;
  }
  
  protected boolean canPerformRearing() {
    return true;
  }
  
  protected SoundEvent getEatingSound() {
    return null;
  }
  
  protected SoundEvent getAngrySound() {
    return null;
  }
  
  protected void playStepSound(BlockPos pos, BlockState blockState) {
    if (blockState.liquid())
      return; 
    BlockState aboveState = level().getBlockState(pos.above());
    SoundType soundType = blockState.getSoundType();
    if (aboveState.is(Blocks.SNOW))
      soundType = aboveState.getSoundType(); 
    if (isVehicle() && this.canGallop) {
      this.gallopSoundCounter++;
      if (this.gallopSoundCounter > 5 && this.gallopSoundCounter % 3 == 0) {
        playGallopSound(soundType);
      } else if (this.gallopSoundCounter <= 5) {
        playSound(SoundEvents.HORSE_STEP_WOOD, soundType.getVolume() * 0.15F, soundType.getPitch());
      } 
    } else if (isWoodSoundType(soundType)) {
      playSound(SoundEvents.HORSE_STEP_WOOD, soundType.getVolume() * 0.15F, soundType.getPitch());
    } else {
      playSound(isBaby() ? SoundEvents.HORSE_STEP_BABY : SoundEvents.HORSE_STEP, soundType.getVolume() * 0.15F, soundType.getPitch());
    } 
  }
  
  private boolean isWoodSoundType(SoundType soundType) {
    return (soundType == SoundType.WOOD || soundType == SoundType.NETHER_WOOD || soundType == SoundType.STEM || soundType == SoundType.CHERRY_WOOD || soundType == SoundType.BAMBOO_WOOD);
  }
  
  protected void playGallopSound(SoundType soundType) {
    playSound(SoundEvents.HORSE_GALLOP, soundType.getVolume() * 0.15F, soundType.getPitch());
  }
  
  public static AttributeSupplier.Builder createBaseHorseAttributes() {
    return Animal.createAnimalAttributes()
      .add(Attributes.JUMP_STRENGTH, 0.7D)
      .add(Attributes.MAX_HEALTH, 53.0D)
      .add(Attributes.MOVEMENT_SPEED, 0.22499999403953552D)
      .add(Attributes.STEP_HEIGHT, 1.0D)
      .add(Attributes.SAFE_FALL_DISTANCE, 6.0D)
      .add(Attributes.FALL_DAMAGE_MULTIPLIER, 0.5D);
  }
  
  public int getMaxSpawnClusterSize() {
    return 6;
  }
  
  public int getMaxTemper() {
    return 100;
  }
  
  protected float getSoundVolume() {
    return 0.8F;
  }
  
  public int getAmbientSoundInterval() {
    return 400;
  }
  
  public void openCustomInventoryScreen(Player player) {
    if (!level().isClientSide() && (!isVehicle() || hasPassenger(player)) && isTamed())
      player.openHorseInventory(this, this.inventory); 
  }
  
  public InteractionResult fedFood(Player player, ItemStack itemStack) {
    boolean ateFood = handleEating(player, itemStack);
    if (ateFood)
      itemStack.consume(1, player); 
    return (ateFood || level().isClientSide()) ? InteractionResult.SUCCESS_SERVER : InteractionResult.PASS;
  }
  
  protected boolean handleEating(Player player, ItemStack itemStack) {
    boolean itemUsed = false;
    float heal = 0.0F;
    int ageUp = 0;
    int temper = 0;
    if (itemStack.is(Items.WHEAT)) {
      heal = 2.0F;
      ageUp = 20;
      temper = 3;
    } else if (itemStack.is(Items.SUGAR)) {
      heal = 1.0F;
      ageUp = 30;
      temper = 3;
    } else if (itemStack.is(Items.HAY_BLOCK)) {
      heal = 20.0F;
      ageUp = 180;
    } else if (itemStack.is(Items.APPLE)) {
      heal = 3.0F;
      ageUp = 60;
      temper = 3;
    } else if (itemStack.is(Items.RED_MUSHROOM)) {
      heal = 3.0F;
      ageUp = 0;
      temper = 3;
    } else if (itemStack.is(Items.CARROT)) {
      heal = 3.0F;
      ageUp = 60;
      temper = 3;
    } else if (itemStack.is(Items.GOLDEN_CARROT)) {
      heal = 4.0F;
      ageUp = 60;
      temper = 5;
      if (!level().isClientSide() && isTamed() && getAge() == 0 && !isInLove()) {
        itemUsed = true;
        setInLove(player);
      } 
    } else if (itemStack.is(Items.GOLDEN_APPLE) || itemStack.is(Items.ENCHANTED_GOLDEN_APPLE)) {
      heal = 10.0F;
      ageUp = 240;
      temper = 10;
      if (!level().isClientSide() && isTamed() && getAge() == 0 && !isInLove()) {
        itemUsed = true;
        setInLove(player);
      } 
    } 
    if (getHealth() < getMaxHealth() && heal > 0.0F) {
      heal(heal);
      itemUsed = true;
    } 
    if (isBaby() && ageUp > 0 && !isAgeLocked()) {
      level().addParticle(ParticleTypes.HAPPY_VILLAGER, getRandomX(1.0D), getRandomY() + 0.5D, getRandomZ(1.0D), 0.0D, 0.0D, 0.0D);
      if (!level().isClientSide()) {
        ageUp(ageUp);
        itemUsed = true;
      } 
    } 
    if (temper > 0 && (itemUsed || !isTamed()) && getTemper() < getMaxTemper() && 
      !level().isClientSide()) {
      modifyTemper(temper);
      itemUsed = true;
    } 
    if (itemUsed) {
      eating();
      gameEvent(GameEvent.EAT);
    } 
    return itemUsed;
  }
  
  protected void doPlayerRide(Player player) {
    setEating(false);
    clearStanding();
    if (!level().isClientSide()) {
      player.setYRot(getYRot());
      player.setXRot(getXRot());
      player.startRiding(this);
    } 
  }
  
  public boolean isImmobile() {
    return ((super.isImmobile() && isVehicle() && isSaddled()) || isEating() || isStanding());
  }
  
  public boolean isFood(ItemStack itemStack) {
    return itemStack.is(ItemTags.HORSE_FOOD);
  }
  
  private void moveTail() {
    this.tailCounter = 1;
  }
  
  protected void dropEquipment(ServerLevel level) {
    super.dropEquipment(level);
    if (this.inventory == null)
      return; 
    for (int i = 0; i < this.inventory.getContainerSize(); i++) {
      ItemStack itemStack = this.inventory.getItem(i);
      if (!itemStack.isEmpty() && !EnchantmentHelper.has(itemStack, EnchantmentEffectComponents.PREVENT_EQUIPMENT_DROP))
        spawnAtLocation(level, itemStack); 
    } 
  }
  
  public void aiStep() {
    if (this.random.nextInt(200) == 0)
      moveTail(); 
    super.aiStep();
    Level level = level();
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      if (isAlive()) {
        if (this.random.nextInt(900) == 0 && this.deathTime == 0)
          heal(1.0F); 
        if (canEatGrass()) {
          if (!isEating() && !isVehicle() && this.random.nextInt(300) == 0 && 
            serverLevel.getBlockState(blockPosition().below()).is(Blocks.GRASS_BLOCK))
            setEating(true); 
          if (isEating() && ++this.eatingCounter > 50) {
            this.eatingCounter = 0;
            setEating(false);
          } 
        } 
        followMommy(serverLevel);
        return;
      } 
    } 
  }
  
  protected void followMommy(ServerLevel level) {
    if (isBred() && isBaby() && !isEating()) {
      LivingEntity mommy = level.getNearestEntity(AbstractHorse.class, MOMMY_TARGETING, this, getX(), getY(), getZ(), getBoundingBox().inflate(16.0D));
      if (mommy != null && distanceToSqr(mommy) > 4.0D)
        this.navigation.createPath(mommy, 0); 
    } 
  }
  
  public boolean canEatGrass() {
    return true;
  }
  
  public void tick() {
    super.tick();
    if (this.mouthCounter > 0 && ++this.mouthCounter > 30) {
      this.mouthCounter = 0;
      setFlag(64, false);
    } 
    if (this.standCounter > 0 && 
      --this.standCounter <= 0)
      clearStanding(); 
    if (this.tailCounter > 0 && ++this.tailCounter > 8)
      this.tailCounter = 0; 
    if (this.sprintCounter > 0) {
      this.sprintCounter++;
      if (this.sprintCounter > 300)
        this.sprintCounter = 0; 
    } 
    this.eatAnimO = this.eatAnim;
    if (isEating()) {
      this.eatAnim += (1.0F - this.eatAnim) * 0.4F + 0.05F;
      if (this.eatAnim > 1.0F)
        this.eatAnim = 1.0F; 
    } else {
      this.eatAnim += (0.0F - this.eatAnim) * 0.4F - 0.05F;
      if (this.eatAnim < 0.0F)
        this.eatAnim = 0.0F; 
    } 
    this.standAnimO = this.standAnim;
    if (isStanding()) {
      this.eatAnim = 0.0F;
      this.eatAnimO = this.eatAnim;
      this.standAnim += (1.0F - this.standAnim) * 0.4F + 0.05F;
      if (this.standAnim > 1.0F)
        this.standAnim = 1.0F; 
    } else {
      this.allowStandSliding = false;
      this.standAnim += (0.8F * this.standAnim * this.standAnim * this.standAnim - this.standAnim) * 0.6F - 0.05F;
      if (this.standAnim < 0.0F)
        this.standAnim = 0.0F; 
    } 
    this.mouthAnimO = this.mouthAnim;
    if (getFlag(64)) {
      this.mouthAnim += (1.0F - this.mouthAnim) * 0.7F + 0.05F;
      if (this.mouthAnim > 1.0F)
        this.mouthAnim = 1.0F; 
    } else {
      this.mouthAnim += (0.0F - this.mouthAnim) * 0.7F - 0.05F;
      if (this.mouthAnim < 0.0F)
        this.mouthAnim = 0.0F; 
    } 
  }
  
  public InteractionResult mobInteract(Player player, InteractionHand hand) {
    if (isVehicle() || isBaby())
      return super.mobInteract(player, hand); 
    if (isTamed() && player.isSecondaryUseActive()) {
      openCustomInventoryScreen(player);
      return InteractionResult.SUCCESS;
    } 
    ItemStack itemStack = player.getItemInHand(hand);
    if (!itemStack.isEmpty()) {
      InteractionResult interactionResult = itemStack.interactLivingEntity(player, this, hand);
      if (interactionResult.consumesAction())
        return interactionResult; 
      if (isEquippableInSlot(itemStack, EquipmentSlot.BODY) && !isWearingBodyArmor()) {
        equipBodyArmor(player, itemStack);
        return InteractionResult.SUCCESS;
      } 
    } 
    doPlayerRide(player);
    return InteractionResult.SUCCESS;
  }
  
  private void openMouth() {
    if (!level().isClientSide()) {
      this.mouthCounter = 1;
      setFlag(64, true);
    } 
  }
  
  public void setEating(boolean flag) {
    setFlag(16, flag);
  }
  
  public void setStanding(int ticks) {
    setEating(false);
    setFlag(32, true);
    this.standCounter = ticks;
  }
  
  public void clearStanding() {
    setFlag(32, false);
    this.standCounter = 0;
  }
  
  public SoundEvent getAmbientStandSound() {
    return getAmbientSound();
  }
  
  public void standIfPossible() {
    if (canPerformRearing() && (isEffectiveAi() || !level().isClientSide()))
      setStanding(20); 
  }
  
  public void makeMad() {
    if (!isStanding() && !level().isClientSide()) {
      standIfPossible();
      makeSound(getAngrySound());
    } 
  }
  
  public boolean tameWithName(Player player) {
    setOwner(player);
    setTamed(true);
    if (player instanceof ServerPlayer) {
      ServerPlayer serverPlayer = (ServerPlayer)player;
      CriteriaTriggers.TAME_ANIMAL.trigger(serverPlayer, this);
    } 
    level().broadcastEntityEvent(this, (byte)7);
    return true;
  }
  
  protected void tickRidden(Player controller, Vec3 riddenInput) {
    super.tickRidden(controller, riddenInput);
    Vec2 rotation = getRiddenRotation(controller);
    setRot(rotation.y, rotation.x);
    this.yRotO = this.yBodyRot = this.yHeadRot = getYRot();
    if (isLocalInstanceAuthoritative()) {
      if (riddenInput.z <= 0.0D)
        this.gallopSoundCounter = 0; 
      if (onGround()) {
        if (this.playerJumpPendingScale > 0.0F && !isJumping())
          executeRidersJump(this.playerJumpPendingScale, riddenInput); 
        this.playerJumpPendingScale = 0.0F;
      } 
    } 
  }
  
  protected Vec2 getRiddenRotation(LivingEntity controller) {
    return new Vec2(controller.getXRot() * 0.5F, controller.getYRot());
  }
  
  protected void addPassenger(Entity passenger) {
    super.addPassenger(passenger);
    passenger.absSnapRotationTo(getViewYRot(0.0F), getViewXRot(0.0F));
  }
  
  protected Vec3 getRiddenInput(Player controller, Vec3 selfInput) {
    if (onGround() && this.playerJumpPendingScale == 0.0F && isStanding() && !this.allowStandSliding)
      return Vec3.ZERO; 
    float sideways = controller.xxa * 0.5F;
    float forward = controller.zza;
    if (forward <= 0.0F)
      forward *= 0.25F; 
    return new Vec3((double)sideways, 0.0D, (double)forward);
  }
  
  protected float getRiddenSpeed(Player controller) {
    return (float)getAttributeValue(Attributes.MOVEMENT_SPEED);
  }
  
  protected void executeRidersJump(float amount, Vec3 input) {
    double impulse = (double)getJumpPower(amount);
    Vec3 movement = getDeltaMovement();
    setDeltaMovement(movement.x, impulse, movement.z);
    this.needsSync = true;
    if (input.z > 0.0D) {
      float sin = Mth.sin((double)(getYRot() * 0.017453292F));
      float cos = Mth.cos((double)(getYRot() * 0.017453292F));
      setDeltaMovement(getDeltaMovement().add((double)(-0.4F * sin * amount), 0.0D, (double)(0.4F * cos * amount)));
    } 
  }
  
  protected void playJumpSound() {
    playSound(SoundEvents.HORSE_JUMP, 0.4F, 1.0F);
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    output.putBoolean("EatingHaystack", isEating());
    output.putBoolean("Bred", isBred());
    output.putInt("Temper", getTemper());
    output.putBoolean("Tame", isTamed());
    EntityReference.store(this.owner, output, "Owner");
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    setEating(input.getBooleanOr("EatingHaystack", false));
    setBred(input.getBooleanOr("Bred", false));
    setTemper(input.getIntOr("Temper", 0));
    setTamed(input.getBooleanOr("Tame", false));
    this.owner = EntityReference.readWithOldOwnerConversion(input, "Owner", level());
  }
  
  public boolean canMate(Animal partner) {
    return false;
  }
  
  protected boolean canParent() {
    return (!isVehicle() && !isPassenger() && isTamed() && !isBaby() && getHealth() >= getMaxHealth() && isInLove());
  }
  
  public boolean isMobControlled() {
    return false;
  }
  
  public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
    return null;
  }
  
  protected void setOffspringAttributes(AgeableMob partner, AbstractHorse baby) {
    setOffspringAttribute(partner, baby, Attributes.MAX_HEALTH, (double)MIN_HEALTH, (double)MAX_HEALTH);
    setOffspringAttribute(partner, baby, Attributes.JUMP_STRENGTH, (double)MIN_JUMP_STRENGTH, (double)MAX_JUMP_STRENGTH);
    setOffspringAttribute(partner, baby, Attributes.MOVEMENT_SPEED, (double)MIN_MOVEMENT_SPEED, (double)MAX_MOVEMENT_SPEED);
  }
  
  private void setOffspringAttribute(AgeableMob partner, AbstractHorse baby, Holder<Attribute> attribute, double attributeRangeMin, double attributeRangeMax) {
    double newValue = createOffspringAttribute(getAttributeBaseValue(attribute), partner.getAttributeBaseValue(attribute), attributeRangeMin, attributeRangeMax, this.random);
    baby.getAttribute(attribute).setBaseValue(newValue);
  }
  
  public static double createOffspringAttribute(double parentAValue, double parentBValue, double attributeRangeMin, double attributeRangeMax, RandomSource random) {
    if (attributeRangeMax <= attributeRangeMin)
      throw new IllegalArgumentException("Incorrect range for an attribute"); 
    parentAValue = Mth.clamp(parentAValue, attributeRangeMin, attributeRangeMax);
    parentBValue = Mth.clamp(parentBValue, attributeRangeMin, attributeRangeMax);
    double margin = 0.15D * (attributeRangeMax - attributeRangeMin);
    double range = Math.abs(parentAValue - parentBValue) + margin * 2.0D;
    double average = (parentAValue + parentBValue) / 2.0D;
    double babyQuality = (random.nextDouble() + random.nextDouble() + random.nextDouble()) / 3.0D - 0.5D;
    double newValue = average + range * babyQuality;
    if (newValue > attributeRangeMax) {
      double difference = newValue - attributeRangeMax;
      return attributeRangeMax - difference;
    } 
    if (newValue < attributeRangeMin) {
      double difference = attributeRangeMin - newValue;
      return attributeRangeMin + difference;
    } 
    return newValue;
  }
  
  public float getEatAnim(float a) {
    return Mth.lerp(a, this.eatAnimO, this.eatAnim);
  }
  
  public float getStandAnim(float a) {
    return Mth.lerp(a, this.standAnimO, this.standAnim);
  }
  
  public float getMouthAnim(float a) {
    return Mth.lerp(a, this.mouthAnimO, this.mouthAnim);
  }
  
  public void onPlayerJump(int jumpAmount) {
    if (!isSaddled())
      return; 
    if (jumpAmount < 0) {
      jumpAmount = 0;
    } else {
      this.allowStandSliding = true;
      standIfPossible();
    } 
    this.playerJumpPendingScale = getPlayerJumpPendingScale(jumpAmount);
  }
  
  public boolean canJump() {
    return isSaddled();
  }
  
  public void handleStartJump(int jumpScale) {
    this.allowStandSliding = true;
    standIfPossible();
    playJumpSound();
  }
  
  public void handleStopJump() {}
  
  protected void spawnTamingParticles(boolean success) {
    ParticleOptions particle = success ? ParticleTypes.HEART : ParticleTypes.SMOKE;
    for (int i = 0; i < 7; i++) {
      double xa = this.random.nextGaussian() * 0.02D;
      double ya = this.random.nextGaussian() * 0.02D;
      double za = this.random.nextGaussian() * 0.02D;
      level().addParticle(particle, getRandomX(1.0D), getRandomY() + 0.5D, getRandomZ(1.0D), xa, ya, za);
    } 
  }
  
  public void handleEntityEvent(byte id) {
    if (id == 7) {
      spawnTamingParticles(true);
    } else if (id == 6) {
      spawnTamingParticles(false);
    } else {
      super.handleEntityEvent(id);
    } 
  }
  
  protected void positionRider(Entity passenger, Entity.MoveFunction moveFunction) {
    super.positionRider(passenger, moveFunction);
    if (passenger instanceof LivingEntity) {
      LivingEntity livingEntity = (LivingEntity)passenger;
      livingEntity.yBodyRot = this.yBodyRot;
    } 
  }
  
  protected static float generateMaxHealth(IntUnaryOperator integerByBoundProvider) {
    return 15.0F + (float)integerByBoundProvider.applyAsInt(8) + (float)integerByBoundProvider.applyAsInt(9);
  }
  
  protected static double generateJumpStrength(DoubleSupplier probabilityProvider) {
    return 0.4000000059604645D + probabilityProvider.getAsDouble() * 0.2D + probabilityProvider.getAsDouble() * 0.2D + probabilityProvider.getAsDouble() * 0.2D;
  }
  
  protected static double generateSpeed(DoubleSupplier probabilityProvider) {
    return (0.44999998807907104D + probabilityProvider.getAsDouble() * 0.3D + probabilityProvider.getAsDouble() * 0.3D + probabilityProvider.getAsDouble() * 0.3D) * 0.25D;
  }
  
  public boolean onClimbable() {
    return false;
  }
  
  public SlotAccess getSlot(int slot) {
    int inventorySlot = slot - 500;
    if (inventorySlot >= 0 && inventorySlot < this.inventory.getContainerSize())
      return this.inventory.getSlot(inventorySlot); 
    return super.getSlot(slot);
  }
  
  public LivingEntity getControllingPassenger() {
    if (isSaddled()) {
      Entity entity = getFirstPassenger();
      if (entity instanceof Player) {
        Player passenger = (Player)entity;
        return passenger;
      } 
    } 
    return super.getControllingPassenger();
  }
  
  private Vec3 getDismountLocationInDirection(Vec3 direction, LivingEntity passenger) {
    double targetX = getX() + direction.x;
    double targetY = (getBoundingBox()).minY;
    double targetZ = getZ() + direction.z;
    BlockPos.MutableBlockPos targetBlockPos = new BlockPos.MutableBlockPos();
    UnmodifiableIterator<Pose> unmodifiableIterator;
    label18: for (unmodifiableIterator = passenger.getDismountPoses().iterator(); unmodifiableIterator.hasNext(); ) {
      Pose dismountPose = unmodifiableIterator.next();
      targetBlockPos.set(targetX, targetY, targetZ);
      double dismountJumpLimit = (getBoundingBox()).maxY + 0.75D;
      while (true) {
        double blockFloorHeight = level().getBlockFloorHeight(targetBlockPos);
        if ((double)targetBlockPos.getY() + blockFloorHeight > dismountJumpLimit)
          continue label18; 
        if (DismountHelper.isBlockFloorValid(blockFloorHeight)) {
          AABB poseCollisionBox = passenger.getLocalBoundsForPose(dismountPose);
          Vec3 location = new Vec3(targetX, (double)targetBlockPos.getY() + blockFloorHeight, targetZ);
          if (DismountHelper.canDismountTo(level(), passenger, poseCollisionBox.move(location))) {
            passenger.setPose(dismountPose);
            return location;
          } 
        } 
        targetBlockPos.move(Direction.UP);
        if ((double)targetBlockPos.getY() >= dismountJumpLimit)
          continue label18; 
      } 
    } 
    return null;
  }
  
  public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
    Vec3 mainHandDirection = getCollisionHorizontalEscapeVector((double)getBbWidth(), (double)passenger.getBbWidth(), getYRot() + ((passenger.getMainArm() == HumanoidArm.RIGHT) ? 90.0F : -90.0F));
    Vec3 mainHandLocation = getDismountLocationInDirection(mainHandDirection, passenger);
    if (mainHandLocation != null)
      return mainHandLocation; 
    Vec3 offHandDirection = getCollisionHorizontalEscapeVector((double)getBbWidth(), (double)passenger.getBbWidth(), getYRot() + ((passenger.getMainArm() == HumanoidArm.LEFT) ? 90.0F : -90.0F));
    Vec3 offHandLocation = getDismountLocationInDirection(offHandDirection, passenger);
    if (offHandLocation != null)
      return offHandLocation; 
    return position();
  }
  
  protected void randomizeAttributes(RandomSource random) {}
  
  public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason, SpawnGroupData groupData) {
    if (groupData == null)
      groupData = new AgeableMob.AgeableMobGroupData(0.2F); 
    randomizeAttributes(level.getRandom());
    return super.finalizeSpawn(level, difficulty, spawnReason, groupData);
  }
  
  public boolean hasInventoryChanged(Container oldInventory) {
    return (this.inventory != oldInventory);
  }
  
  public int getAmbientStandInterval() {
    return getAmbientSoundInterval();
  }
  
  protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
    return super.getPassengerAttachmentPoint(passenger, dimensions, scale).add(new Vec3(0.0D, 0.15D * (double)this.standAnimO * (double)scale, -0.7D * (double)this.standAnimO * (double)scale)


        
        .yRot(-getYRot() * 0.017453292F));
  }
  
  public int getInventoryColumns() {
    return 0;
  }
  
  private class MountPanicGoal extends PanicGoal {
    public MountPanicGoal(double speedModifier) {
      super(AbstractHorse.this, speedModifier);
    }
    
    public boolean shouldPanic() {
      return (!AbstractHorse.this.isMobControlled() && super.shouldPanic());
    }
  }
}
