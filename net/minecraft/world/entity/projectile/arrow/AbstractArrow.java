package net.minecraft.world.entity.projectile.arrow;

import com.google.common.collect.Lists;
import com.mojang.serialization.Codec;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundGameEventPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.Unit;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

public abstract class AbstractArrow extends Projectile {
  private static final double ARROW_BASE_DAMAGE = 2.0D;
  
  private static final int SHAKE_TIME = 7;
  
  private static final float WATER_INERTIA = 0.6F;
  
  private static final float INERTIA = 0.99F;
  
  private static final short DEFAULT_LIFE = 0;
  
  private static final byte DEFAULT_SHAKE = 0;
  
  private static final boolean DEFAULT_IN_GROUND = false;
  
  private static final boolean DEFAULT_CRIT = false;
  
  private static final byte DEFAULT_PIERCE_LEVEL = 0;
  
  public enum Pickup {
    DISALLOWED, ALLOWED, CREATIVE_ONLY;
    
    public static final Codec<Pickup> LEGACY_CODEC = Codec.BYTE.xmap(Pickup::byOrdinal, p -> (byte)p.ordinal());
    
    public static Pickup byOrdinal(int ordinal) {
      if (ordinal < 0 || ordinal > (values()).length)
        ordinal = 0; 
      return values()[ordinal];
    }
  }
  
  private static final EntityDataAccessor<Byte> ID_FLAGS = SynchedEntityData.defineId(AbstractArrow.class, EntityDataSerializers.BYTE);
  
  private static final EntityDataAccessor<Byte> PIERCE_LEVEL = SynchedEntityData.defineId(AbstractArrow.class, EntityDataSerializers.BYTE);
  
  private static final EntityDataAccessor<Boolean> IN_GROUND = SynchedEntityData.defineId(AbstractArrow.class, EntityDataSerializers.BOOLEAN);
  
  private static final int FLAG_CRIT = 1;
  
  private static final int FLAG_NOPHYSICS = 2;
  
  private BlockState lastState;
  
  protected int inGroundTime;
  
  public Pickup pickup = Pickup.DISALLOWED;
  
  public int shakeTime = 0;
  
  private int life = 0;
  
  private double baseDamage = 2.0D;
  
  private SoundEvent soundEvent;
  
  private IntOpenHashSet piercingIgnoreEntityIds;
  
  private List<Entity> piercedAndKilledEntities;
  
  private ItemStack pickupItemStack;
  
  private ItemStack firedFromWeapon;
  
  protected AbstractArrow(EntityType<? extends AbstractArrow> type, Level level) {
    super((EntityType)type, level);
    this.soundEvent = getDefaultHitGroundSoundEvent();
    this.pickupItemStack = getDefaultPickupItem();
    this.firedFromWeapon = null;
  }
  
  protected AbstractArrow(EntityType<? extends AbstractArrow> type, double x, double y, double z, Level level, ItemStack pickupItemStack, ItemStack firedFromWeapon) {
    this(type, level);
    this.pickupItemStack = pickupItemStack.copy();
    applyComponentsFromItemStack(pickupItemStack);
    Unit intangible = pickupItemStack.<Unit>remove(DataComponents.INTANGIBLE_PROJECTILE);
    if (intangible != null)
      this.pickup = Pickup.CREATIVE_ONLY; 
    setPos(x, y, z);
    if (firedFromWeapon != null && level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      if (firedFromWeapon.isEmpty())
        throw new IllegalArgumentException("Invalid weapon firing an arrow"); 
      this.firedFromWeapon = firedFromWeapon.copy();
      int pierceLevel = EnchantmentHelper.getPiercingCount(serverLevel, firedFromWeapon, this.pickupItemStack);
      if (pierceLevel > 0)
        setPierceLevel((byte)pierceLevel); 
    } 
  }
  
  protected AbstractArrow(EntityType<? extends AbstractArrow> type, LivingEntity mob, Level level, ItemStack pickupItemStack, ItemStack firedFromWeapon) {
    this(type, mob.getX(), mob.getEyeY() - 0.10000000149011612D, mob.getZ(), level, pickupItemStack, firedFromWeapon);
    setOwner(mob);
  }
  
  public void setSoundEvent(SoundEvent soundEvent) {
    this.soundEvent = soundEvent;
  }
  
  public boolean shouldRenderAtSqrDistance(double distance) {
    double size = getBoundingBox().getSize() * 10.0D;
    if (Double.isNaN(size))
      size = 1.0D; 
    size *= 64.0D * getViewScale();
    return (distance < size * size);
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    entityData.define(ID_FLAGS, Byte.valueOf((byte)0));
    entityData.define(PIERCE_LEVEL, Byte.valueOf((byte)0));
    entityData.define(IN_GROUND, Boolean.valueOf(false));
  }
  
  public void shoot(double xd, double yd, double zd, float pow, float uncertainty) {
    super.shoot(xd, yd, zd, pow, uncertainty);
    this.life = 0;
  }
  
  public void lerpMotion(Vec3 movement) {
    super.lerpMotion(movement);
    this.life = 0;
    if (isInGround() && movement.lengthSqr() > 0.0D)
      setInGround(false); 
  }
  
  public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
    super.onSyncedDataUpdated(accessor);
    if (!this.firstTick && this.shakeTime <= 0 && accessor.equals(IN_GROUND) && isInGround())
      this.shakeTime = 7; 
  }
  
  public void tick() {
    float yRot;
    boolean physicsEnabled = !isNoPhysics();
    Vec3 movement = getDeltaMovement();
    BlockPos blockPos = blockPosition();
    BlockState blockState = level().getBlockState(blockPos);
    if (!blockState.isAir() && physicsEnabled) {
      VoxelShape shape = blockState.getCollisionShape(level(), blockPos);
      if (!shape.isEmpty()) {
        Vec3 position = position();
        for (AABB aabb : shape.toAabbs()) {
          if (aabb.move(blockPos).contains(position)) {
            setDeltaMovement(Vec3.ZERO);
            setInGround(true);
            break;
          } 
        } 
      } 
    } 
    if (this.shakeTime > 0)
      this.shakeTime--; 
    if (isInWaterOrRain())
      clearFire(); 
    if (isInGround() && physicsEnabled) {
      if (!level().isClientSide())
        if (this.lastState != blockState && shouldFall()) {
          startFalling();
        } else {
          tickDespawn();
        }  
      this.inGroundTime++;
      if (isAlive())
        applyEffectsFromBlocks(); 
      if (!level().isClientSide())
        setSharedFlagOnFire((getRemainingFireTicks() > 0)); 
      return;
    } 
    this.inGroundTime = 0;
    Vec3 originalPosition = position();
    if (isInWater()) {
      applyInertia(getWaterInertia());
      addBubbleParticles(originalPosition);
    } 
    if (isCritArrow())
      for (int i = 0; i < 4; i++)
        level().addParticle(ParticleTypes.CRIT, originalPosition.x + movement.x * (double)i / 4.0D, originalPosition.y + movement.y * (double)i / 4.0D, originalPosition.z + movement.z * (double)i / 4.0D, -movement.x, -movement.y + 0.2D, -movement.z);  
    if (!physicsEnabled) {
      yRot = (float)(Mth.atan2(-movement.x, -movement.z) * 57.2957763671875D);
    } else {
      yRot = (float)(Mth.atan2(movement.x, movement.z) * 57.2957763671875D);
    } 
    float xRot = (float)(Mth.atan2(movement.y, movement.horizontalDistance()) * 57.2957763671875D);
    setXRot(lerpRotation(getXRot(), xRot));
    setYRot(lerpRotation(getYRot(), yRot));
    checkLeftOwner();
    if (physicsEnabled) {
      BlockHitResult blockHitResult = level().clipIncludingBorder(new ClipContext(originalPosition, originalPosition.add(movement), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
      stepMoveAndHit(blockHitResult);
    } else {
      setPos(originalPosition.add(movement));
      applyEffectsFromBlocks();
    } 
    if (!isInWater())
      applyInertia(getAirDrag()); 
    if (physicsEnabled && !isInGround())
      applyGravity(); 
    super.tick();
  }
  
  protected float getAirDrag() {
    return 0.99F;
  }
  
  private void stepMoveAndHit(BlockHitResult blockHitResult) {
    while (isAlive()) {
      Vec3 initialPosition = position();
      ArrayList<EntityHitResult> entitiesHit = new ArrayList<>(findHitEntities(initialPosition, blockHitResult.getLocation()));
      entitiesHit.sort(Comparator.comparingDouble(c -> initialPosition.distanceToSqr(c.getEntity().position())));
      EntityHitResult firstEntityHit = entitiesHit.isEmpty() ? null : entitiesHit.getFirst();
      Vec3 nextLocation = Objects.<HitResult>requireNonNullElse(firstEntityHit, blockHitResult).getLocation();
      setPos(nextLocation);
      applyEffectsFromBlocks(initialPosition, nextLocation);
      if (this.portalProcess != null && this.portalProcess.isInsidePortalThisTick())
        handlePortal(); 
      if (entitiesHit.isEmpty()) {
        if (isAlive() && blockHitResult.getType() != HitResult.Type.MISS) {
          hitTargetOrDeflectSelf(blockHitResult);
          this.needsSync = true;
          break;
        } 
        break;
      } 
      if (isAlive() && !this.noPhysics) {
        ProjectileDeflection deflection = hitTargetsOrDeflectSelf(entitiesHit);
        this.needsSync = true;
        if (getPierceLevel() <= 0 || deflection != ProjectileDeflection.NONE)
          break; 
      } 
    } 
  }
  
  private ProjectileDeflection hitTargetsOrDeflectSelf(Collection<EntityHitResult> entityHitResults) {
    for (EntityHitResult e : entityHitResults) {
      ProjectileDeflection deflection = hitTargetOrDeflectSelf(e);
      if (!isAlive() || deflection != ProjectileDeflection.NONE)
        return deflection; 
    } 
    return ProjectileDeflection.NONE;
  }
  
  private void applyInertia(float inertia) {
    Vec3 movement = getDeltaMovement();
    setDeltaMovement(movement.scale((double)inertia));
  }
  
  private void addBubbleParticles(Vec3 position) {
    Vec3 movement = getDeltaMovement();
    for (int i = 0; i < 4; i++) {
      float s = 0.25F;
      level().addParticle(ParticleTypes.BUBBLE, position.x - movement.x * 0.25D, position.y - movement.y * 0.25D, position.z - movement.z * 0.25D, movement.x, movement.y, movement.z);
    } 
  }
  
  protected double getDefaultGravity() {
    return 0.05D;
  }
  
  private boolean shouldFall() {
    return (isInGround() && level().noCollision(new AABB(position(), position()).inflate(0.06D)));
  }
  
  private void startFalling() {
    setInGround(false);
    Vec3 deltaMovement = getDeltaMovement();
    setDeltaMovement(deltaMovement.multiply(
          (double)(this.random.nextFloat() * 0.2F), 
          (double)(this.random.nextFloat() * 0.2F), 
          (double)(this.random.nextFloat() * 0.2F)));
    this.life = 0;
  }
  
  protected boolean isInGround() {
    return this.entityData.get(IN_GROUND);
  }
  
  protected void setInGround(boolean inGround) {
    this.entityData.set(IN_GROUND, Boolean.valueOf(inGround));
  }
  
  public boolean isPushedByFluid() {
    return !isInGround();
  }
  
  public void move(MoverType moverType, Vec3 delta) {
    super.move(moverType, delta);
    if (moverType != MoverType.SELF && shouldFall())
      startFalling(); 
  }
  
  protected void tickDespawn() {
    this.life++;
    if (this.life >= 1200)
      discard(); 
  }
  
  private void resetPiercedEntities() {
    if (this.piercedAndKilledEntities != null)
      this.piercedAndKilledEntities.clear(); 
    if (this.piercingIgnoreEntityIds != null)
      this.piercingIgnoreEntityIds.clear(); 
  }
  
  public void onItemBreak(Item item) {
    this.firedFromWeapon = null;
  }
  
  public void onAboveBubbleColumn(boolean dragDown, BlockPos pos) {
    if (isInGround())
      return; 
    super.onAboveBubbleColumn(dragDown, pos);
  }
  
  public void onInsideBubbleColumn(boolean dragDown) {
    if (isInGround())
      return; 
    super.onInsideBubbleColumn(dragDown);
  }
  
  public void push(double xa, double ya, double za) {
    if (isInGround())
      return; 
    super.push(xa, ya, za);
  }
  
  protected void onHitEntity(EntityHitResult hitResult) {
    super.onHitEntity(hitResult);
    Entity entity = hitResult.getEntity();
    float pow = (float)getDeltaMovement().length();
    double arrowDamage = this.baseDamage;
    Entity currentOwner = getOwner();
    DamageSource damageSource = damageSources().arrow(this, (currentOwner != null) ? currentOwner : this);
    if (getWeaponItem() != null) {
      Level level = level();
      if (level instanceof ServerLevel) {
        ServerLevel serverLevel = (ServerLevel)level;
        arrowDamage = (double)EnchantmentHelper.modifyDamage(serverLevel, getWeaponItem(), entity, damageSource, (float)arrowDamage);
      } 
    } 
    int damage = Mth.ceil(Mth.clamp((double)pow * arrowDamage, 0.0D, Integer.MAX_VALUE));
    if (getPierceLevel() > 0) {
      if (this.piercingIgnoreEntityIds == null)
        this.piercingIgnoreEntityIds = new IntOpenHashSet(5); 
      if (this.piercedAndKilledEntities == null)
        this.piercedAndKilledEntities = Lists.newArrayListWithCapacity(5); 
      if (this.piercingIgnoreEntityIds.size() < getPierceLevel() + 1) {
        this.piercingIgnoreEntityIds.add(entity.getId());
      } else {
        discard();
        return;
      } 
    } 
    if (isCritArrow()) {
      long dmgIncrease = (long)this.random.nextInt(damage / 2 + 2);
      damage = (int)Math.min(dmgIncrease + (long)damage, Integer.MAX_VALUE);
    } 
    if (currentOwner instanceof LivingEntity) {
      LivingEntity livingOwner = (LivingEntity)currentOwner;
      livingOwner.setLastHurtMob(entity);
    } 
    boolean isEnderman = entity.is(EntityTypes.ENDERMAN);
    int remainingFireTicks = entity.getRemainingFireTicks();
    if (isOnFire() && !isEnderman)
      entity.igniteForSeconds(5.0F); 
    if (entity.hurtOrSimulate(damageSource, (float)damage)) {
      if (isEnderman)
        return; 
      if (entity instanceof LivingEntity) {
        LivingEntity mob = (LivingEntity)entity;
        if (!level().isClientSide() && getPierceLevel() <= 0)
          mob.setArrowCount(mob.getArrowCount() + 1); 
        doKnockback(mob, damageSource);
        Level level = level();
        if (level instanceof ServerLevel) {
          ServerLevel serverLevel = (ServerLevel)level;
          EnchantmentHelper.doPostAttackEffectsWithItemSource(serverLevel, mob, damageSource, getWeaponItem());
        } 
        doPostHurtEffects(mob);
        if (mob instanceof Player && currentOwner instanceof ServerPlayer) {
          ServerPlayer ownerPlayer = (ServerPlayer)currentOwner;
          if (!isSilent() && mob != ownerPlayer)
            ownerPlayer.connection.send(new ClientboundGameEventPacket(ClientboundGameEventPacket.PLAY_ARROW_HIT_SOUND, 0.0F)); 
        } 
        if (!entity.isAlive() && this.piercedAndKilledEntities != null)
          this.piercedAndKilledEntities.add(mob); 
        if (!level().isClientSide() && currentOwner instanceof ServerPlayer) {
          ServerPlayer player = (ServerPlayer)currentOwner;
          if (this.piercedAndKilledEntities != null) {
            CriteriaTriggers.KILLED_BY_ARROW.trigger(player, this.piercedAndKilledEntities, this.firedFromWeapon);
          } else if (!entity.isAlive()) {
            CriteriaTriggers.KILLED_BY_ARROW.trigger(player, List.of(entity), this.firedFromWeapon);
          } 
        } 
      } 
      playSound(this.soundEvent, 1.0F, 1.2F / (this.random.nextFloat() * 0.2F + 0.9F));
      if (getPierceLevel() <= 0)
        discard(); 
    } else {
      entity.setRemainingFireTicks(remainingFireTicks);
      deflect(ProjectileDeflection.REVERSE, entity, this.owner, false);
      setDeltaMovement(getDeltaMovement().scale(0.2D));
      Level level = level();
      if (level instanceof ServerLevel) {
        ServerLevel serverLevel = (ServerLevel)level;
        if (getDeltaMovement().lengthSqr() < 1.0E-7D) {
          if (this.pickup == Pickup.ALLOWED)
            spawnAtLocation(serverLevel, getPickupItem(), 0.1F); 
          discard();
        } 
      } 
    } 
  }
  
  protected void doKnockback(LivingEntity mob, DamageSource damageSource) {
    assert false : "Decompilation failed at line #533 -> offsets [0]";
    assert false : "Decompilation failed at line #534 -> offsets [46]";
    assert false : "Decompilation failed at line #535 -> offsets [52]";
    assert false : "Decompilation failed at line #536 -> offsets [67]";
    assert false : "Decompilation failed at line #537 -> offsets [93]";
    assert false : "Decompilation failed at line #538 -> offsets [103]";
    assert false : "Decompilation failed at line #541 -> offsets [120]";
  }
  
  protected void onHitBlock(BlockHitResult hitResult) {
    this.lastState = level().getBlockState(hitResult.getBlockPos());
    super.onHitBlock(hitResult);
    ItemStack weaponItem = getWeaponItem();
    Level level = level();
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      if (weaponItem != null)
        hitBlockEnchantmentEffects(serverLevel, hitResult, weaponItem); 
    } 
    Vec3 movement = getDeltaMovement();
    Vec3 offsetDirection = new Vec3(Math.signum(movement.x), Math.signum(movement.y), Math.signum(movement.z));
    Vec3 scaledMovement = offsetDirection.scale(0.05000000074505806D);
    setPos(position().subtract(scaledMovement));
    setDeltaMovement(Vec3.ZERO);
    playSound(getHitGroundSoundEvent(), 1.0F, 1.2F / (this.random.nextFloat() * 0.2F + 0.9F));
    setInGround(true);
    this.shakeTime = 7;
    setCritArrow(false);
    setPierceLevel((byte)0);
    setSoundEvent(SoundEvents.ARROW_HIT);
    resetPiercedEntities();
  }
  
  protected void hitBlockEnchantmentEffects(ServerLevel serverLevel, BlockHitResult hitResult, ItemStack weapon) {
    Vec3 compensatedHitPosition = hitResult.getBlockPos().clampLocationWithin(hitResult.getLocation());
    Entity entity = getOwner();
    LivingEntity livingOwner = (LivingEntity)entity;
    EnchantmentHelper.onHitBlock(serverLevel, weapon, (entity instanceof LivingEntity) ? livingOwner : null, this, null, compensatedHitPosition, serverLevel.getBlockState(hitResult.getBlockPos()), item -> this.firedFromWeapon = null);
  }
  
  public ItemStack getWeaponItem() {
    return this.firedFromWeapon;
  }
  
  protected SoundEvent getDefaultHitGroundSoundEvent() {
    return SoundEvents.ARROW_HIT;
  }
  
  protected final SoundEvent getHitGroundSoundEvent() {
    return this.soundEvent;
  }
  
  protected void doPostHurtEffects(LivingEntity mob) {}
  
  protected EntityHitResult findHitEntity(Vec3 from, Vec3 to) {
    return ProjectileUtil.getEntityHitResult(level(), this, from, to, getBoundingBox().expandTowards(getDeltaMovement()).inflate(1.0D), this::canHitEntity);
  }
  
  protected Collection<EntityHitResult> findHitEntities(Vec3 from, Vec3 to) {
    return ProjectileUtil.getManyEntityHitResult(level(), this, from, to, getBoundingBox().expandTowards(getDeltaMovement()).inflate(1.0D), this::canHitEntity, false);
  }
  
  protected boolean canHitEntity(Entity entity) {
    if (entity instanceof Player) {
      Player playerEntity = (Player)entity;
      Entity entity1 = getOwner();
      if (entity1 instanceof Player) {
        Player player = (Player)entity1;
        if (!player.canHarmPlayer(playerEntity))
          return false; 
      } 
    } 
    return (super.canHitEntity(entity) && (this.piercingIgnoreEntityIds == null || !this.piercingIgnoreEntityIds.contains(entity.getId())));
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    output.putShort("life", (short)this.life);
    output.storeNullable("inBlockState", BlockState.CODEC, this.lastState);
    output.putByte("shake", (byte)this.shakeTime);
    output.putBoolean("inGround", isInGround());
    output.store("pickup", Pickup.LEGACY_CODEC, this.pickup);
    output.putDouble("damage", this.baseDamage);
    output.putBoolean("crit", isCritArrow());
    output.putByte("PierceLevel", getPierceLevel());
    output.store("SoundEvent", BuiltInRegistries.SOUND_EVENT.byNameCodec(), this.soundEvent);
    output.store("item", ItemStack.CODEC, this.pickupItemStack);
    output.storeNullable("weapon", ItemStack.CODEC, this.firedFromWeapon);
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    this.life = input.getShortOr("life", (short)0);
    this.lastState = input.<BlockState>read("inBlockState", BlockState.CODEC).orElse(null);
    this.shakeTime = input.getByteOr("shake", (byte)0) & 0xFF;
    setInGround(input.getBooleanOr("inGround", false));
    this.baseDamage = input.getDoubleOr("damage", 2.0D);
    this.pickup = input.<Pickup>read("pickup", Pickup.LEGACY_CODEC).orElse(Pickup.DISALLOWED);
    setCritArrow(input.getBooleanOr("crit", false));
    setPierceLevel(input.getByteOr("PierceLevel", (byte)0));
    this.soundEvent = input.<SoundEvent>read("SoundEvent", BuiltInRegistries.SOUND_EVENT.byNameCodec()).orElse(getDefaultHitGroundSoundEvent());
    setPickupItemStack(input.<ItemStack>read("item", ItemStack.CODEC).orElse(getDefaultPickupItem()));
    this.firedFromWeapon = input.<ItemStack>read("weapon", ItemStack.CODEC).orElse(null);
  }
  
  public void setOwner(Entity owner) {
    assert false : "Decompilation failed at line #644 -> offsets [0]";
    assert false : "Decompilation failed at line #646 -> offsets [5]";
    assert false : "Decompilation failed at line #647 -> offsets [44]";
    assert false : "Decompilation failed at line #648 -> offsets [71]";
    assert false : "Decompilation failed at line #649 -> offsets [83]";
    assert false : "Decompilation failed at line #650 -> offsets [90]";
    assert false : "Decompilation failed at line #651 -> offsets [93]";
  }
  
  public void playerTouch(Player player) {
    if (level().isClientSide() || (!isInGround() && !isNoPhysics()) || this.shakeTime > 0)
      return; 
    if (tryPickup(player)) {
      player.take(this, 1);
      discard();
    } 
  }
  
  protected boolean tryPickup(Player player) {
    switch (this.pickup.ordinal()) {
      default:
        throw new MatchException(null, null);
      case 0:
      
      case 1:
      
      case 2:
        break;
    } 
    return 

      
      player.hasInfiniteMaterials();
  }
  
  protected ItemStack getPickupItem() {
    return this.pickupItemStack.copy();
  }
  
  protected Entity.MovementEmission getMovementEmission() {
    return Entity.MovementEmission.NONE;
  }
  
  public ItemStack getPickupItemStackOrigin() {
    return this.pickupItemStack;
  }
  
  public void setBaseDamage(double baseDamage) {
    this.baseDamage = baseDamage;
  }
  
  public boolean isAttackable() {
    return is(EntityTypeTags.REDIRECTABLE_PROJECTILE);
  }
  
  public void setCritArrow(boolean critArrow) {
    setFlag(1, critArrow);
  }
  
  private void setPierceLevel(byte pieceLevel) {
    this.entityData.set(PIERCE_LEVEL, Byte.valueOf(pieceLevel));
  }
  
  private void setFlag(int flag, boolean value) {
    byte flags = this.entityData.get(ID_FLAGS);
    if (value) {
      this.entityData.set(ID_FLAGS, Byte.valueOf((byte)(flags | flag)));
    } else {
      this.entityData.set(ID_FLAGS, Byte.valueOf((byte)(flags & (flag ^ 0xFFFFFFFF))));
    } 
  }
  
  protected void setPickupItemStack(ItemStack itemStack) {
    if (!itemStack.isEmpty()) {
      this.pickupItemStack = itemStack;
    } else {
      this.pickupItemStack = getDefaultPickupItem();
    } 
  }
  
  public boolean isCritArrow() {
    byte flags = this.entityData.get(ID_FLAGS);
    return ((flags & 0x1) != 0);
  }
  
  public byte getPierceLevel() {
    return this.entityData.get(PIERCE_LEVEL);
  }
  
  public void setBaseDamageFromMob(float power) {
    setBaseDamage((double)(power * 2.0F) + this.random.triangle((double)level().getDifficulty().getId() * 0.11D, 0.57425D));
  }
  
  protected float getWaterInertia() {
    return 0.6F;
  }
  
  public void setNoPhysics(boolean noPhysics) {
    this.noPhysics = noPhysics;
    setFlag(2, noPhysics);
  }
  
  public boolean isNoPhysics() {
    if (!level().isClientSide())
      return this.noPhysics; 
    return ((this.entityData.get(ID_FLAGS) & 0x2) != 0);
  }
  
  public boolean isPickable() {
    return (super.isPickable() && !isInGround());
  }
  
  public SlotAccess getSlot(int slot) {
    if (slot == 0)
      return SlotAccess.of(this::getPickupItemStackOrigin, this::setPickupItemStack); 
    return super.getSlot(slot);
  }
  
  protected boolean shouldBounceOnWorldBorder() {
    return true;
  }
  
  protected abstract ItemStack getDefaultPickupItem();
}
