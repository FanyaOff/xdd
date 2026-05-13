package net.minecraft.world.entity.animal.nautilus;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HasCustomInventoryScreen;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PlayerRideableJumping;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.SmoothSwimmingLookControl;
import net.minecraft.world.entity.ai.control.SmoothSwimmingMoveControl;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractMountInventoryMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

public abstract class AbstractNautilus extends TamableAnimal implements PlayerRideableJumping, HasCustomInventoryScreen {
  public static final int INVENTORY_SLOT_OFFSET = 500;
  
  public static final int INVENTORY_ROWS = 3;
  
  public static final int SMALL_RESTRICTION_RADIUS = 16;
  
  public static final int LARGE_RESTRICTION_RADIUS = 32;
  
  public static final int RESTRICTION_RADIUS_BUFFER = 8;
  
  private static final int EFFECT_DURATION = 60;
  
  private static final int EFFECT_REFRESH_RATE = 40;
  
  private static final double NAUTILUS_WATER_RESISTANCE = 0.9D;
  
  private static final float IN_WATER_SPEED_MODIFIER = 0.011F;
  
  private static final float RIDDEN_SPEED_MODIFIER_IN_WATER = 0.0325F;
  
  private static final float RIDDEN_SPEED_MODIFIER_ON_LAND = 0.02F;
  
  private static final EntityDataAccessor<Boolean> DASH = SynchedEntityData.defineId(AbstractNautilus.class, EntityDataSerializers.BOOLEAN);
  
  private static final int DASH_COOLDOWN_TICKS = 40;
  
  private static final int DASH_MINIMUM_DURATION_TICKS = 5;
  
  private static final float DASH_MOMENTUM_IN_WATER = 1.2F;
  
  private static final float DASH_MOMENTUM_ON_LAND = 0.5F;
  
  private int dashCooldown = 0;
  
  protected float playerJumpPendingScale;
  
  protected SimpleContainer inventory;
  
  private static final double BUBBLE_SPREAD_FACTOR = 0.8D;
  
  private static final double BUBBLE_DIRECTION_SCALE = 1.1D;
  
  private static final double BUBBLE_Y_OFFSET = 0.25D;
  
  private static final double BUBBLE_PROBABILITY_MULTIPLIER = 2.0D;
  
  private static final float BUBBLE_PROBABILITY_MIN = 0.15F;
  
  private static final float BUBBLE_PROBABILITY_MAX = 1.0F;
  
  protected AbstractNautilus(EntityType<? extends AbstractNautilus> type, Level level) {
    super((EntityType)type, level);
    this.moveControl = new SmoothSwimmingMoveControl(this, 85, 10, 0.011F, 0.0F, true);
    this.lookControl = new SmoothSwimmingLookControl(this, 10);
    setPathfindingMalus(PathType.WATER, 0.0F);
    createInventory();
  }
  
  public boolean isFood(ItemStack itemStack) {
    return (isTame() || isBaby()) ? itemStack.is(ItemTags.NAUTILUS_FOOD) : itemStack.is(ItemTags.NAUTILUS_TAMING_ITEMS);
  }
  
  protected void usePlayerItem(Player player, InteractionHand hand, ItemStack itemStack) {
    if (itemStack.is(ItemTags.NAUTILUS_BUCKET_FOOD)) {
      player.setItemInHand(hand, ItemUtils.createFilledResult(itemStack, player, new ItemStack(Items.WATER_BUCKET)));
    } else {
      super.usePlayerItem(player, hand, itemStack);
    } 
  }
  
  public static AttributeSupplier.Builder createAttributes() {
    return Animal.createAnimalAttributes()
      .add(Attributes.MAX_HEALTH, 15.0D)
      .add(Attributes.MOVEMENT_SPEED, 1.0D)
      .add(Attributes.ATTACK_DAMAGE, 3.0D)
      .add(Attributes.KNOCKBACK_RESISTANCE, 0.30000001192092896D);
  }
  
  public boolean isPushedByFluid() {
    return false;
  }
  
  protected PathNavigation createNavigation(Level level) {
    return new WaterBoundPathNavigation(this, level);
  }
  
  public float getWalkTargetValue(BlockPos pos, LevelReader level) {
    return 0.0F;
  }
  
  public static boolean checkNautilusSpawnRules(EntityType<? extends AbstractNautilus> type, LevelAccessor level, EntitySpawnReason spawnReason, BlockPos pos, RandomSource random) {
    int seaLevel = level.getSeaLevel();
    int minSpawnLevel = seaLevel - 25;
    return (pos.getY() >= minSpawnLevel && 
      pos.getY() <= seaLevel - 5 && 
      level.getFluidState(pos.below()).is(FluidTags.WATER) && 
      level.getBlockState(pos.above()).is(Blocks.WATER));
  }
  
  public boolean checkSpawnObstruction(LevelReader level) {
    return level.isUnobstructed(this);
  }
  
  public boolean canUseSlot(EquipmentSlot slot) {
    if (slot == EquipmentSlot.SADDLE || slot == EquipmentSlot.BODY)
      return (isAlive() && !isBaby() && isTame()); 
    return super.canUseSlot(slot);
  }
  
  protected boolean canDispenserEquipIntoSlot(EquipmentSlot slot) {
    return (slot == EquipmentSlot.BODY || slot == EquipmentSlot.SADDLE || super.canDispenserEquipIntoSlot(slot));
  }
  
  protected boolean canAddPassenger(Entity passenger) {
    return !isVehicle();
  }
  
  public LivingEntity getControllingPassenger() {
    Entity firstPassenger = getFirstPassenger();
    if (isSaddled() && firstPassenger instanceof Player) {
      Player player = (Player)firstPassenger;
      return player;
    } 
    return super.getControllingPassenger();
  }
  
  protected Vec3 getRiddenInput(Player controller, Vec3 selfInput) {
    float strafe = controller.xxa;
    float forward = 0.0F;
    float up = 0.0F;
    if (controller.zza != 0.0F) {
      float forwardLook = Mth.cos((double)(controller.getXRot() * 0.017453292F));
      float upLook = -Mth.sin((double)(controller.getXRot() * 0.017453292F));
      if (controller.zza < 0.0F) {
        forwardLook *= -0.5F;
        upLook *= -0.5F;
      } 
      up = upLook;
      forward = forwardLook;
    } 
    return new Vec3((double)strafe, (double)up, (double)forward);
  }
  
  protected Vec2 getRiddenRotation(LivingEntity controller) {
    return new Vec2(controller.getXRot() * 0.5F, controller.getYRot());
  }
  
  protected void tickRidden(Player controller, Vec3 riddenInput) {
    super.tickRidden(controller, riddenInput);
    Vec2 rotation = getRiddenRotation(controller);
    float yRot = getYRot();
    float diff = Mth.wrapDegrees(rotation.y - yRot);
    float turnSpeed = 0.5F;
    yRot += diff * 0.5F;
    setRot(yRot, rotation.x);
    this.yRotO = this.yBodyRot = this.yHeadRot = yRot;
    if (isLocalInstanceAuthoritative()) {
      if (this.playerJumpPendingScale > 0.0F && !isJumping())
        executeRidersJump(this.playerJumpPendingScale, controller); 
      this.playerJumpPendingScale = 0.0F;
    } 
  }
  
  protected void travelInWater(Vec3 input, double baseGravity, boolean isFalling, double oldY) {
    float speed = getSpeed();
    moveRelative(speed, input);
    move(MoverType.SELF, getDeltaMovement());
    setDeltaMovement(getDeltaMovement().scale(0.9D));
  }
  
  protected float getRiddenSpeed(Player controller) {
    return isInWater() ? (0.0325F * (float)getAttributeValue(Attributes.MOVEMENT_SPEED)) : (0.02F * (float)getAttributeValue(Attributes.MOVEMENT_SPEED));
  }
  
  protected void doPlayerRide(Player player) {
    if (!level().isClientSide()) {
      player.startRiding(this);
      if (!isVehicle())
        clearHome(); 
    } 
  }
  
  private int getNautilusRestrictionRadius() {
    if (!isBaby() && getItemBySlot(EquipmentSlot.SADDLE).isEmpty())
      return 32; 
    return 16;
  }
  
  protected void checkRestriction() {
    if (isLeashed() || isVehicle() || !isTame())
      return; 
    int radius = getNautilusRestrictionRadius();
    if (hasHome() && getHomePosition().closerThan(blockPosition(), (double)(radius + 8)) && radius == getHomeRadius())
      return; 
    setHomeTo(blockPosition(), radius);
  }
  
  protected void customServerAiStep(ServerLevel level) {
    checkRestriction();
    super.customServerAiStep(level);
  }
  
  private void applyEffects(Level level) {
    Entity passenger = getFirstPassenger();
    if (passenger instanceof Player) {
      Player player = (Player)passenger;
      boolean hasEffect = player.hasEffect(MobEffects.BREATH_OF_THE_NAUTILUS);
      boolean shouldRefresh = (level.getGameTime() % 40L == 0L);
      if (!hasEffect || shouldRefresh)
        player.addEffect(new MobEffectInstance(MobEffects.BREATH_OF_THE_NAUTILUS, 60, 0, true, true, true)); 
    } 
  }
  
  private void spawnBubbles() {
    double speed = getDeltaMovement().length();
    double bubbleProbability = Mth.clamp(speed * 2.0D, 0.15000000596046448D, 1.0D);
    if ((double)this.random.nextFloat() < bubbleProbability) {
      float yRot = getYRot();
      float xRot = Mth.clamp(getXRot(), -10.0F, 10.0F);
      Vec3 mouthDirectionVector = calculateViewVector(xRot, yRot);
      double spread = this.random.nextDouble() * 0.8D * (1.0D + speed);
      double dx = ((double)this.random.nextFloat() - 0.5D) * spread;
      double dy = ((double)this.random.nextFloat() - 0.5D) * spread;
      double dz = ((double)this.random.nextFloat() - 0.5D) * spread;
      level().addParticle(ParticleTypes.BUBBLE, getX() - mouthDirectionVector.x * 1.1D, getY() - mouthDirectionVector.y + 0.25D, getZ() - mouthDirectionVector.z * 1.1D, dx, dy, dz);
    } 
  }
  
  public void tick() {
    super.tick();
    if (!level().isClientSide())
      applyEffects(level()); 
    if (isDashing() && this.dashCooldown < 35)
      setDashing(false); 
    if (this.dashCooldown > 0) {
      this.dashCooldown--;
      if (this.dashCooldown == 0)
        makeSound(getDashReadySound()); 
    } 
    if (isInWater())
      spawnBubbles(); 
  }
  
  public boolean canJump() {
    return isSaddled();
  }
  
  public void onPlayerJump(int jumpAmount) {
    if (!isSaddled() || this.dashCooldown > 0)
      return; 
    this.playerJumpPendingScale = getPlayerJumpPendingScale(jumpAmount);
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    super.defineSynchedData(entityData);
    entityData.define(DASH, Boolean.valueOf(false));
  }
  
  public boolean isDashing() {
    return this.entityData.get(DASH);
  }
  
  public void setDashing(boolean isDashing) {
    this.entityData.set(DASH, Boolean.valueOf(isDashing));
  }
  
  protected void executeRidersJump(float amount, Player controller) {
    addDeltaMovement(controller.getLookAngle()
        .scale((double)((isInWater() ? 1.2F : 0.5F) * amount) * getAttributeValue(Attributes.MOVEMENT_SPEED) * (double)getBlockSpeedFactor()));
    this.dashCooldown = 40;
    setDashing(true);
    this.needsSync = true;
  }
  
  public void handleStartJump(int jumpScale) {
    makeSound(getDashSound());
    gameEvent(GameEvent.ENTITY_ACTION);
    setDashing(true);
  }
  
  public int getJumpCooldown() {
    return this.dashCooldown;
  }
  
  public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
    if (!this.firstTick && 
      DASH.equals(accessor))
      this.dashCooldown = (this.dashCooldown == 0) ? 40 : this.dashCooldown; 
    super.onSyncedDataUpdated(accessor);
  }
  
  public void handleStopJump() {}
  
  protected void playStepSound(BlockPos pos, BlockState blockState) {}
  
  protected SoundEvent getDashSound() {
    return null;
  }
  
  protected SoundEvent getDashReadySound() {
    return null;
  }
  
  public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
    setPersistenceRequired();
    return super.interact(player, hand, location);
  }
  
  public InteractionResult mobInteract(Player player, InteractionHand hand) {
    ItemStack itemStack = player.getItemInHand(hand);
    if (isBaby())
      return super.mobInteract(player, hand); 
    if (isTame() && player.isSecondaryUseActive()) {
      openCustomInventoryScreen(player);
      return InteractionResult.SUCCESS;
    } 
    if (!itemStack.isEmpty()) {
      if (!level().isClientSide() && !isTame() && isFood(itemStack)) {
        usePlayerItem(player, hand, itemStack);
        tryToTame(player);
        return InteractionResult.SUCCESS_SERVER;
      } 
      if (isFood(itemStack) && getHealth() < getMaxHealth()) {
        feed(player, hand, itemStack, 2.0F, 1.0F);
        return InteractionResult.SUCCESS;
      } 
      InteractionResult interactionResult = itemStack.interactLivingEntity(player, this, hand);
      if (interactionResult.consumesAction())
        return interactionResult; 
    } 
    if (isTame() && !player.isSecondaryUseActive() && !isFood(itemStack)) {
      doPlayerRide(player);
      return InteractionResult.SUCCESS;
    } 
    return super.mobInteract(player, hand);
  }
  
  private void tryToTame(Player player) {
    if (this.random.nextInt(3) == 0) {
      tame(player);
      this.navigation.stop();
      level().broadcastEntityEvent(this, (byte)7);
    } else {
      level().broadcastEntityEvent(this, (byte)6);
    } 
    playEatingSound();
  }
  
  public boolean removeWhenFarAway(double distSqr) {
    return true;
  }
  
  public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
    boolean wasHurt = super.hurtServer(level, source, damage);
    if (wasHurt) {
      Entity entity = source.getEntity();
      if (entity instanceof LivingEntity) {
        LivingEntity sourceEntity = (LivingEntity)entity;
        NautilusAi.setAngerTarget(level, this, sourceEntity);
      } 
    } 
    return wasHurt;
  }
  
  public boolean canBeAffected(MobEffectInstance newEffect) {
    if (newEffect.getEffect() == MobEffects.POISON)
      return false; 
    return super.canBeAffected(newEffect);
  }
  
  public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason, SpawnGroupData groupData) {
    RandomSource random = level.getRandom();
    NautilusAi.initMemories(this, random);
    return super.finalizeSpawn(level, difficulty, spawnReason, groupData);
  }
  
  protected Holder<SoundEvent> getEquipSound(EquipmentSlot slot, ItemStack stack, Equippable equippable) {
    if (slot == EquipmentSlot.SADDLE && isUnderWater())
      return SoundEvents.NAUTILUS_SADDLE_UNDERWATER_EQUIP; 
    if (slot == EquipmentSlot.SADDLE)
      return SoundEvents.NAUTILUS_SADDLE_EQUIP; 
    return super.getEquipSound(slot, stack, equippable);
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
  
  public void openCustomInventoryScreen(Player player) {
    if (!level().isClientSide() && (!isVehicle() || hasPassenger(player)) && isTame())
      player.openNautilusInventory(this, this.inventory); 
  }
  
  public SlotAccess getSlot(int slot) {
    int inventorySlot = slot - 500;
    if (inventorySlot >= 0 && inventorySlot < this.inventory.getContainerSize())
      return this.inventory.getSlot(inventorySlot); 
    return super.getSlot(slot);
  }
  
  public boolean hasInventoryChanged(Container oldInventory) {
    return (this.inventory != oldInventory);
  }
  
  public int getInventoryColumns() {
    return 0;
  }
  
  protected boolean isMobControlled() {
    return getFirstPassenger() instanceof net.minecraft.world.entity.Mob;
  }
  
  protected boolean isAggravated() {
    return (getBrain().hasMemoryValue(MemoryModuleType.ANGRY_AT) || getBrain().hasMemoryValue(MemoryModuleType.ATTACK_TARGET));
  }
  
  public boolean requiresCustomPersistence() {
    return (super.requiresCustomPersistence() || isTame());
  }
}
