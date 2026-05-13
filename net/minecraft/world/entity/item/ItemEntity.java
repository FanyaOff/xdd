package net.minecraft.world.entity.item;

import java.util.List;
import java.util.Objects;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.TraceableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public class ItemEntity extends Entity implements TraceableEntity {
  private static final EntityDataAccessor<ItemStack> DATA_ITEM = SynchedEntityData.defineId(ItemEntity.class, EntityDataSerializers.ITEM_STACK);
  
  private static final float FLOAT_HEIGHT = 0.1F;
  
  public static final float EYE_HEIGHT = 0.2125F;
  
  private static final int LIFETIME = 6000;
  
  private static final int INFINITE_PICKUP_DELAY = 32767;
  
  private static final int INFINITE_LIFETIME = -32768;
  
  public static final int DEFAULT_HEALTH = 5;
  
  private static final short DEFAULT_AGE = 0;
  
  private static final short DEFAULT_PICKUP_DELAY = 0;
  
  private int age = 0;
  
  private int pickupDelay = 0;
  
  private int health = 5;
  
  private EntityReference<Entity> thrower;
  
  private UUID target;
  
  public final float bobOffs;
  
  public ItemEntity(EntityType<? extends ItemEntity> type, Level level) {
    super(type, level);
    this.bobOffs = this.random.nextFloat() * 3.1415927F * 2.0F;
    setYRot(this.random.nextFloat() * 360.0F);
  }
  
  public ItemEntity(Level level, double x, double y, double z, ItemStack itemStack) {
    this(EntityTypes.ITEM, level);
    setPos(x, y, z);
    setItem(itemStack);
    setDeltaMovement(this.random.nextDouble() * 0.2D - 0.1D, 0.2D, this.random.nextDouble() * 0.2D - 0.1D);
  }
  
  public ItemEntity(Level level, double x, double y, double z, ItemStack itemStack, double deltaX, double deltaY, double deltaZ) {
    this(EntityTypes.ITEM, level);
    setPos(x, y, z);
    setItem(itemStack);
    setDeltaMovement(deltaX, deltaY, deltaZ);
  }
  
  public boolean dampensVibrations() {
    return getItem().is(ItemTags.DAMPENS_VIBRATIONS);
  }
  
  public Entity getOwner() {
    return EntityReference.getEntity(this.thrower, level());
  }
  
  public void restoreFrom(Entity oldEntity) {
    super.restoreFrom(oldEntity);
    if (oldEntity instanceof ItemEntity) {
      ItemEntity item = (ItemEntity)oldEntity;
      this.thrower = item.thrower;
    } 
  }
  
  protected Entity.MovementEmission getMovementEmission() {
    return Entity.MovementEmission.NONE;
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    entityData.define(DATA_ITEM, ItemStack.EMPTY);
  }
  
  protected double getDefaultGravity() {
    return 0.04D;
  }
  
  public void tick() {
    if (getItem().isEmpty()) {
      discard();
      return;
    } 
    super.tick();
    if (this.pickupDelay > 0 && this.pickupDelay != 32767)
      this.pickupDelay--; 
    this.xo = getX();
    this.yo = getY();
    this.zo = getZ();
    Vec3 oldMovement = getDeltaMovement();
    if (isInWater() && getFluidHeight(FluidTags.WATER) > 0.10000000149011612D) {
      setUnderwaterMovement();
    } else if (isInLava() && getFluidHeight(FluidTags.LAVA) > 0.10000000149011612D) {
      setUnderLavaMovement();
    } else {
      applyGravity();
    } 
    if (level().isClientSide()) {
      this.noPhysics = false;
    } else {
      this.noPhysics = !level().noCollision(this, getBoundingBox().deflate(1.0E-7D));
      if (this.noPhysics)
        moveTowardsClosestSpace(getX(), ((getBoundingBox()).minY + (getBoundingBox()).maxY) / 2.0D, getZ()); 
    } 
    if (!onGround() || getDeltaMovement().horizontalDistanceSqr() > 9.999999747378752E-6D || (this.tickCount + getId()) % 4 == 0) {
      move(MoverType.SELF, getDeltaMovement());
      applyEffectsFromBlocks();
      float airDrag = getAirDrag();
      float groundFriction = airDrag;
      if (onGround())
        groundFriction *= level().getBlockState(getBlockPosBelowThatAffectsMyMovement()).getBlock().getFriction(); 
      setDeltaMovement(getDeltaMovement().multiply((double)groundFriction, (double)airDrag, (double)groundFriction));
      if (onGround()) {
        Vec3 movement = getDeltaMovement();
        if (movement.y < 0.0D)
          setDeltaMovement(movement.multiply(1.0D, -0.5D, 1.0D)); 
      } 
    } else {
      applyEffectsFromBlocksForLastMovements();
    } 
    boolean moved = (Mth.floor(this.xo) != Mth.floor(getX()) || Mth.floor(this.yo) != Mth.floor(getY()) || Mth.floor(this.zo) != Mth.floor(getZ()));
    int rate = moved ? 2 : 40;
    if (this.tickCount % rate == 0 && 
      !level().isClientSide() && isMergable())
      mergeWithNeighbours(); 
    if (this.age != -32768)
      this.age++; 
    this.needsSync |= updateFluidInteraction();
    if (!level().isClientSide()) {
      double value = getDeltaMovement().subtract(oldMovement).lengthSqr();
      if (value > 0.01D)
        this.needsSync = true; 
    } 
    if (!level().isClientSide() && this.age >= 6000)
      discard(); 
  }
  
  public BlockPos getBlockPosBelowThatAffectsMyMovement() {
    return getOnPos(0.999999F);
  }
  
  private void setUnderwaterMovement() {
    setFluidMovement(0.9900000095367432D);
  }
  
  private void setUnderLavaMovement() {
    setFluidMovement(0.949999988079071D);
  }
  
  private void setFluidMovement(double multiplier) {
    Vec3 movement = getDeltaMovement();
    setDeltaMovement(movement.x * multiplier, movement.y + 
        
        (double)((movement.y < 0.05999999865889549D) ? 5.0E-4F : 0.0F), movement.z * multiplier);
  }
  
  private void mergeWithNeighbours() {
    if (!isMergable())
      return; 
    List<ItemEntity> items = level().getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(0.5D, 0.0D, 0.5D), other -> (other != this && other.isMergable()));
    for (ItemEntity entity : items) {
      if (entity.isMergable()) {
        tryToMerge(entity);
        if (isRemoved())
          break; 
      } 
    } 
  }
  
  private boolean isMergable() {
    ItemStack item = getItem();
    return (isAlive() && this.pickupDelay != 32767 && this.age != -32768 && this.age < 6000 && item.getCount() < item.getMaxStackSize());
  }
  
  private void tryToMerge(ItemEntity other) {
    ItemStack thisItemStack = getItem();
    ItemStack otherItemStack = other.getItem();
    if (!Objects.equals(this.target, other.target) || !areMergable(thisItemStack, otherItemStack))
      return; 
    if (otherItemStack.getCount() < thisItemStack.getCount()) {
      merge(this, thisItemStack, other, otherItemStack);
    } else {
      merge(other, otherItemStack, this, thisItemStack);
    } 
  }
  
  public static boolean areMergable(ItemStack thisItemStack, ItemStack otherItemStack) {
    if (otherItemStack.getCount() + thisItemStack.getCount() > otherItemStack.getMaxStackSize())
      return false; 
    return ItemStack.isSameItemSameComponents(thisItemStack, otherItemStack);
  }
  
  public static ItemStack merge(ItemStack toStack, ItemStack fromStack, int maxCount) {
    int delta = Math.min(Math.min(toStack.getMaxStackSize(), maxCount) - toStack.getCount(), fromStack.getCount());
    ItemStack newToStack = toStack.copyWithCount(toStack.getCount() + delta);
    fromStack.shrink(delta);
    return newToStack;
  }
  
  private static void merge(ItemEntity toItem, ItemStack toStack, ItemStack fromStack) {
    ItemStack newToStack = merge(toStack, fromStack, 64);
    toItem.setItem(newToStack);
  }
  
  private static void merge(ItemEntity toItem, ItemStack toStack, ItemEntity fromItem, ItemStack fromStack) {
    merge(toItem, toStack, fromStack);
    toItem.pickupDelay = Math.max(toItem.pickupDelay, fromItem.pickupDelay);
    toItem.age = Math.min(toItem.age, fromItem.age);
    if (fromStack.isEmpty())
      fromItem.discard(); 
  }
  
  public boolean fireImmune() {
    return (!getItem().canBeHurtBy(damageSources().inFire()) || super.fireImmune());
  }
  
  protected boolean shouldPlayLavaHurtSound() {
    if (this.health <= 0)
      return true; 
    return (this.tickCount % 10 == 0);
  }
  
  public final boolean hurtClient(DamageSource source) {
    if (isInvulnerableToBase(source))
      return false; 
    return getItem().canBeHurtBy(source);
  }
  
  public final boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
    if (isInvulnerableToBase(source))
      return false; 
    if (!level.getGameRules().get(GameRules.MOB_GRIEFING) && source.getEntity() instanceof net.minecraft.world.entity.Mob)
      return false; 
    if (!getItem().canBeHurtBy(source))
      return false; 
    markHurt();
    this.health = (int)((float)this.health - damage);
    gameEvent(GameEvent.ENTITY_DAMAGE, source.getEntity());
    if (this.health <= 0) {
      getItem().onDestroyed(this);
      discard();
    } 
    return true;
  }
  
  public boolean ignoreExplosion(Explosion explosion) {
    if (explosion.shouldAffectBlocklikeEntities())
      return super.ignoreExplosion(explosion); 
    return true;
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    output.putShort("Health", (short)this.health);
    output.putShort("Age", (short)this.age);
    output.putShort("PickupDelay", (short)this.pickupDelay);
    EntityReference.store(this.thrower, output, "Thrower");
    output.storeNullable("Owner", UUIDUtil.CODEC, this.target);
    if (!getItem().isEmpty())
      output.store("Item", ItemStack.CODEC, getItem()); 
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    this.health = input.getShortOr("Health", (short)5);
    this.age = input.getShortOr("Age", (short)0);
    this.pickupDelay = input.getShortOr("PickupDelay", (short)0);
    this.target = input.<UUID>read("Owner", UUIDUtil.CODEC).orElse(null);
    this.thrower = EntityReference.read(input, "Thrower");
    setItem(input.<ItemStack>read("Item", ItemStack.CODEC).orElse(ItemStack.EMPTY));
    if (getItem().isEmpty())
      discard(); 
  }
  
  public void playerTouch(Player player) {
    if (level().isClientSide())
      return; 
    ItemStack itemStack = getItem();
    Item item = itemStack.getItem();
    int orgCount = itemStack.getCount();
    if (this.pickupDelay == 0 && (this.target == null || this.target.equals(player.getUUID())) && player.getInventory().add(itemStack)) {
      player.take(this, orgCount);
      if (itemStack.isEmpty()) {
        discard();
        itemStack.setCount(orgCount);
      } 
      player.awardStat(Stats.ITEM_PICKED_UP.get(item), orgCount);
      player.onItemPickup(this);
    } 
  }
  
  public Component getName() {
    Component name = getCustomName();
    if (name != null)
      return name; 
    return getItem().getItemName();
  }
  
  public boolean isAttackable() {
    return false;
  }
  
  public Entity teleport(TeleportTransition transition) {
    Entity entity = super.teleport(transition);
    if (!level().isClientSide() && entity instanceof ItemEntity) {
      ItemEntity item = (ItemEntity)entity;
      item.mergeWithNeighbours();
    } 
    return entity;
  }
  
  public ItemStack getItem() {
    return getEntityData().<ItemStack>get(DATA_ITEM);
  }
  
  public void setItem(ItemStack itemStack) {
    getEntityData().set(DATA_ITEM, itemStack);
  }
  
  public void setTarget(UUID target) {
    this.target = target;
  }
  
  public void setThrower(Entity thrower) {
    this.thrower = EntityReference.of(thrower);
  }
  
  public int getAge() {
    return this.age;
  }
  
  public void setDefaultPickUpDelay() {
    this.pickupDelay = 10;
  }
  
  public void setNoPickUpDelay() {
    this.pickupDelay = 0;
  }
  
  public void setNeverPickUp() {
    this.pickupDelay = 32767;
  }
  
  public void setPickUpDelay(int ticks) {
    this.pickupDelay = ticks;
  }
  
  public boolean hasPickUpDelay() {
    return (this.pickupDelay > 0);
  }
  
  public void setUnlimitedLifetime() {
    this.age = -32768;
  }
  
  public void setExtendedLifetime() {
    this.age = -6000;
  }
  
  public void makeFakeItem() {
    setNeverPickUp();
    this.age = 5999;
  }
  
  public static float getSpin(float ageInTicks, float bobOffset) {
    return ageInTicks / 20.0F + bobOffset;
  }
  
  public SoundSource getSoundSource() {
    return SoundSource.AMBIENT;
  }
  
  public float getVisualRotationYInDegrees() {
    return 180.0F - getSpin((float)getAge() + 0.5F, this.bobOffs) / 6.2831855F * 360.0F;
  }
  
  public SlotAccess getSlot(int slot) {
    if (slot == 0)
      return SlotAccess.of(this::getItem, this::setItem); 
    return super.getSlot(slot);
  }
}
