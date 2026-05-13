package net.minecraft.world.entity.projectile.hurtingprojectile;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public abstract class AbstractHurtingProjectile extends Projectile {
  public static final double INITAL_ACCELERATION_POWER = 0.1D;
  
  public static final double DEFLECTION_SCALE = 0.5D;
  
  public double accelerationPower = 0.1D;
  
  protected AbstractHurtingProjectile(EntityType<? extends AbstractHurtingProjectile> type, Level level) {
    super((EntityType)type, level);
  }
  
  protected AbstractHurtingProjectile(EntityType<? extends AbstractHurtingProjectile> type, double x, double y, double z, Level level) {
    this(type, level);
    setPos(x, y, z);
  }
  
  public AbstractHurtingProjectile(EntityType<? extends AbstractHurtingProjectile> type, double x, double y, double z, Vec3 direction, Level level) {
    this(type, level);
    snapTo(x, y, z, getYRot(), getXRot());
    reapplyPosition();
    assignDirectionalMovement(direction, this.accelerationPower);
  }
  
  public AbstractHurtingProjectile(EntityType<? extends AbstractHurtingProjectile> type, LivingEntity mob, Vec3 direction, Level level) {
    this(type, mob.getX(), mob.getY(), mob.getZ(), direction, level);
    setOwner(mob);
    setRot(mob.getYRot(), mob.getXRot());
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {}
  
  public boolean shouldRenderAtSqrDistance(double distance) {
    double size = getBoundingBox().getSize() * 4.0D;
    if (Double.isNaN(size))
      size = 4.0D; 
    size *= 64.0D;
    return (distance < size * size);
  }
  
  protected ClipContext.Block getClipType() {
    return ClipContext.Block.COLLIDER;
  }
  
  public void tick() {
    Vec3 newPosition;
    Entity owner = getOwner();
    applyInertia();
    if (!level().isClientSide() && ((owner != null && owner.isRemoved()) || !level().hasChunkAt(blockPosition()))) {
      discard();
      return;
    } 
    HitResult hitResult = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity, getClipType());
    if (hitResult.getType() != HitResult.Type.MISS) {
      newPosition = hitResult.getLocation();
    } else {
      newPosition = position().add(getDeltaMovement());
    } 
    ProjectileUtil.rotateTowardsMovement(this, 0.2F);
    setPos(newPosition);
    applyEffectsFromBlocks();
    super.tick();
    if (shouldBurn())
      igniteForSeconds(1.0F); 
    if (hitResult.getType() != HitResult.Type.MISS && isAlive())
      hitTargetOrDeflectSelf(hitResult); 
    createParticleTrail();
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
      inertia = getLiquidInertia();
    } else {
      inertia = getInertia();
    } 
    setDeltaMovement(movement.add(movement.normalize().scale(this.accelerationPower)).scale((double)inertia));
  }
  
  private void createParticleTrail() {
    ParticleOptions trailParticle = getTrailParticle();
    Vec3 position = position();
    if (trailParticle != null)
      level().addParticle(trailParticle, position.x, position.y + 0.5D, position.z, 0.0D, 0.0D, 0.0D); 
  }
  
  public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
    return false;
  }
  
  protected boolean canHitEntity(Entity entity) {
    return (super.canHitEntity(entity) && !entity.noPhysics);
  }
  
  protected boolean shouldBurn() {
    return true;
  }
  
  protected ParticleOptions getTrailParticle() {
    return ParticleTypes.SMOKE;
  }
  
  protected float getInertia() {
    return 0.95F;
  }
  
  protected float getLiquidInertia() {
    return 0.8F;
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    output.putDouble("acceleration_power", this.accelerationPower);
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    this.accelerationPower = input.getDoubleOr("acceleration_power", 0.1D);
  }
  
  public float getLightLevelDependentMagicValue() {
    return 1.0F;
  }
  
  private void assignDirectionalMovement(Vec3 direction, double speed) {
    setDeltaMovement(direction.normalize().scale(speed));
    this.needsSync = true;
  }
  
  protected void onDeflection(boolean byAttack) {
    super.onDeflection(byAttack);
    if (byAttack) {
      this.accelerationPower = 0.1D;
    } else {
      this.accelerationPower *= 0.5D;
    } 
  }
}
