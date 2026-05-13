package net.minecraft.world.entity.monster.cubemob;

import com.google.common.annotations.VisibleForTesting;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Bucketable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Shearable;
import net.minecraft.world.entity.SulfurCubeArchetype;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.LookControl;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.SulfurCubeContent;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

public class SulfurCube extends AbstractCubeMob implements Bucketable, Shearable {
  public static final int SPLIT_COUNT = 2;
  
  public static final int MAX_SIZE = 2;
  
  public static final int MIN_SIZE = 1;
  
  public static final int PICKUP_TIMER_DURATION = 100;
  
  public static final double PUSH_DISTANCE_THRESHOLD = 1.2999999523162842D;
  
  private int pickupTimer = 0;
  
  private boolean floatsInLiquids = false;
  
  private static final double MAX_PLAYER_PUSH_SPEED = 0.5D;
  
  private static final float PLAYER_PUSH_SPEED_SCALE_MULTIPLIER = 0.3F;
  
  private static final float VERTICAL_PUSH_MULTIPLIER = 0.3F;
  
  private static final float DAMAGE_MULTIPLIER_SCALE = 0.6F;
  
  private static final float PUSH_SOUND_THRESHOLD = 0.5F;
  
  private Optional<SulfurCubeArchetype.ExplosionData> explosionData = Optional.empty();
  
  private SulfurCubeArchetype.KnockbackModifiers knockbackModifier = SulfurCubeArchetype.DEFAULT_KNOCKBACK_MODIFIERS;
  
  private int fuse = -1;
  
  private List<SulfurCubeArchetype.ContactDamage> contactDamages = new ArrayList<>();
  
  private static final EntityDataAccessor<Integer> MAX_FUSE = SynchedEntityData.defineId(SulfurCube.class, EntityDataSerializers.INT);
  
  private static final EntityDataAccessor<Boolean> FROM_BUCKET = SynchedEntityData.defineId(SulfurCube.class, EntityDataSerializers.BOOLEAN);
  
  private static final boolean DEFAULT_FROM_BUCKET = false;
  
  private static final float HORIZONTAL_HIT_ANGLE_SCALE = 1.6F;
  
  private static final float VERTICAL_HIT_ANGLE_SCALE = 0.5F;
  
  private static final float VERTICAL_POSITION_ANGLE_SCALE = 0.8F;
  
  public SulfurCube(EntityType<? extends SulfurCube> type, Level level) {
    super((EntityType)type, level);
    this.lookControl = new SulfurCubeLookControl();
    this.moveControl = new SulfurCubeMobMoveControl(this);
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    super.defineSynchedData(entityData);
    entityData.define(FROM_BUCKET, Boolean.valueOf(false));
    entityData.define(MAX_FUSE, Integer.valueOf(-1));
  }
  
  protected void addBehaviourGoals() {
    this.goalSelector.addGoal(2, new SulfurCubeTemptGoal(this, 1.0D, itemStack -> isBaby() ? itemStack.is(ItemTags.SULFUR_CUBE_FOOD) : isSwallowableItem(itemStack), false, 1.0D));
    this.goalSelector.addGoal(3, new SulfurCubeSearchForItemsGoal(this));
  }
  
  public boolean fromBucket() {
    return this.entityData.get(FROM_BUCKET);
  }
  
  public int getFuse() {
    return this.fuse;
  }
  
  public boolean isPrimed() {
    return (getFuse() >= 0);
  }
  
  private void setFuse(int fuse) {
    this.fuse = fuse;
  }
  
  public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
    if (MAX_FUSE.equals(accessor))
      setFuse(this.entityData.get(MAX_FUSE).intValue()); 
    super.onSyncedDataUpdated(accessor);
  }
  
  public void setFromBucket(boolean fromBucket) {
    this.entityData.set(FROM_BUCKET, Boolean.valueOf(fromBucket));
  }
  
  public SoundEvent getPickupSound() {
    return SoundEvents.BUCKET_FILL_SULFUR_CUBE;
  }
  
  public void saveToBucketTag(ItemStack bucket) {
    Bucketable.saveDefaultDataToBucketTag(this, bucket);
    bucket.copyFrom(DataComponents.SULFUR_CUBE_CONTENT, this);
    CustomData.update(DataComponents.BUCKET_ENTITY_DATA, bucket, tag -> {
          tag.putInt("age", getAge());
          tag.putBoolean("age_locked", isAgeLocked());
        });
  }
  
  public boolean canBreatheUnderwater() {
    return (hasBodyItem() || super.canBreatheUnderwater());
  }
  
  protected void travelInFluid(Vec3 input) {
    super.travelInFluid(input);
    if (!hasBodyItem() || !this.floatsInLiquids)
      return; 
    float vibeAmount = 0.2F * Mth.sin((double)((float)this.tickCount * 0.4F));
    double immersion = getFluidHeight(isInWater() ? FluidTags.WATER : FluidTags.LAVA) - getFluidJumpThreshold() + (double)vibeAmount;
    if (immersion > 0.0D)
      setDeltaMovement(getDeltaMovement().add(0.0D, Math.min(1.0D, immersion) * 0.03999999910593033D, 0.0D)); 
  }
  
  public double getFluidJumpThreshold() {
    return (double)getBbHeight() * 0.2D;
  }
  
  public void loadFromBucketTag(CompoundTag tag) {
    Bucketable.loadDefaultDataFromBucketTag(this, tag);
    setAge(tag.getIntOr("age", 0));
    setAgeLocked(tag.getBooleanOr("age_locked", false));
  }
  
  public ItemStack getBucketItemStack() {
    return new ItemStack(Items.SULFUR_CUBE_BUCKET);
  }
  
  protected void addTargetingGoals() {}
  
  public float getLightLevelDependentMagicValue() {
    return 1.0F;
  }
  
  protected boolean isDealsDamage() {
    return false;
  }
  
  public static boolean checkSulfurCubeSpawnRules(EntityType<SulfurCube> type, LevelAccessor level, EntitySpawnReason spawnReason, BlockPos pos, RandomSource random) {
    return true;
  }
  
  public boolean requiresCustomPersistence() {
    return (super.requiresCustomPersistence() || hasBodyItem() || fromBucket());
  }
  
  public boolean canBeLeashed() {
    return hasBodyItem();
  }
  
  public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
    assert false : "Decompilation failed at line #242 -> offsets [0]";
    assert false : "Decompilation failed at line #243 -> offsets [7]";
    assert false : "Decompilation failed at line #244 -> offsets [21]";
    assert false : "Decompilation failed at line #245 -> offsets [27]";
    assert false : "Decompilation failed at line #246 -> offsets [60]";
    assert false : "Decompilation failed at line #247 -> offsets [69]";
    assert false : "Decompilation failed at line #248 -> offsets [79]";
    assert false : "Decompilation failed at line #251 -> offsets [85]";
    assert false : "Decompilation failed at line #253 -> offsets [95]";
    assert false : "Decompilation failed at line #254 -> offsets [105]";
    assert false : "Decompilation failed at line #256 -> offsets [112]";
    assert false : "Decompilation failed at line #257 -> offsets [120]";
    assert false : "Decompilation failed at line #260 -> offsets [122]";
  }
  
  public boolean hasBodyItem() {
    return !getItemBySlot(EquipmentSlot.BODY).isEmpty();
  }
  
  public boolean canExplode() {
    return (this.explosionData.isPresent() && isAlive() && !isPrimed());
  }
  
  @VisibleForTesting
  public List<SulfurCubeArchetype> matchingArchetypes(ItemStack stack) {
    return (List<SulfurCubeArchetype>)level().registryAccess().<SulfurCubeArchetype>lookupOrThrow(Registries.SULFUR_CUBE_ARCHETYPE)
      .stream()
      .filter(arch -> stack.is(arch.items()))
      .collect(Collectors.toCollection(ArrayList::new));
  }
  
  public void tick() {
    tickFuse();
    primeWhenOnPoweredPosition();
    super.tick();
  }
  
  private void tickFuse() {
    if (this.fuse > 0)
      this.fuse--; 
    if (this.explosionData.isEmpty())
      return; 
    if (this.fuse == 0) {
      dropLeash();
      this.dead = true;
      Level level = level();
      if (level instanceof ServerLevel) {
        ServerLevel serverLevel = (ServerLevel)level;
        if (serverLevel.getGameRules().get(GameRules.TNT_EXPLODES))
          serverLevel.explode(this, Explosion.getDefaultDamageSource(level(), this), (getPortalCooldown() > 0) ? PrimedTnt.USED_PORTAL_DAMAGE_CALCULATOR : null, getX(), getY(0.0625D), getZ(), (float)this.explosionData.get().power(), this.explosionData.get().causesFire(), Level.ExplosionInteraction.MOB); 
        triggerOnDeathMobEffects(serverLevel, Entity.RemovalReason.KILLED);
      } 
      discard();
    } 
  }
  
  private void primeWhenOnPoweredPosition() {
    Level level = level();
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      if (canExplode()) {
        BlockPos here = BlockPos.containing(position());
        if (serverLevel.getBestOwnOrNeighbourSignal(here) != 0)
          primeTime(false); 
      } 
    } 
  }
  
  public boolean primeTime(boolean imminent) {
    if (!this.explosionData.isEmpty() && isAlive()) {
      Level level = level();
      if (level instanceof ServerLevel) {
        ServerLevel serverLevel = (ServerLevel)level;
        if (serverLevel.getGameRules().get(GameRules.TNT_EXPLODES) && !isPrimed()) {
          int fuse = this.explosionData.get().fuse();
          int fuseTime = imminent ? PrimedTnt.getRandomShortFuse(fuse, getRandom()) : fuse;
          setInvulnerable(true);
          setFuse(fuseTime);
          this.entityData.set(MAX_FUSE, Integer.valueOf(fuseTime));
          makeSound(SoundEvents.TNT_PRIMED);
          gameEvent(GameEvent.PRIME_FUSE);
          return true;
        } 
      } 
    } 
    return false;
  }
  
  protected void customServerAiStep(ServerLevel level) {
    super.customServerAiStep(level);
    if (this.pickupTimer > 0)
      this.pickupTimer--; 
  }
  
  protected Map<EquipmentSlot, ItemStack> collectEquipmentChanges(Map<EquipmentSlot, ItemStack> lastEquipmentItems) {
    ItemStack previous = lastEquipmentItems.get(EquipmentSlot.BODY);
    ItemStack current = getItemBySlot(EquipmentSlot.BODY);
    if (equipmentHasChanged(previous, current)) {
      if (!current.isEmpty()) {
        removeAllGoals(g -> true);
        setSpeed(0.0F);
      } else {
        registerGoals();
      } 
      for (SulfurCubeArchetype archetype : matchingArchetypes(previous)) {
        for (SulfurCubeArchetype.AttributeEntry mod : archetype.attributeModifiers()) {
          AttributeInstance attr = getAttribute(mod.attribute());
          if (attr != null)
            attr.removeModifier(mod.modifier()); 
        } 
      } 
      this.floatsInLiquids = false;
      this.explosionData = Optional.empty();
      this.contactDamages.clear();
      this.knockbackModifier = SulfurCubeArchetype.DEFAULT_KNOCKBACK_MODIFIERS;
      for (SulfurCubeArchetype archetype : matchingArchetypes(current)) {
        if (archetype.buoyant())
          this.floatsInLiquids = true; 
        if (archetype.explosion().isPresent())
          this.explosionData = archetype.explosion(); 
        if (archetype.contactDamage().isPresent())
          this.contactDamages.add(archetype.contactDamage().get()); 
        this.knockbackModifier = archetype.knockbackModifiers();
        for (SulfurCubeArchetype.AttributeEntry mod : archetype.attributeModifiers()) {
          AttributeInstance attr = getAttribute(mod.attribute());
          if (attr != null)
            attr.addOrUpdateTransientModifier(mod.modifier()); 
        } 
      } 
    } 
    return super.collectEquipmentChanges(lastEquipmentItems);
  }
  
  public float maxUpStep() {
    if (hasBodyItem())
      return 0.0F; 
    return super.maxUpStep();
  }
  
  protected boolean omnidirectionalAirMover() {
    return hasBodyItem();
  }
  
  public boolean canFreeze() {
    if (hasBodyItem())
      return false; 
    return super.canFreeze();
  }
  
  protected InteractionResult mobInteract(Player player, InteractionHand hand) {
    ItemStack heldItem = player.getItemInHand(hand);
    if (isBaby()) {
      if (isFood(heldItem) && canAgeUp()) {
        int age = getAge();
        usePlayerItem(player, hand, heldItem);
        ageUp(getSpeedUpSecondsWhenFeeding(-age), true);
        return InteractionResult.SUCCESS;
      } 
      return super.mobInteract(player, hand);
    } 
    if (isPrimed())
      return InteractionResult.PASS; 
    if (canExplode() && (
      heldItem.is(Items.FLINT_AND_STEEL) || heldItem.is(Items.FIRE_CHARGE))) {
      Level level = level();
      if (level instanceof ServerLevel) {
        ServerLevel serverLevel = (ServerLevel)level;
        if (!serverLevel.getGameRules().get(GameRules.TNT_EXPLODES)) {
          player.sendOverlayMessage(Component.translatable("block.minecraft.tnt.disabled"));
          return InteractionResult.PASS;
        } 
      } 
      primeTime(false);
      if (heldItem.is(Items.FLINT_AND_STEEL)) {
        heldItem.hurtAndBreak(1, player, hand.asEquipmentSlot());
      } else {
        heldItem.consume(1, player);
      } 
      player.awardStat(Stats.ITEM_USED.get(heldItem.getItem()));
      return InteractionResult.SUCCESS_SERVER;
    } 
    if (heldItem.is(Items.SHEARS) && readyForShearing()) {
      Level level = level();
      if (level instanceof ServerLevel) {
        ServerLevel serverLevel = (ServerLevel)level;
        ItemStack itemStackToShear = getItemBySlot(EquipmentSlot.BODY);
        shear(serverLevel, SoundSource.PLAYERS, heldItem);
        gameEvent(GameEvent.SHEAR, player);
        heldItem.hurtAndBreak(1, player, hand.asEquipmentSlot());
        CriteriaTriggers.PLAYER_SHEARED_EQUIPMENT.trigger((ServerPlayer)player, itemStackToShear, this);
      } 
      return InteractionResult.SUCCESS;
    } 
    if (isSwallowableItem(heldItem)) {
      boolean itWorked = equipItem(heldItem);
      if (itWorked) {
        heldItem.consume(1, player);
        gameEvent(GameEvent.ENTITY_INTERACT);
      } 
      return itWorked ? InteractionResult.SUCCESS : InteractionResult.PASS;
    } 
    return Bucketable.bucketMobPickup(player, hand, this).orElse(super.mobInteract(player, hand));
  }
  
  public boolean equipItem(ItemStack heldItem) {
    if (isBaby())
      return false; 
    if (hasBodyItem()) {
      Item swallowedItem = getItemBySlot(EquipmentSlot.BODY).getItem();
      if (heldItem.is(swallowedItem))
        return false; 
      Vec3 equipmentSpawnOffset = getAttachments().getAverage(EntityAttachment.PASSENGER);
      Level level = level();
      if (level instanceof ServerLevel) {
        ServerLevel serverLevel = (ServerLevel)level;
        spawnAtLocation(serverLevel, getItemBySlot(EquipmentSlot.BODY), equipmentSpawnOffset);
      } 
    } 
    setItemSlotAndDropWhenKilled(EquipmentSlot.BODY, heldItem.copyWithCount(1));
    playSound(getAbsorbSound());
    return true;
  }
  
  private void applyContactDamage(Entity entity) {
    Level level = level();
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      for (SulfurCubeArchetype.ContactDamage damage : this.contactDamages)
        entity.hurtServer(serverLevel, new DamageSource(damage.damageType(), damage.attributeToSource() ? this : null), damage.amount().sample(getRandom())); 
    } 
  }
  
  public boolean canBePickedUpWithBucket(ItemStack itemStack) {
    return (itemStack.getItem() == Items.BUCKET);
  }
  
  public EquipmentSlot getEquipmentSlotForItem(ItemStack itemStack) {
    if (isSwallowableItem(itemStack))
      return EquipmentSlot.BODY; 
    return super.getEquipmentSlotForItem(itemStack);
  }
  
  public boolean isEquippableInSlot(ItemStack itemStack, EquipmentSlot slot) {
    if (slot == EquipmentSlot.BODY)
      return isSwallowableItem(itemStack); 
    return super.isEquippableInSlot(itemStack, slot);
  }
  
  public SoundSource getSoundSource() {
    return SoundSource.NEUTRAL;
  }
  
  protected SoundEvent getHurtSound(DamageSource source) {
    if (isTiny())
      return SoundEvents.SULFUR_CUBE_SMALL_HURT; 
    return SoundEvents.SULFUR_CUBE_HURT;
  }
  
  protected SoundEvent getDeathSound() {
    if (isTiny())
      return SoundEvents.SULFUR_CUBE_SMALL_DEATH; 
    return SoundEvents.SULFUR_CUBE_DEATH;
  }
  
  protected SoundEvent getSquishSound() {
    if (isTiny())
      return SoundEvents.SULFUR_CUBE_SMALL_SQUISH; 
    if (hasBodyItem())
      return SoundEvents.SULFUR_CUBE_BOUNCE; 
    return SoundEvents.SULFUR_CUBE_SQUISH;
  }
  
  protected SoundEvent getJumpSound() {
    return isTiny() ? SoundEvents.SULFUR_CUBE_SMALL_JUMP : SoundEvents.SULFUR_CUBE_JUMP;
  }
  
  private SoundEvent getHitSound() {
    return SoundEvents.SULFUR_CUBE_HIT;
  }
  
  private SoundEvent getPushSound() {
    return SoundEvents.SULFUR_CUBE_PUSH;
  }
  
  private SoundEvent getAbsorbSound() {
    return SoundEvents.SULFUR_CUBE_ABSORB;
  }
  
  private SoundEvent getEjectSound() {
    return SoundEvents.SULFUR_CUBE_EJECT;
  }
  
  protected void playStepSound(BlockPos pos, BlockState blockState) {
    if (!hasBodyItem())
      super.playStepSound(pos, blockState); 
  }
  
  protected ParticleOptions getParticleType() {
    return ParticleTypes.SULFUR_CUBE_GOO;
  }
  
  public static AttributeSupplier.Builder createSulfurCubeAttributes() {
    return Mob.createMobAttributes()
      .add(Attributes.TEMPT_RANGE, 8.0D);
  }
  
  public void shear(ServerLevel level, SoundSource soundSource, ItemStack tool) {
    Vec3 equipmentSpawnOffset = getAttachments().getAverage(EntityAttachment.PASSENGER);
    ItemStack itemStackToShear = getItemBySlot(EquipmentSlot.BODY);
    setItemSlot(EquipmentSlot.BODY, ItemStack.EMPTY);
    spawnAtLocation(level, itemStackToShear, equipmentSpawnOffset);
    playSound(getEjectSound());
    this.pickupTimer = 100;
  }
  
  public boolean readyForShearing() {
    return hasBodyItem();
  }
  
  private static class SulfurCubeTemptGoal extends TemptGoal.ForNonPathfinders {
    public SulfurCubeTemptGoal(Mob mob, double speedModifier, Predicate<ItemStack> items, boolean canScare, double stopDistance) {
      super(mob, speedModifier, items, canScare, stopDistance);
      setFlags(EnumSet.of(Goal.Flag.LOOK));
    }
    
    protected void stopNavigation() {
      MoveControl moveControl = this.mob.getMoveControl();
      if (moveControl instanceof AbstractCubeMob.CubeMobMoveControl) {
        AbstractCubeMob.CubeMobMoveControl cubeMobMoveControl = (AbstractCubeMob.CubeMobMoveControl)moveControl;
        cubeMobMoveControl.setWantedMovement(0.0D);
      } 
    }
    
    protected void navigateTowards(Player player) {
      this.mob.lookAt(player, 10.0F, 10.0F);
      MoveControl moveControl = this.mob.getMoveControl();
      if (moveControl instanceof AbstractCubeMob.CubeMobMoveControl) {
        AbstractCubeMob.CubeMobMoveControl cubeMobMoveControl = (AbstractCubeMob.CubeMobMoveControl)moveControl;
        cubeMobMoveControl.setDirection(this.mob.getYRot(), true);
      } 
    }
  }
  
  private static final Predicate<ItemEntity> ALLOWED_ITEMS = e -> (!e.hasPickUpDelay() && e.isAlive() && isSwallowableItem(e.getItem()));
  
  private class SulfurCubeSearchForItemsGoal extends Goal {
    private final SulfurCube sulfurCube;
    
    private ItemEntity targetItem;
    
    public SulfurCubeSearchForItemsGoal(SulfurCube sulfurCube) {
      setFlags(EnumSet.of(Goal.Flag.LOOK));
      this.sulfurCube = sulfurCube;
    }
    
    public boolean canUse() {
      if (this.sulfurCube.isBaby() || this.sulfurCube.pickupTimer > 0)
        return false; 
      this.targetItem = (ItemEntity)getServerLevel(this.sulfurCube).getNearestEntity(this.sulfurCube.level().getEntitiesOfClass(ItemEntity.class, this.sulfurCube.getBoundingBox().inflate(8.0D, 8.0D, 8.0D), SulfurCube.ALLOWED_ITEMS), this.sulfurCube.getX(), this.sulfurCube.getY(), this.sulfurCube.getZ());
      return (this.targetItem != null);
    }
    
    public void tick() {
      SulfurCube.this.lookAt(this.targetItem, 10.0F, 10.0F);
      MoveControl moveControl = SulfurCube.this.getMoveControl();
      if (moveControl instanceof AbstractCubeMob.CubeMobMoveControl) {
        AbstractCubeMob.CubeMobMoveControl cubeMobMoveControl = (AbstractCubeMob.CubeMobMoveControl)moveControl;
        cubeMobMoveControl.setDirection(SulfurCube.this.getYRot(), true);
      } 
    }
  }
  
  public boolean canPickUpLoot() {
    return !hasBodyItem();
  }
  
  private static boolean isSwallowableItem(ItemStack itemStack) {
    return itemStack.is(ItemTags.SULFUR_CUBE_SWALLOWABLE);
  }
  
  public boolean canUseSlot(EquipmentSlot slot) {
    if (slot == EquipmentSlot.BODY)
      return (isAlive() && !isBaby()); 
    return super.canUseSlot(slot);
  }
  
  protected boolean canDispenserEquipIntoSlot(EquipmentSlot slot) {
    return (slot == EquipmentSlot.BODY);
  }
  
  public boolean canHoldItem(ItemStack itemStack) {
    ItemStack heldItemStack = getItemBySlot(EquipmentSlot.BODY);
    return (heldItemStack.isEmpty() && isSwallowableItem(itemStack) && !isBaby());
  }
  
  protected void pickUpItem(ServerLevel level, ItemEntity entity) {
    ItemStack itemStack = entity.getItem();
    if (canHoldItem(itemStack) && this.pickupTimer <= 0) {
      onItemPickup(entity);
      setItemSlot(EquipmentSlot.BODY, itemStack.split(1));
      playSound(getAbsorbSound());
      setGuaranteedDrop(EquipmentSlot.BODY);
      take(entity, 1);
    } 
  }
  
  protected int getBaseExperienceReward(ServerLevel level) {
    return isBaby() ? 0 : (1 + this.random.nextInt(2));
  }
  
  protected int getSplitCount() {
    if (isPrimed())
      return 0; 
    return 2;
  }
  
  protected void setSpawnSize(ServerLevelAccessor level, DifficultyInstance difficulty) {
    if (isBaby()) {
      setSize(1, true);
    } else {
      setSize(2, true);
    } 
  }
  
  public void setSize(int size, boolean updateHealth) {
    super.setSize(size, updateHealth);
    if (updateHealth && size == 1 && !isBaby())
      setBaby(true); 
  }
  
  protected void setUpSplitCube(AbstractCubeMob cubeMob, int halfSize, float xd, float zd) {
    super.setUpSplitCube(cubeMob, halfSize, xd, zd);
    cubeMob.setBaby(true);
  }
  
  public AbstractCubeMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
    SulfurCube sulfurCube = EntityTypes.SULFUR_CUBE.create(level, EntitySpawnReason.BREEDING);
    if (sulfurCube != null)
      sulfurCube.setSize(1, true); 
    return sulfurCube;
  }
  
  private boolean isFood(ItemStack itemStack) {
    return itemStack.is(ItemTags.SULFUR_CUBE_FOOD);
  }
  
  protected void ageBoundaryReached() {
    super.ageBoundaryReached();
    if (!isBaby())
      setSize(2, true); 
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    output.putInt("pickup_timer", this.pickupTimer);
    output.putBoolean("from_bucket", fromBucket());
    output.putInt("fuse", getFuse());
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    this.pickupTimer = input.getIntOr("pickup_timer", 0);
    setFromBucket(input.getBooleanOr("from_bucket", false));
    setFuse(input.getIntOr("fuse", -1));
    this.entityData.set(MAX_FUSE, Integer.valueOf(getFuse()));
    super.readAdditionalSaveData(input);
  }
  
  private class SulfurCubeLookControl extends LookControl {
    private SulfurCubeLookControl() {
      super(SulfurCube.this);
    }
    
    public void tick() {
      if (!SulfurCube.this.hasBodyItem()) {
        super.tick();
        return;
      } 
      float closeAngle = Mth.wrapDegrees90(SulfurCube.this.getYRot());
      SulfurCube.this.setYRot(SulfurCube.this.getYRot() - closeAngle);
      SulfurCube.this.setYHeadRot(SulfurCube.this.getYRot());
    }
  }
  
  protected static class SulfurCubeMobMoveControl<T extends SulfurCube> extends AbstractCubeMob.CubeMobMoveControl<T> {
    public SulfurCubeMobMoveControl(T cubeMob) {
      super(cubeMob);
    }
    
    public void tick() {
      if (!((SulfurCube)this.mob).hasBodyItem())
        super.tick(); 
    }
  }
  
  protected void doPush(Entity entity) {
    super.doPush(entity);
    applyContactDamage(entity);
  }
  
  public void playerTouch(Player player) {
    super.playerTouch(player);
    playerPush(player);
  }
  
  private void playerPush(Player player) {
    if (!hasBodyItem())
      return; 
    Vec3 cubeToPlayer = position().subtract(player.position());
    double playerFeetPosition = player.getY();
    double sulfurCubeBottomPosition = getY();
    double sulfurCubeTopPosition = sulfurCubeBottomPosition + (double)getBbHeight();
    double playerTopPosition = playerFeetPosition + (double)player.getBbHeight();
    if (cubeToPlayer.horizontalDistance() < 1.2999999523162842D && playerFeetPosition <= sulfurCubeTopPosition && playerTopPosition > sulfurCubeBottomPosition) {
      double knockback = Math.max(0.0D, 1.0D - getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
      Vec3 pushDirection = cubeToPlayer.horizontal().normalize().scale(knockback);
      double playerSpeed = player.getKnownSpeed().length() * 2.0D * 0.30000001192092896D;
      playerSpeed = Mth.clamp(playerSpeed, 0.0D, 0.5D);
      Vec3 pushVelocity = new Vec3(pushDirection.x, onGround() ? (knockback * 0.30000001192092896D) : 0.0D, pushDirection.z).scale(playerSpeed);
      this.needsSync = true;
      if (pushVelocity.lengthSqr() > 0.25D)
        playSound(getPushSound()); 
      addDeltaMovement(pushVelocity);
      applyContactDamage(player);
    } 
  }
  
  private Vec2 applyHorizontalHitAngleScale(float horizontalAngleScale, Vec2 originalAngle, Vec3 attackerPosition, Vec3 attackerAimDirection, Vec3 targetCenter) {
    Vec3 attackerToTarget = targetCenter.subtract(attackerPosition).normalize();
    float angleDiff = (float)Math.atan2(attackerAimDirection.x * attackerToTarget.z - attackerAimDirection.z * attackerToTarget.x, attackerAimDirection.x * attackerToTarget.x + attackerAimDirection.z * attackerToTarget.z);
    return originalAngle.rotate((double)(angleDiff * horizontalAngleScale));
  }
  
  private Vec2 applyVerticalHitAnglePowerTransfer(float verticalHitAngleScale, float horizontalPower, float verticalPower, Vec3 attackerPosition, Vec3 attackerAimDirection, Vec3 targetCenteredPosition, float targetHeight) {
    float targetHalfHeight = 0.5F * targetHeight;
    Vec3 targetTopPos = targetCenteredPosition.add(0.0D, (double)targetHalfHeight, 0.0D);
    Vec3 tagetBottomPos = targetCenteredPosition.add(0.0D, (double)-targetHalfHeight, 0.0D);
    Vec3 attackerToTargetTop = targetTopPos.subtract(attackerPosition).normalize();
    Vec3 attackerToTargetBottom = tagetBottomPos.subtract(attackerPosition).normalize();
    float verticalHitAngleFactor = (float)Mth.clampedMap(attackerAimDirection.y, attackerToTargetTop.y, attackerToTargetBottom.y, -1.0D, 1.0D);
    float transferredPowerRatio = Math.abs(verticalHitAngleFactor * verticalHitAngleScale);
    if (verticalHitAngleFactor < 0.0F)
      transferredPowerRatio = -transferredPowerRatio; 
    float px = horizontalPower * (1.0F - transferredPowerRatio);
    float py = verticalPower * (1.0F + transferredPowerRatio);
    return new Vec2(px, py);
  }
  
  private Vec2 applyVerticalPositionAnglePowerRotation(float verticalPositionAngleScale, float horizontalPower, float verticalPower, Vec3 attackerFeetPosition, Vec3 targetFeetPosition) {
    Vec3 attackerFeetToTargetFeet = targetFeetPosition.subtract(attackerFeetPosition);
    float verticalPositionAngle = (float)Math.atan2(-attackerFeetToTargetFeet.y, attackerFeetToTargetFeet.horizontalDistance());
    Vec2 powerBeforeRotation = new Vec2(horizontalPower, verticalPower);
    return powerBeforeRotation.rotate((double)(-verticalPositionAngle * verticalPositionAngleScale));
  }
  
  public void knockback(double power, double xd, double zd, DamageSource source, float damage) {
    if (source.getEntity() == null || !hasBodyItem()) {
      super.knockback(power, xd, zd, source, damage);
      return;
    } 
    float horizontalHitAngleScale = 1.6F;
    float verticalHitAngleScale = 0.5F;
    float verticalPositionAngleScale = 0.8F;
    float horizontalPower = this.knockbackModifier.horizontalPower();
    float verticalPower = this.knockbackModifier.verticalPower();
    Vec2 originalAngle = new Vec2((float)xd, (float)zd);
    Vec2 newAngle = applyHorizontalHitAngleScale(1.6F, originalAngle, 

        
        source.getEntity().getEyePosition(), 
        source.getEntity().getLookAngle().normalize(), 
        getBoundingBox().getCenter());
    Vec2 newPower = applyVerticalHitAnglePowerTransfer(0.5F, horizontalPower, verticalPower, 


        
        source.getEntity().getEyePosition(), 
        source.getEntity().getLookAngle().normalize(), 
        getBoundingBox().getCenter(), 
        getBbHeight());
    horizontalPower = newPower.x;
    verticalPower = newPower.y;
    newPower = applyVerticalPositionAnglePowerRotation(0.8F, horizontalPower, verticalPower, 


        
        source.getEntity().position(), 
        position());
    horizontalPower = newPower.x;
    verticalPower = newPower.y;
    xd = (double)newAngle.x;
    zd = (double)newAngle.y;
    horizontalPower *= Mth.sqrt(damage);
    verticalPower *= Mth.sqrt(damage);
    double knockBackResistance = getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
    horizontalPower *= (float)(1.0D - knockBackResistance);
    verticalPower *= (float)(1.0D - knockBackResistance);
    this.needsSync = true;
    Vec3 deltaMovement = getDeltaMovement();
    horizontalPower *= 0.4F;
    Vec3 horizontalKnockback = new Vec3(xd, 0.0D, zd).normalize().scale((double)horizontalPower);
    setDeltaMovement(deltaMovement.x - horizontalKnockback.x, deltaMovement.y + (double)verticalPower * 1.2D, deltaMovement.z - horizontalKnockback.z);
  }
  
  public <T> T get(DataComponentType<? extends T> type) {
    if (type == DataComponents.SULFUR_CUBE_CONTENT)
      return castComponentValue(type, getSulfurCubeContent(getBodyArmorItem())); 
    return super.get(type);
  }
  
  protected void applyImplicitComponents(DataComponentGetter components) {
    applyImplicitComponentIfPresent(components, DataComponents.SULFUR_CUBE_CONTENT);
    super.applyImplicitComponents(components);
  }
  
  protected <T> boolean applyImplicitComponent(DataComponentType<T> type, T value) {
    if (type == DataComponents.SULFUR_CUBE_CONTENT) {
      setSulfurCubeContent(SulfurCube.<SulfurCubeContent>castComponentValue(DataComponents.SULFUR_CUBE_CONTENT, value));
      return true;
    } 
    return super.applyImplicitComponent(type, value);
  }
  
  private static SulfurCubeContent getSulfurCubeContent(ItemStack itemStack) {
    return itemStack.isEmpty() ? null : SulfurCubeContent.ofNonEmpty(itemStack);
  }
  
  private void setSulfurCubeContent(SulfurCubeContent sulfurCubeContent) {
    setItemSlotAndDropWhenKilled(EquipmentSlot.BODY, sulfurCubeContent.absorbedBlockItemStack().create());
  }
  
  public Vec3 getLeashOffset() {
    return new Vec3(0.0D, (double)(getBbHeight() / 2.0F), 0.0D);
  }
  
  protected void setcubeMobHealth(int actualSize) {
    getAttribute(Attributes.MAX_HEALTH).setBaseValue((double)(4 * actualSize));
  }
}
