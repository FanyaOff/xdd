package net.minecraft.world.entity.projectile.hurtingprojectile;

import java.util.List;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.PowerParticleOption;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class DragonFireball extends AbstractHurtingProjectile {
  public static final float SPLASH_RANGE = 4.0F;
  
  public DragonFireball(EntityType<? extends DragonFireball> type, Level level) {
    super((EntityType)type, level);
  }
  
  public DragonFireball(Level level, LivingEntity mob, Vec3 direction) {
    super(EntityTypes.DRAGON_FIREBALL, mob, direction, level);
  }
  
  protected void onHit(HitResult hitResult) {
    super.onHit(hitResult);
    if (hitResult.getType() == HitResult.Type.ENTITY && ownedBy(((EntityHitResult)hitResult).getEntity()))
      return; 
    if (!level().isClientSide()) {
      List<LivingEntity> entitiesOfClass = level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(4.0D, 2.0D, 4.0D));
      AreaEffectCloud cloud = new AreaEffectCloud(level(), getX(), getY(), getZ());
      Entity owner = getOwner();
      if (owner instanceof LivingEntity) {
        LivingEntity livingEntity = (LivingEntity)owner;
        cloud.setOwner(livingEntity);
      } 
      cloud.setCustomParticle(PowerParticleOption.create(ParticleTypes.DRAGON_BREATH, 1.0F));
      cloud.setRadius(3.0F);
      cloud.setDuration(600);
      cloud.setRadiusPerTick((7.0F - cloud.getRadius()) / (float)cloud.getDuration());
      cloud.setPotionDurationScale(0.25F);
      cloud.addEffect(new MobEffectInstance(MobEffects.INSTANT_DAMAGE, 1, 1));
      if (!entitiesOfClass.isEmpty())
        for (LivingEntity entity : entitiesOfClass) {
          double dist = distanceToSqr(entity);
          if (dist < 16.0D) {
            cloud.setPos(entity.getX(), entity.getY(), entity.getZ());
            break;
          } 
        }  
      level().levelEvent(2006, blockPosition(), isSilent() ? -1 : 1);
      level().addFreshEntity(cloud);
      discard();
    } 
  }
  
  protected ParticleOptions getTrailParticle() {
    return PowerParticleOption.create(ParticleTypes.DRAGON_BREATH, 1.0F);
  }
  
  protected boolean shouldBurn() {
    return false;
  }
}
