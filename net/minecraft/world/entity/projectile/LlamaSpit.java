package net.minecraft.world.entity.projectile;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.equine.Llama;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class LlamaSpit extends Projectile {
  public LlamaSpit(EntityType<? extends LlamaSpit> type, Level level) {
    super((EntityType)type, level);
  }
  
  public LlamaSpit(Level level, Llama owner) {
    this(EntityTypes.LLAMA_SPIT, level);
    setOwner(owner);
    setPos(owner.getX() - (double)(owner.getBbWidth() + 1.0F) * 0.5D * (double)Mth.sin((double)(owner.yBodyRot * 0.017453292F)), owner.getEyeY() - 0.10000000149011612D, owner.getZ() + (double)(owner.getBbWidth() + 1.0F) * 0.5D * (double)Mth.cos((double)(owner.yBodyRot * 0.017453292F)));
  }
  
  protected double getDefaultGravity() {
    return 0.06D;
  }
  
  public void tick() {
    super.tick();
    Vec3 movement = getDeltaMovement();
    HitResult hitResult = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
    hitTargetOrDeflectSelf(hitResult);
    double x = getX() + movement.x;
    double y = getY() + movement.y;
    double z = getZ() + movement.z;
    updateRotation();
    if (level().getBlockStates(getBoundingBox()).noneMatch(BlockBehaviour.BlockStateBase::isAir)) {
      discard();
      return;
    } 
    if (isInWater()) {
      discard();
      return;
    } 
    setDeltaMovement(movement.scale((double)getAirDrag()));
    applyGravity();
    setPos(x, y, z);
  }
  
  protected float getAirDrag() {
    return 0.99F;
  }
  
  protected void onHitEntity(EntityHitResult hitResult) {
    super.onHitEntity(hitResult);
    Entity entity = getOwner();
    if (entity instanceof LivingEntity) {
      LivingEntity livingOwner = (LivingEntity)entity;
      Entity target = hitResult.getEntity();
      DamageSource damageSource = damageSources().spit(this, livingOwner);
      Level level = level();
      if (level instanceof ServerLevel) {
        ServerLevel serverLevel = (ServerLevel)level;
        if (target.hurtServer(serverLevel, damageSource, 1.0F))
          EnchantmentHelper.doPostAttackEffects(serverLevel, target, damageSource); 
      } 
    } 
  }
  
  protected void onHitBlock(BlockHitResult hitResult) {
    super.onHitBlock(hitResult);
    if (!level().isClientSide())
      discard(); 
  }
  
  protected void defineSynchedData(SynchedEntityData.Builder entityData) {}
  
  public void recreateFromPacket(ClientboundAddEntityPacket packet) {
    super.recreateFromPacket(packet);
    Vec3 movement = packet.getMovement();
    for (int i = 0; i < 7; i++) {
      double k = 0.4D + 0.1D * (double)i;
      level().addParticle(ParticleTypes.SPIT, getX(), getY(), getZ(), movement.x * k, movement.y, movement.z * k);
    } 
    setDeltaMovement(movement);
  }
}
