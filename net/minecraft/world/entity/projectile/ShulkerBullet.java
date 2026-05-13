package net.minecraft.world.entity.projectile;

import com.google.common.base.MoreObjects;
import com.google.common.collect.Lists;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class ShulkerBullet extends Projectile {
  private static final double SPEED = 0.15D;
  
  private EntityReference<Entity> finalTarget;
  
  private Direction currentMoveDirection;
  
  private int flightSteps;
  
  private double targetDeltaX;
  
  private double targetDeltaY;
  
  private double targetDeltaZ;
  
  public ShulkerBullet(EntityType<? extends ShulkerBullet> type, Level level) {
    super((EntityType)type, level);
  }
  
  public ShulkerBullet(Level level, LivingEntity owner, Entity target, Direction.Axis invalidStartAxis) {
    this(EntityTypes.SHULKER_BULLET, level);
    setOwner(owner);
    Vec3 position = owner.getBoundingBox().getCenter();
    snapTo(position.x, position.y, position.z, getYRot(), getXRot());
    this.finalTarget = EntityReference.of(target);
    this.currentMoveDirection = Direction.UP;
    selectNextMoveDirection(invalidStartAxis, target);
  }
  
  public SoundSource getSoundSource() {
    return SoundSource.HOSTILE;
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    if (this.finalTarget != null)
      output.store("Target", UUIDUtil.CODEC, this.finalTarget.getUUID()); 
    output.storeNullable("Dir", Direction.LEGACY_ID_CODEC, this.currentMoveDirection);
    output.putInt("Steps", this.flightSteps);
    output.putDouble("TXD", this.targetDeltaX);
    output.putDouble("TYD", this.targetDeltaY);
    output.putDouble("TZD", this.targetDeltaZ);
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    this.flightSteps = input.getIntOr("Steps", 0);
    this.targetDeltaX = input.getDoubleOr("TXD", 0.0D);
    this.targetDeltaY = input.getDoubleOr("TYD", 0.0D);
    this.targetDeltaZ = input.getDoubleOr("TZD", 0.0D);
    this.currentMoveDirection = input.<Direction>read("Dir", Direction.LEGACY_ID_CODEC).orElse(null);
    this.finalTarget = EntityReference.read(input, "Target");
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {}
  
  private Direction getMoveDirection() {
    return this.currentMoveDirection;
  }
  
  private void setMoveDirection(Direction direction) {
    this.currentMoveDirection = direction;
  }
  
  private void selectNextMoveDirection(Direction.Axis avoidAxis, Entity target) {
    BlockPos targetPos;
    double yOffset = 0.5D;
    if (target == null) {
      targetPos = blockPosition().below();
    } else {
      yOffset = (double)target.getBbHeight() * 0.5D;
      targetPos = BlockPos.containing(target.getX(), target.getY() + yOffset, target.getZ());
    } 
    double targetX = (double)targetPos.getX() + 0.5D;
    double targetY = (double)targetPos.getY() + yOffset;
    double targetZ = (double)targetPos.getZ() + 0.5D;
    Direction selection = null;
    if (!targetPos.closerToCenterThan(position(), 2.0D)) {
      BlockPos current = blockPosition();
      List<Direction> options = Lists.newArrayList();
      if (avoidAxis != Direction.Axis.X)
        if (current.getX() < targetPos.getX() && level().isEmptyBlock(current.east())) {
          options.add(Direction.EAST);
        } else if (current.getX() > targetPos.getX() && level().isEmptyBlock(current.west())) {
          options.add(Direction.WEST);
        }  
      if (avoidAxis != Direction.Axis.Y)
        if (current.getY() < targetPos.getY() && level().isEmptyBlock(current.above())) {
          options.add(Direction.UP);
        } else if (current.getY() > targetPos.getY() && level().isEmptyBlock(current.below())) {
          options.add(Direction.DOWN);
        }  
      if (avoidAxis != Direction.Axis.Z)
        if (current.getZ() < targetPos.getZ() && level().isEmptyBlock(current.south())) {
          options.add(Direction.SOUTH);
        } else if (current.getZ() > targetPos.getZ() && level().isEmptyBlock(current.north())) {
          options.add(Direction.NORTH);
        }  
      selection = Direction.getRandom(this.random);
      if (options.isEmpty()) {
        int attempts = 5;
        while (!level().isEmptyBlock(current.relative(selection)) && attempts > 0) {
          selection = Direction.getRandom(this.random);
          attempts--;
        } 
      } else {
        selection = options.get(this.random.nextInt(options.size()));
      } 
      targetX = getX() + (double)selection.getStepX();
      targetY = getY() + (double)selection.getStepY();
      targetZ = getZ() + (double)selection.getStepZ();
    } 
    setMoveDirection(selection);
    double xa = targetX - getX();
    double ya = targetY - getY();
    double za = targetZ - getZ();
    double distance = Math.sqrt(xa * xa + ya * ya + za * za);
    if (distance == 0.0D) {
      this.targetDeltaX = 0.0D;
      this.targetDeltaY = 0.0D;
      this.targetDeltaZ = 0.0D;
    } else {
      this.targetDeltaX = xa / distance * 0.15D;
      this.targetDeltaY = ya / distance * 0.15D;
      this.targetDeltaZ = za / distance * 0.15D;
    } 
    this.needsSync = true;
    this.flightSteps = 10 + this.random.nextInt(5) * 10;
  }
  
  public void checkDespawn() {
    if (level().getDifficulty() == Difficulty.PEACEFUL)
      discard(); 
  }
  
  protected double getDefaultGravity() {
    return 0.04D;
  }
  
  public void tick() {
    super.tick();
    Entity finalTarget = !level().isClientSide() ? EntityReference.getEntity(this.finalTarget, level()) : null;
    HitResult hitResult = null;
    if (!level().isClientSide()) {
      if (finalTarget == null)
        this.finalTarget = null; 
      if (finalTarget != null && finalTarget.isAlive() && (!(finalTarget instanceof net.minecraft.world.entity.player.Player) || !finalTarget.isSpectator())) {
        this.targetDeltaX = Mth.clamp(this.targetDeltaX * 1.025D, -1.0D, 1.0D);
        this.targetDeltaY = Mth.clamp(this.targetDeltaY * 1.025D, -1.0D, 1.0D);
        this.targetDeltaZ = Mth.clamp(this.targetDeltaZ * 1.025D, -1.0D, 1.0D);
        Vec3 vec3 = getDeltaMovement();
        setDeltaMovement(vec3.add((this.targetDeltaX - vec3.x) * 0.2D, (this.targetDeltaY - vec3.y) * 0.2D, (this.targetDeltaZ - vec3.z) * 0.2D));
      } else {
        applyGravity();
      } 
      hitResult = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
    } 
    Vec3 movement = getDeltaMovement();
    setPos(position().add(movement));
    applyEffectsFromBlocks();
    if (this.portalProcess != null && this.portalProcess.isInsidePortalThisTick())
      handlePortal(); 
    if (hitResult != null && isAlive() && hitResult.getType() != HitResult.Type.MISS)
      hitTargetOrDeflectSelf(hitResult); 
    ProjectileUtil.rotateTowardsMovement(this, 0.5F);
    if (level().isClientSide()) {
      level().addParticle(ParticleTypes.END_ROD, getX() - movement.x, getY() - movement.y + 0.15D, getZ() - movement.z, 0.0D, 0.0D, 0.0D);
    } else if (finalTarget != null) {
      if (this.flightSteps > 0) {
        this.flightSteps--;
        if (this.flightSteps == 0)
          selectNextMoveDirection((this.currentMoveDirection == null) ? null : this.currentMoveDirection.getAxis(), finalTarget); 
      } 
      if (this.currentMoveDirection != null) {
        BlockPos current = blockPosition();
        Direction.Axis axis = this.currentMoveDirection.getAxis();
        if (level().loadedAndEntityCanStandOn(current.relative(this.currentMoveDirection), this)) {
          selectNextMoveDirection(axis, finalTarget);
        } else {
          BlockPos targetPos = finalTarget.blockPosition();
          if ((axis == Direction.Axis.X && current.getX() == targetPos.getX()) || (axis == Direction.Axis.Z && 
            current.getZ() == targetPos.getZ()) || (axis == Direction.Axis.Y && 
            current.getY() == targetPos.getY()))
            selectNextMoveDirection(axis, finalTarget); 
        } 
      } 
    } 
  }
  
  protected boolean isAffectedByBlocks() {
    return !isRemoved();
  }
  
  protected boolean canHitEntity(Entity entity) {
    return (super.canHitEntity(entity) && !entity.noPhysics);
  }
  
  public boolean isOnFire() {
    return false;
  }
  
  public boolean shouldRenderAtSqrDistance(double distance) {
    return (distance < 16384.0D);
  }
  
  public float getLightLevelDependentMagicValue() {
    return 1.0F;
  }
  
  protected void onHitEntity(EntityHitResult hitResult) {
    super.onHitEntity(hitResult);
    Entity target = hitResult.getEntity();
    Entity owner = getOwner();
    LivingEntity livingEntity = (LivingEntity)owner, livingOwner = (owner instanceof LivingEntity) ? livingEntity : null;
    DamageSource damageSource = damageSources().mobProjectile(this, livingOwner);
    boolean wasHurt = target.hurtOrSimulate(damageSource, 4.0F);
    if (wasHurt) {
      Level level = level();
      if (level instanceof ServerLevel) {
        ServerLevel serverLevel = (ServerLevel)level;
        EnchantmentHelper.doPostAttackEffects(serverLevel, target, damageSource);
      } 
      if (target instanceof LivingEntity) {
        LivingEntity livingTarget = (LivingEntity)target;
        livingTarget.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 200), (Entity)MoreObjects.firstNonNull(owner, this));
      } 
    } 
  }
  
  protected void onHitBlock(BlockHitResult hitResult) {
    super.onHitBlock(hitResult);
    ((ServerLevel)level()).sendParticles(ParticleTypes.EXPLOSION, getX(), getY(), getZ(), 2, 0.2D, 0.2D, 0.2D, 0.0D);
    playSound(SoundEvents.SHULKER_BULLET_HIT, 1.0F, 1.0F);
  }
  
  private void destroy() {
    discard();
    level().gameEvent(GameEvent.ENTITY_DAMAGE, position(), GameEvent.Context.of(this));
  }
  
  protected void onHit(HitResult hitResult) {
    super.onHit(hitResult);
    destroy();
  }
  
  public boolean isPickable() {
    return true;
  }
  
  public boolean hurtClient(DamageSource source) {
    return true;
  }
  
  public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
    playSound(SoundEvents.SHULKER_BULLET_HURT, 1.0F, 1.0F);
    level.sendParticles(ParticleTypes.CRIT, getX(), getY(), getZ(), 15, 0.2D, 0.2D, 0.2D, 0.0D);
    destroy();
    return true;
  }
  
  public void recreateFromPacket(ClientboundAddEntityPacket packet) {
    super.recreateFromPacket(packet);
    setDeltaMovement(packet.getMovement());
  }
}
