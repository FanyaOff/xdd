package net.minecraft.world.entity.projectile;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public class EyeOfEnder extends Entity implements ItemSupplier {
  private static final float MIN_CAMERA_DISTANCE_SQUARED = 12.25F;
  
  private static final float TOO_FAR_SIGNAL_HEIGHT = 8.0F;
  
  private static final float TOO_FAR_DISTANCE = 12.0F;
  
  private static final EntityDataAccessor<ItemStack> DATA_ITEM_STACK = SynchedEntityData.defineId(EyeOfEnder.class, EntityDataSerializers.ITEM_STACK);
  
  private Vec3 target;
  
  private int life;
  
  private boolean surviveAfterDeath;
  
  public EyeOfEnder(EntityType<? extends EyeOfEnder> type, Level level) {
    super(type, level);
  }
  
  public EyeOfEnder(Level level, double x, double y, double z) {
    this(EntityTypes.EYE_OF_ENDER, level);
    setPos(x, y, z);
  }
  
  public void setItem(ItemStack source) {
    if (source.isEmpty()) {
      getEntityData().set(DATA_ITEM_STACK, getDefaultItem());
    } else {
      getEntityData().set(DATA_ITEM_STACK, source.copyWithCount(1));
    } 
  }
  
  public ItemStack getItem() {
    return getEntityData().<ItemStack>get(DATA_ITEM_STACK);
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {
    entityData.define(DATA_ITEM_STACK, getDefaultItem());
  }
  
  public boolean shouldRenderAtSqrDistance(double distance) {
    if (this.tickCount < 2 && distance < 12.25D)
      return false; 
    double size = getBoundingBox().getSize() * 4.0D;
    if (Double.isNaN(size))
      size = 4.0D; 
    size *= 64.0D;
    return (distance < size * size);
  }
  
  public void signalTo(Vec3 target) {
    Vec3 delta = target.subtract(position());
    double horizontalDistance = delta.horizontalDistance();
    if (horizontalDistance > 12.0D) {
      this.target = position().add(delta.x / horizontalDistance * 12.0D, 8.0D, delta.z / horizontalDistance * 12.0D);
    } else {
      this.target = target;
    } 
    this.life = 0;
    this.surviveAfterDeath = (this.random.nextInt(5) > 0);
  }
  
  public void tick() {
    super.tick();
    Vec3 newPosition = position().add(getDeltaMovement());
    if (!level().isClientSide() && this.target != null)
      setDeltaMovement(updateDeltaMovement(getDeltaMovement(), newPosition, this.target)); 
    if (level().isClientSide()) {
      Vec3 particleOrigin = newPosition.subtract(getDeltaMovement().scale(0.25D));
      spawnParticles(particleOrigin, getDeltaMovement());
    } 
    setPos(newPosition);
    if (!level().isClientSide()) {
      this.life++;
      if (this.life > 80 && !level().isClientSide()) {
        playSound(SoundEvents.ENDER_EYE_DEATH, 1.0F, 1.0F);
        discard();
        if (this.surviveAfterDeath) {
          level().addFreshEntity(new ItemEntity(level(), getX(), getY(), getZ(), getItem()));
        } else {
          level().levelEvent(2003, blockPosition(), 0);
        } 
      } 
    } 
  }
  
  private void spawnParticles(Vec3 origin, Vec3 movement) {
    if (isInWater()) {
      for (int i = 0; i < 4; i++)
        level().addParticle(ParticleTypes.BUBBLE, origin.x, origin.y, origin.z, movement.x, movement.y, movement.z); 
    } else {
      level().addParticle(ParticleTypes.PORTAL, origin.x + 
          this.random.nextDouble() * 0.6D - 0.3D, origin.y - 0.5D, origin.z + 
          
          this.random.nextDouble() * 0.6D - 0.3D, movement.x, movement.y, movement.z);
    } 
  }
  
  private static Vec3 updateDeltaMovement(Vec3 oldMovement, Vec3 position, Vec3 target) {
    Vec3 horizontalDelta = new Vec3(target.x - position.x, 0.0D, target.z - position.z);
    double horizontalLength = horizontalDelta.length();
    double wantedSpeed = Mth.lerp(0.0025D, oldMovement.horizontalDistance(), horizontalLength);
    double movementY = oldMovement.y;
    if (horizontalLength < 1.0D) {
      wantedSpeed *= 0.8D;
      movementY *= 0.8D;
    } 
    double wantedMovementY = (position.y - oldMovement.y < target.y) ? 1.0D : -1.0D;
    return horizontalDelta.scale(wantedSpeed / horizontalLength)
      .add(0.0D, movementY + (wantedMovementY - movementY) * 0.015D, 0.0D);
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    output.store("Item", ItemStack.CODEC, getItem());
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    setItem(input.<ItemStack>read("Item", ItemStack.CODEC).orElse(getDefaultItem()));
  }
  
  private ItemStack getDefaultItem() {
    return new ItemStack(Items.ENDER_EYE);
  }
  
  public float getLightLevelDependentMagicValue() {
    return 1.0F;
  }
  
  public boolean isAttackable() {
    return false;
  }
  
  public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
    return false;
  }
}
