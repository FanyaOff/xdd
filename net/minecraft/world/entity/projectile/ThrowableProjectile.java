package net.minecraft.world.entity.projectile;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public abstract class ThrowableProjectile extends Projectile {
  private static final float MIN_CAMERA_DISTANCE_SQUARED = 12.25F;
  
  protected ThrowableProjectile(EntityType<? extends ThrowableProjectile> type, Level level) {
    super((EntityType)type, level);
  }
  
  protected ThrowableProjectile(EntityType<? extends ThrowableProjectile> type, double x, double y, double z, Level level) {
    this(type, level);
    setPos(x, y, z);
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
  
  public boolean canUsePortal(boolean ignorePassenger) {
    return true;
  }
  
  public void tick() {
    Vec3 newPosition;
    handleFirstTickBubbleColumn();
    applyGravity();
    applyInertia();
    HitResult result = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
    if (result.getType() != HitResult.Type.MISS) {
      newPosition = result.getLocation();
    } else {
      newPosition = position().add(getDeltaMovement());
    } 
    setPos(newPosition);
    updateRotation();
    applyEffectsFromBlocks();
    super.tick();
    if (result.getType() != HitResult.Type.MISS && isAlive())
      hitTargetOrDeflectSelf(result); 
  }
  
  private void applyInertia() {
    float inertia;
    Vec3 movement = getDeltaMovement();
    Vec3 position = position();
    if (isInWater()) {
      for (int i = 0; i < 4; i++) {
        float s = 0.25F;
        level().addParticle(ParticleTypes.BUBBLE, position.x - movement.x * 0.25D, position.y - movement.y * 0.25D, position.z - movement.z * 0.25D, movement.x, movement.y, movement.z);
      } 
      inertia = 0.8F;
    } else {
      inertia = getAirDrag();
    } 
    setDeltaMovement(movement.scale((double)inertia));
  }
  
  protected float getAirDrag() {
    return 0.99F;
  }
  
  private void handleFirstTickBubbleColumn() {
    if (this.firstTick)
      for (BlockPos pos : BlockPos.betweenClosed(getBoundingBox())) {
        BlockState state = level().getBlockState(pos);
        if (state.is(Blocks.BUBBLE_COLUMN))
          state.entityInside(level(), pos, this, InsideBlockEffectApplier.NOOP, true); 
      }  
  }
  
  protected double getDefaultGravity() {
    return 0.03D;
  }
}
