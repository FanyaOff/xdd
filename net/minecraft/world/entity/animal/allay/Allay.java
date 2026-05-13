package net.minecraft.world.entity.animal.allay;

import com.google.common.collect.ImmutableList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Vec3i;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.GameEventTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.behavior.BehaviorUtils;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.sensing.SensorType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.InventoryCarrier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.DynamicGameEventListener;
import net.minecraft.world.level.gameevent.EntityPositionSource;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.GameEventListener;
import net.minecraft.world.level.gameevent.PositionSource;
import net.minecraft.world.level.gameevent.vibrations.VibrationSystem;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public class Allay extends PathfinderMob implements InventoryCarrier, VibrationSystem {
  private static final Vec3i ITEM_PICKUP_REACH = new Vec3i(1, 1, 1);
  
  private static final int LIFTING_ITEM_ANIMATION_DURATION = 5;
  
  private static final float DANCING_LOOP_DURATION = 55.0F;
  
  private static final float SPINNING_ANIMATION_DURATION = 15.0F;
  
  private static final int DEFAULT_DUPLICATION_COOLDOWN = 0;
  
  private static final int DUPLICATION_COOLDOWN_TICKS = 6000;
  
  private static final int NUM_OF_DUPLICATION_HEARTS = 3;
  
  public static final int MAX_NOTEBLOCK_DISTANCE = 1024;
  
  private static final EntityDataAccessor<Boolean> DATA_DANCING = SynchedEntityData.defineId(Allay.class, EntityDataSerializers.BOOLEAN);
  
  private static final EntityDataAccessor<Boolean> DATA_CAN_DUPLICATE = SynchedEntityData.defineId(Allay.class, EntityDataSerializers.BOOLEAN);
  
  private static final Brain.Provider<Allay> BRAIN_PROVIDER = Brain.provider(
      List.of(MemoryModuleType.LIKED_PLAYER, MemoryModuleType.LIKED_NOTEBLOCK_POSITION, MemoryModuleType.LIKED_NOTEBLOCK_COOLDOWN_TICKS), 



      
      (Collection)List.of(SensorType.NEAREST_LIVING_ENTITIES, SensorType.NEAREST_PLAYERS, SensorType.HURT_BY, SensorType.NEAREST_ITEMS), paramAllay -> 




      
      AllayAi.getActivities());
  
  public static final ImmutableList<Float> THROW_SOUND_PITCHES = ImmutableList.of(
      Float.valueOf(0.5625F), 
      Float.valueOf(0.625F), 
      Float.valueOf(0.75F), 
      Float.valueOf(0.9375F), 
      Float.valueOf(1.0F), 
      Float.valueOf(1.0F), 
      Float.valueOf(1.125F), 
      Float.valueOf(1.25F), 
      Float.valueOf(1.5F), 
      Float.valueOf(1.875F), 
      Float.valueOf(2.0F), 
      Float.valueOf(2.25F), new Float[] { 2.5F, 
        3.0F, 
        3.75F, 
        4.0F });
  
  private final DynamicGameEventListener<VibrationSystem.Listener> dynamicVibrationListener;
  
  private VibrationSystem.Data vibrationData;
  
  private final VibrationSystem.User vibrationUser;
  
  private final DynamicGameEventListener<JukeboxListener> dynamicJukeboxListener;
  
  private final SimpleContainer inventory = new SimpleContainer(1);
  
  private BlockPos jukeboxPos;
  
  private long duplicationCooldown = 0L;
  
  private float holdingItemAnimationTicks;
  
  private float holdingItemAnimationTicks0;
  
  private float dancingAnimationTicks;
  
  private float spinningAnimationTicks;
  
  private float spinningAnimationTicks0;
  
  public Allay(EntityType<? extends Allay> type, Level level) {
    super((EntityType)type, level);
    this.moveControl = new FlyingMoveControl(this, 20, true);
    setCanPickUpLoot(canPickUpLoot());
    this.vibrationUser = new VibrationUser();
    this.vibrationData = new VibrationSystem.Data();
    this.dynamicVibrationListener = new DynamicGameEventListener<>(new VibrationSystem.Listener(this));
    this.dynamicJukeboxListener = new DynamicGameEventListener<>(new JukeboxListener(this.vibrationUser.getPositionSource(), GameEvent.JUKEBOX_PLAY.value().notificationRadius()));
  }
  
  protected Brain<Allay> makeBrain(Brain.Packed packedBrain) {
    return BRAIN_PROVIDER.makeBrain(this, packedBrain);
  }
  
  public Brain<Allay> getBrain() {
    return (Brain)super.getBrain();
  }
  
  public static AttributeSupplier.Builder createAttributes() {
    return Mob.createMobAttributes()
      .add(Attributes.MAX_HEALTH, 20.0D)
      .add(Attributes.FLYING_SPEED, 0.10000000149011612D)
      .add(Attributes.MOVEMENT_SPEED, 0.10000000149011612D)
      .add(Attributes.ATTACK_DAMAGE, 2.0D);
  }
  
  protected PathNavigation createNavigation(Level level) {
    FlyingPathNavigation flyingPathNavigation = new FlyingPathNavigation(this, level);
    flyingPathNavigation.setCanOpenDoors(false);
    flyingPathNavigation.setCanFloat(true);
    flyingPathNavigation.setRequiredPathLength(48.0F);
    return flyingPathNavigation;
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    super.defineSynchedData(entityData);
    entityData.define(DATA_DANCING, Boolean.valueOf(false));
    entityData.define(DATA_CAN_DUPLICATE, Boolean.valueOf(true));
  }
  
  public void travel(Vec3 input) {
    travelFlying(input, getSpeed());
  }
  
  public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
    if (isLikedPlayer(source.getEntity()))
      return false; 
    return super.hurtServer(level, source, damage);
  }
  
  protected boolean considersEntityAsAlly(Entity other) {
    return (isLikedPlayer(other) || super.considersEntityAsAlly(other));
  }
  
  private boolean isLikedPlayer(Entity other) {
    if (other instanceof Player) {
      Player player = (Player)other;
      Optional<UUID> likedPlayer = getBrain().getMemory(MemoryModuleType.LIKED_PLAYER);
      return (likedPlayer.isPresent() && player.getUUID().equals(likedPlayer.get()));
    } 
    return false;
  }
  
  protected void playStepSound(BlockPos pos, BlockState blockState) {}
  
  protected void checkFallDamage(double ya, boolean onGround, BlockState onState, BlockPos pos) {}
  
  protected SoundEvent getAmbientSound() {
    return hasItemInSlot(EquipmentSlot.MAINHAND) ? SoundEvents.ALLAY_AMBIENT_WITH_ITEM : SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM;
  }
  
  protected SoundEvent getHurtSound(DamageSource source) {
    return SoundEvents.ALLAY_HURT;
  }
  
  protected SoundEvent getDeathSound() {
    return SoundEvents.ALLAY_DEATH;
  }
  
  protected float getSoundVolume() {
    return 0.4F;
  }
  
  protected void customServerAiStep(ServerLevel level) {
    ProfilerFiller profiler = Profiler.get();
    profiler.push("allayBrain");
    getBrain().tick(level, this);
    profiler.pop();
    profiler.push("allayActivityUpdate");
    AllayAi.updateActivity(this);
    profiler.pop();
    super.customServerAiStep(level);
  }
  
  public void aiStep() {
    super.aiStep();
    if (!level().isClientSide() && isAlive() && this.tickCount % 10 == 0)
      heal(1.0F); 
    if (isDancing() && shouldStopDancing() && this.tickCount % 20 == 0) {
      setDancing(false);
      this.jukeboxPos = null;
    } 
    updateDuplicationCooldown();
  }
  
  public void tick() {
    super.tick();
    if (level().isClientSide()) {
      this.holdingItemAnimationTicks0 = this.holdingItemAnimationTicks;
      if (hasItemInHand()) {
        this.holdingItemAnimationTicks = Mth.clamp(this.holdingItemAnimationTicks + 1.0F, 0.0F, 5.0F);
      } else {
        this.holdingItemAnimationTicks = Mth.clamp(this.holdingItemAnimationTicks - 1.0F, 0.0F, 5.0F);
      } 
      if (isDancing()) {
        this.dancingAnimationTicks++;
        this.spinningAnimationTicks0 = this.spinningAnimationTicks;
        if (isSpinning()) {
          this.spinningAnimationTicks++;
        } else {
          this.spinningAnimationTicks--;
        } 
        this.spinningAnimationTicks = Mth.clamp(this.spinningAnimationTicks, 0.0F, 15.0F);
      } else {
        this.dancingAnimationTicks = 0.0F;
        this.spinningAnimationTicks = 0.0F;
        this.spinningAnimationTicks0 = 0.0F;
      } 
    } else {
      VibrationSystem.Ticker.tick(level(), this.vibrationData, this.vibrationUser);
      if (isPanicking())
        setDancing(false); 
    } 
  }
  
  public boolean canPickUpLoot() {
    return (!isOnPickupCooldown() && hasItemInHand());
  }
  
  public boolean hasItemInHand() {
    return !getItemInHand(InteractionHand.MAIN_HAND).isEmpty();
  }
  
  protected boolean canDispenserEquipIntoSlot(EquipmentSlot slot) {
    return false;
  }
  
  private boolean isOnPickupCooldown() {
    return getBrain().checkMemory(MemoryModuleType.ITEM_PICKUP_COOLDOWN_TICKS, MemoryStatus.VALUE_PRESENT);
  }
  
  protected InteractionResult mobInteract(Player player, InteractionHand hand) {
    ItemStack interactionItem = player.getItemInHand(hand);
    ItemStack itemInHand = getItemInHand(InteractionHand.MAIN_HAND);
    if (isDancing() && interactionItem.is(ItemTags.DUPLICATES_ALLAYS) && canDuplicate()) {
      duplicateAllay();
      level().broadcastEntityEvent(this, (byte)18);
      level().playSound(player, this, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 2.0F, 1.0F);
      removeInteractionItem(player, interactionItem);
      return InteractionResult.SUCCESS;
    } 
    if (itemInHand.isEmpty() && !interactionItem.isEmpty()) {
      ItemStack itemToGive = interactionItem.copyWithCount(1);
      setItemInHand(InteractionHand.MAIN_HAND, itemToGive);
      removeInteractionItem(player, interactionItem);
      level().playSound(player, this, SoundEvents.ALLAY_ITEM_GIVEN, SoundSource.NEUTRAL, 2.0F, 1.0F);
      getBrain().setMemory(MemoryModuleType.LIKED_PLAYER, player.getUUID());
      return InteractionResult.SUCCESS;
    } 
    if (!itemInHand.isEmpty() && hand == InteractionHand.MAIN_HAND && interactionItem.isEmpty()) {
      setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
      level().playSound(player, this, SoundEvents.ALLAY_ITEM_TAKEN, SoundSource.NEUTRAL, 2.0F, 1.0F);
      swing(InteractionHand.MAIN_HAND);
      for (ItemStack itemStack : getInventory().removeAllItems())
        BehaviorUtils.throwItem(this, itemStack, position()); 
      getBrain().eraseMemory(MemoryModuleType.LIKED_PLAYER);
      player.addItem(itemInHand);
      return InteractionResult.SUCCESS;
    } 
    return super.mobInteract(player, hand);
  }
  
  public void setJukeboxPlaying(BlockPos jukebox, boolean isPlaying) {
    if (isPlaying) {
      if (!isDancing()) {
        this.jukeboxPos = jukebox;
        setDancing(true);
      } 
    } else if (jukebox.equals(this.jukeboxPos) || this.jukeboxPos == null) {
      this.jukeboxPos = null;
      setDancing(false);
    } 
  }
  
  public SimpleContainer getInventory() {
    return this.inventory;
  }
  
  protected Vec3i getPickupReach() {
    return ITEM_PICKUP_REACH;
  }
  
  public boolean wantsToPickUp(ServerLevel level, ItemStack itemStack) {
    ItemStack itemInHand = getItemInHand(InteractionHand.MAIN_HAND);
    return (!itemInHand.isEmpty() && 
      level.getGameRules().get(GameRules.MOB_GRIEFING) && 
      this.inventory.canAddItem(itemStack) && 
      allayConsidersItemEqual(itemInHand, itemStack));
  }
  
  private boolean allayConsidersItemEqual(ItemStack item1, ItemStack item2) {
    return (ItemStack.isSameItem(item1, item2) && !hasNonMatchingPotion(item1, item2));
  }
  
  private boolean hasNonMatchingPotion(ItemStack itemInHand, ItemStack pickupItem) {
    PotionContents potionInHand = itemInHand.<PotionContents>get(DataComponents.POTION_CONTENTS);
    PotionContents potionInPickupItem = pickupItem.<PotionContents>get(DataComponents.POTION_CONTENTS);
    return !Objects.equals(potionInHand, potionInPickupItem);
  }
  
  protected void pickUpItem(ServerLevel level, ItemEntity entity) {
    InventoryCarrier.pickUpItem(level, this, this, entity);
  }
  
  public boolean isFlapping() {
    return !onGround();
  }
  
  public void updateDynamicGameEventListener(BiConsumer<DynamicGameEventListener<?>, ServerLevel> action) {
    Level level = level();
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      action.accept(this.dynamicVibrationListener, serverLevel);
      action.accept(this.dynamicJukeboxListener, serverLevel);
    } 
  }
  
  public boolean isDancing() {
    return this.entityData.get(DATA_DANCING);
  }
  
  public void setDancing(boolean isDancing) {
    if (level().isClientSide() || !isEffectiveAi() || (isDancing && isPanicking()))
      return; 
    this.entityData.set(DATA_DANCING, Boolean.valueOf(isDancing));
  }
  
  private boolean shouldStopDancing() {
    return (this.jukeboxPos == null || 
      !this.jukeboxPos.closerToCenterThan(position(), (double)GameEvent.JUKEBOX_PLAY.value().notificationRadius()) || 
      !level().getBlockState(this.jukeboxPos).is(Blocks.JUKEBOX));
  }
  
  public float getHoldingItemAnimationProgress(float a) {
    return Mth.lerp(a, this.holdingItemAnimationTicks0, this.holdingItemAnimationTicks) / 5.0F;
  }
  
  public boolean isSpinning() {
    float spinningProgress = this.dancingAnimationTicks % 55.0F;
    return (spinningProgress < 15.0F);
  }
  
  public float getSpinningProgress(float a) {
    return Mth.lerp(a, this.spinningAnimationTicks0, this.spinningAnimationTicks) / 15.0F;
  }
  
  public boolean equipmentHasChanged(ItemStack previous, ItemStack current) {
    return !allayConsidersItemEqual(previous, current);
  }
  
  protected void dropEquipment(ServerLevel level) {
    super.dropEquipment(level);
    this.inventory.removeAllItems().forEach(stack -> spawnAtLocation(level, stack));
    ItemStack itemStack = getItemBySlot(EquipmentSlot.MAINHAND);
    if (!itemStack.isEmpty() && !EnchantmentHelper.has(itemStack, EnchantmentEffectComponents.PREVENT_EQUIPMENT_DROP)) {
      spawnAtLocation(level, itemStack);
      setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
    } 
  }
  
  public boolean removeWhenFarAway(double distSqr) {
    return false;
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    writeInventoryToTag(output);
    output.store("listener", VibrationSystem.Data.CODEC, this.vibrationData);
    output.putLong("DuplicationCooldown", this.duplicationCooldown);
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    readInventoryFromTag(input);
    this.vibrationData = input.<VibrationSystem.Data>read("listener", VibrationSystem.Data.CODEC).orElseGet(net.minecraft.world.level.gameevent.vibrations.VibrationSystem.Data::new);
    setDuplicationCooldown((long)input.getIntOr("DuplicationCooldown", 0));
  }
  
  protected boolean shouldStayCloseToLeashHolder() {
    return false;
  }
  
  private void updateDuplicationCooldown() {
    if (!level().isClientSide() && this.duplicationCooldown > 0L)
      setDuplicationCooldown(this.duplicationCooldown - 1L); 
  }
  
  private void setDuplicationCooldown(long duplicationCooldown) {
    this.duplicationCooldown = duplicationCooldown;
    this.entityData.set(DATA_CAN_DUPLICATE, Boolean.valueOf((duplicationCooldown == 0L)));
  }
  
  private void duplicateAllay() {
    Allay allay = EntityTypes.ALLAY.create(level(), EntitySpawnReason.BREEDING);
    if (allay != null) {
      allay.snapTo(position());
      allay.setPersistenceRequired();
      allay.resetDuplicationCooldown();
      resetDuplicationCooldown();
      level().addFreshEntity(allay);
    } 
  }
  
  private void resetDuplicationCooldown() {
    setDuplicationCooldown(6000L);
  }
  
  private boolean canDuplicate() {
    return this.entityData.get(DATA_CAN_DUPLICATE);
  }
  
  private void removeInteractionItem(Player player, ItemStack interactionItem) {
    interactionItem.consume(1, player);
  }
  
  public Vec3 getLeashOffset() {
    return new Vec3(0.0D, (double)getEyeHeight() * 0.6D, (double)getBbWidth() * 0.1D);
  }
  
  public void handleEntityEvent(byte id) {
    if (id == 18) {
      for (int i = 0; i < 3; i++)
        spawnHeartParticle(); 
    } else {
      super.handleEntityEvent(id);
    } 
  }
  
  private void spawnHeartParticle() {
    double xd = this.random.nextGaussian() * 0.02D;
    double yd = this.random.nextGaussian() * 0.02D;
    double zd = this.random.nextGaussian() * 0.02D;
    level().addParticle(ParticleTypes.HEART, getRandomX(1.0D), getRandomY() + 0.5D, getRandomZ(1.0D), xd, yd, zd);
  }
  
  public VibrationSystem.Data getVibrationData() {
    return this.vibrationData;
  }
  
  public VibrationSystem.User getVibrationUser() {
    return this.vibrationUser;
  }
  
  private class JukeboxListener implements GameEventListener {
    private final PositionSource listenerSource;
    
    private final int listenerRadius;
    
    public JukeboxListener(PositionSource listenerSource, int listenerRadius) {
      this.listenerSource = listenerSource;
      this.listenerRadius = listenerRadius;
    }
    
    public PositionSource getListenerSource() {
      return this.listenerSource;
    }
    
    public int getListenerRadius() {
      return this.listenerRadius;
    }
    
    public boolean handleGameEvent(ServerLevel level, Holder<GameEvent> event, GameEvent.Context context, Vec3 sourcePosition) {
      if (event.is(GameEvent.JUKEBOX_PLAY)) {
        Allay.this.setJukeboxPlaying(BlockPos.containing(sourcePosition), true);
        return true;
      } 
      if (event.is(GameEvent.JUKEBOX_STOP_PLAY)) {
        Allay.this.setJukeboxPlaying(BlockPos.containing(sourcePosition), false);
        return true;
      } 
      return false;
    }
  }
  
  private class VibrationUser implements VibrationSystem.User {
    private static final int VIBRATION_EVENT_LISTENER_RANGE = 16;
    
    private final PositionSource positionSource = new EntityPositionSource(Allay.this, Allay.this.getEyeHeight());
    
    public int getListenerRadius() {
      return 16;
    }
    
    public PositionSource getPositionSource() {
      return this.positionSource;
    }
    
    public boolean canReceiveVibration(ServerLevel level, BlockPos pos, Holder<GameEvent> event, GameEvent.Context context) {
      if (Allay.this.isNoAi())
        return false; 
      Optional<GlobalPos> maybeGlobalPos = Allay.this.getBrain().getMemory(MemoryModuleType.LIKED_NOTEBLOCK_POSITION);
      if (maybeGlobalPos.isEmpty())
        return true; 
      GlobalPos globalPos = maybeGlobalPos.get();
      return (globalPos.isCloseEnough(level.dimension(), Allay.this.blockPosition(), 1024) && globalPos.pos().equals(pos));
    }
    
    public void onReceiveVibration(ServerLevel level, BlockPos pos, Holder<GameEvent> event, Entity sourceEntity, Entity projectileOwner, float receivingDistance) {
      if (event.is(GameEvent.NOTE_BLOCK_PLAY))
        AllayAi.hearNoteblock(Allay.this, new BlockPos(pos)); 
    }
    
    public TagKey<GameEvent> getListenableEvents() {
      return GameEventTags.ALLAY_CAN_LISTEN;
    }
  }
}
