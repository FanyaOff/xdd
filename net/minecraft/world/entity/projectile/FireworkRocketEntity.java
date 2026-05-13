package net.minecraft.world.entity.projectile;

import it.unimi.dsi.fastutil.doubles.DoubleDoubleImmutablePair;
import java.util.List;
import java.util.OptionalInt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class FireworkRocketEntity extends Projectile implements ItemSupplier {
  private static final EntityDataAccessor<ItemStack> DATA_ID_FIREWORKS_ITEM = SynchedEntityData.defineId(FireworkRocketEntity.class, EntityDataSerializers.ITEM_STACK);
  
  private static final EntityDataAccessor<OptionalInt> DATA_ATTACHED_TO_TARGET = SynchedEntityData.defineId(FireworkRocketEntity.class, EntityDataSerializers.OPTIONAL_UNSIGNED_INT);
  
  private static final EntityDataAccessor<Boolean> DATA_SHOT_AT_ANGLE = SynchedEntityData.defineId(FireworkRocketEntity.class, EntityDataSerializers.BOOLEAN);
  
  private static final int DEFAULT_LIFE = 0;
  
  private static final int DEFAULT_LIFE_TIME = 0;
  
  private static final boolean DEFAULT_SHOT_AT_ANGLE = false;
  
  private int life = 0;
  
  private int lifetime = 0;
  
  private LivingEntity attachedToEntity;
  
  public FireworkRocketEntity(EntityType<? extends FireworkRocketEntity> type, Level level) {
    super((EntityType)type, level);
  }
  
  public FireworkRocketEntity(Level level, double x, double y, double z, ItemStack sourceItemStack) {
    super(EntityTypes.FIREWORK_ROCKET, level);
    this.life = 0;
    setPos(x, y, z);
    this.entityData.set(DATA_ID_FIREWORKS_ITEM, sourceItemStack.copy());
    int flightCount = 1;
    Fireworks fireworks = sourceItemStack.<Fireworks>get(DataComponents.FIREWORKS);
    if (fireworks != null)
      flightCount += fireworks.flightDuration(); 
    setDeltaMovement(
        this.random.triangle(0.0D, 0.002297D), 0.05D, 
        
        this.random.triangle(0.0D, 0.002297D));
    this.lifetime = 10 * flightCount + this.random.nextInt(6) + this.random.nextInt(7);
  }
  
  public FireworkRocketEntity(Level level, Entity owner, double x, double y, double z, ItemStack sourceItemStack) {
    this(level, x, y, z, sourceItemStack);
    setOwner(owner);
  }
  
  public FireworkRocketEntity(Level level, ItemStack sourceItemStack, LivingEntity stuckTo) {
    this(level, stuckTo, stuckTo.getX(), stuckTo.getY(), stuckTo.getZ(), sourceItemStack);
    this.entityData.set(DATA_ATTACHED_TO_TARGET, OptionalInt.of(stuckTo.getId()));
    this.attachedToEntity = stuckTo;
  }
  
  public FireworkRocketEntity(Level level, ItemStack sourceItemStack, double x, double y, double z, boolean shotAtAngle) {
    this(level, x, y, z, sourceItemStack);
    this.entityData.set(DATA_SHOT_AT_ANGLE, Boolean.valueOf(shotAtAngle));
  }
  
  public FireworkRocketEntity(Level level, ItemStack sourceItemStack, Entity owner, double x, double y, double z, boolean shotAtAngle) {
    this(level, sourceItemStack, x, y, z, shotAtAngle);
    setOwner(owner);
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    entityData.define(DATA_ID_FIREWORKS_ITEM, getDefaultItem());
    entityData.define(DATA_ATTACHED_TO_TARGET, OptionalInt.empty());
    entityData.define(DATA_SHOT_AT_ANGLE, Boolean.valueOf(false));
  }
  
  public boolean shouldRenderAtSqrDistance(double distance) {
    return (distance < 4096.0D && !isAttachedToEntity());
  }
  
  public boolean shouldRender(double camX, double camY, double camZ) {
    return (super.shouldRender(camX, camY, camZ) && !isAttachedToEntity());
  }
  
  public void tick() {
    HitResult hitResult;
    super.tick();
    if (isAttachedToEntity()) {
      if (this.attachedToEntity == null)
        this.entityData.<OptionalInt>get(DATA_ATTACHED_TO_TARGET).ifPresent(id -> {
              Entity ent = level().getEntity(id);
              if (ent instanceof LivingEntity) {
                LivingEntity livingEntity = (LivingEntity)ent;
                this.attachedToEntity = livingEntity;
              } 
            }); 
      if (this.attachedToEntity != null) {
        Vec3 handAngle;
        if (this.attachedToEntity.isFallFlying()) {
          Vec3 lookAngle = this.attachedToEntity.getLookAngle();
          double power = 1.5D;
          double powerAdd = 0.1D;
          Vec3 movement = this.attachedToEntity.getDeltaMovement();
          this.attachedToEntity.setDeltaMovement(movement.add(lookAngle.x * 0.1D + (lookAngle.x * 1.5D - movement.x) * 0.5D, lookAngle.y * 0.1D + (lookAngle.y * 1.5D - movement.y) * 0.5D, lookAngle.z * 0.1D + (lookAngle.z * 1.5D - movement.z) * 0.5D));
          handAngle = this.attachedToEntity.getHandHoldingItemAngle(Items.FIREWORK_ROCKET);
        } else {
          handAngle = Vec3.ZERO;
        } 
        setPos(this.attachedToEntity.getX() + handAngle.x, this.attachedToEntity.getY() + handAngle.y, this.attachedToEntity.getZ() + handAngle.z);
        setDeltaMovement(this.attachedToEntity.getDeltaMovement());
      } 
      hitResult = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
    } else {
      if (!isShotAtAngle()) {
        double horizontalAcceleration = this.horizontalCollision ? 1.0D : 1.15D;
        setDeltaMovement(getDeltaMovement().multiply(horizontalAcceleration, 1.0D, horizontalAcceleration).add(0.0D, 0.04D, 0.0D));
      } 
      Vec3 movement = getDeltaMovement();
      hitResult = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
      move(MoverType.SELF, movement);
      applyEffectsFromBlocks();
      setDeltaMovement(movement);
    } 
    if (!this.noPhysics && isAlive() && hitResult.getType() != HitResult.Type.MISS) {
      hitTargetOrDeflectSelf(hitResult);
      this.needsSync = true;
    } 
    updateRotation();
    if (this.life == 0 && !isSilent())
      level().playSound(null, getX(), getY(), getZ(), SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.AMBIENT, 3.0F, 1.0F); 
    this.life++;
    if (level().isClientSide() && this.life % 2 < 2)
      level().addParticle(ParticleTypes.FIREWORK, getX(), getY(), getZ(), this.random.nextGaussian() * 0.05D, -(getDeltaMovement()).y * 0.5D, this.random.nextGaussian() * 0.05D); 
    if (this.life > this.lifetime) {
      Level level = level();
      if (level instanceof ServerLevel) {
        ServerLevel serverLevel = (ServerLevel)level;
        explode(serverLevel);
      } 
    } 
  }
  
  private void explode(ServerLevel level) {
    level.broadcastEntityEvent(this, (byte)17);
    gameEvent(GameEvent.EXPLODE, getOwner());
    dealExplosionDamage(level);
    discard();
  }
  
  protected void onHitEntity(EntityHitResult hitResult) {
    super.onHitEntity(hitResult);
    Level level = level();
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      explode(serverLevel);
    } 
  }
  
  protected void onHitBlock(BlockHitResult hitResult) {
    BlockPos pos = new BlockPos(hitResult.getBlockPos());
    level().getBlockState(pos).entityInside(level(), pos, this, InsideBlockEffectApplier.NOOP, true);
    Level level = level();
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      if (hasExplosion())
        explode(serverLevel); 
    } 
    super.onHitBlock(hitResult);
  }
  
  private boolean hasExplosion() {
    return !getExplosions().isEmpty();
  }
  
  private void dealExplosionDamage(ServerLevel level) {
    float damageAmount = 0.0F;
    List<FireworkExplosion> explosions = getExplosions();
    if (!explosions.isEmpty())
      damageAmount = 5.0F + (float)(explosions.size() * 2); 
    if (damageAmount > 0.0F) {
      if (this.attachedToEntity != null)
        this.attachedToEntity.hurtServer(level, damageSources().fireworks(this, getOwner()), 5.0F + (float)(explosions.size() * 2)); 
      double radius = 5.0D;
      Vec3 rocketPos = position();
      List<LivingEntity> targets = level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(5.0D));
      for (LivingEntity target : targets) {
        if (target == this.attachedToEntity)
          continue; 
        if (distanceToSqr(target) > 25.0D)
          continue; 
        boolean canSee = false;
        for (int testStep = 0; testStep < 2; testStep++) {
          Vec3 to = new Vec3(target.getX(), target.getY(0.5D * (double)testStep), target.getZ());
          HitResult clip = level().clip(new ClipContext(rocketPos, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
          if (clip.getType() == HitResult.Type.MISS) {
            canSee = true;
            break;
          } 
        } 
        if (canSee) {
          float damage = damageAmount * (float)Math.sqrt((5.0D - (double)distanceTo(target)) / 5.0D);
          target.hurtServer(level, damageSources().fireworks(this, getOwner()), damage);
        } 
      } 
    } 
  }
  
  private boolean isAttachedToEntity() {
    return this.entityData.<OptionalInt>get(DATA_ATTACHED_TO_TARGET).isPresent();
  }
  
  public boolean isShotAtAngle() {
    return this.entityData.get(DATA_SHOT_AT_ANGLE);
  }
  
  public void handleEntityEvent(byte id) {
    if (id == 17 && level().isClientSide()) {
      Vec3 movement = getDeltaMovement();
      level().createFireworks(getX(), getY(), getZ(), movement.x, movement.y, movement.z, getExplosions());
    } 
    super.handleEntityEvent(id);
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    output.putInt("Life", this.life);
    output.putInt("LifeTime", this.lifetime);
    output.store("FireworksItem", ItemStack.CODEC, getItem());
    output.putBoolean("ShotAtAngle", this.entityData.get(DATA_SHOT_AT_ANGLE).booleanValue());
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    this.life = input.getIntOr("Life", 0);
    this.lifetime = input.getIntOr("LifeTime", 0);
    this.entityData.set(DATA_ID_FIREWORKS_ITEM, input.<ItemStack>read("FireworksItem", ItemStack.CODEC).orElse(getDefaultItem()));
    this.entityData.set(DATA_SHOT_AT_ANGLE, Boolean.valueOf(input.getBooleanOr("ShotAtAngle", false)));
  }
  
  private List<FireworkExplosion> getExplosions() {
    ItemStack sourceItemStack = this.entityData.<ItemStack>get(DATA_ID_FIREWORKS_ITEM);
    Fireworks fireworks = sourceItemStack.<Fireworks>get(DataComponents.FIREWORKS);
    return (fireworks != null) ? fireworks.explosions() : List.<FireworkExplosion>of();
  }
  
  public ItemStack getItem() {
    return this.entityData.<ItemStack>get(DATA_ID_FIREWORKS_ITEM);
  }
  
  public boolean isAttackable() {
    return false;
  }
  
  private static ItemStack getDefaultItem() {
    return new ItemStack(Items.FIREWORK_ROCKET);
  }
  
  public DoubleDoubleImmutablePair calculateHorizontalHurtKnockbackDirection(LivingEntity hurtEntity, DamageSource damageSource) {
    double dx = (hurtEntity.position()).x - (position()).x;
    double dz = (hurtEntity.position()).z - (position()).z;
    return DoubleDoubleImmutablePair.of(dx, dz);
  }
}
