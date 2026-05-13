package net.minecraft.world.entity.projectile.hurtingprojectile.windcharge;

import java.util.Optional;
import java.util.function.Function;
import net.minecraft.core.Vec3i;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.entity.projectile.hurtingprojectile.AbstractHurtingProjectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.SimpleExplosionDamageCalculator;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public abstract class AbstractWindCharge extends AbstractHurtingProjectile implements ItemSupplier {
  public static final ExplosionDamageCalculator EXPLOSION_DAMAGE_CALCULATOR = new SimpleExplosionDamageCalculator(true, false, 

      
      Optional.empty(), 
      BuiltInRegistries.BLOCK.get(BlockTags.BLOCKS_WIND_CHARGE_EXPLOSIONS).map(Function.identity()));
  
  public static final double JUMP_SCALE = 0.25D;
  
  public AbstractWindCharge(EntityType<? extends AbstractWindCharge> type, Level level) {
    super((EntityType)type, level);
    this.accelerationPower = 0.0D;
  }
  
  public AbstractWindCharge(EntityType<? extends AbstractWindCharge> type, Level level, Entity owner, double x, double y, double z) {
    super((EntityType)type, x, y, z, level);
    setOwner(owner);
    this.accelerationPower = 0.0D;
  }
  
  protected AbstractWindCharge(EntityType<? extends AbstractWindCharge> type, double x, double y, double z, Vec3 direction, Level level) {
    super((EntityType)type, x, y, z, direction, level);
    this.accelerationPower = 0.0D;
  }
  
  protected AABB makeBoundingBox(Vec3 position) {
    float width = getType().getDimensions().width() / 2.0F;
    float height = getType().getDimensions().height();
    float offset = 0.15F;
    return new AABB(position.x - (double)width, position.y - 0.15000000596046448D, position.z - (double)width, position.x + (double)width, position.y - 0.15000000596046448D + (double)height, position.z + (double)width);
  }
  
  public boolean canCollideWith(Entity entity) {
    if (entity instanceof AbstractWindCharge)
      return false; 
    return super.canCollideWith(entity);
  }
  
  protected boolean canHitEntity(Entity entity) {
    if (entity instanceof AbstractWindCharge)
      return false; 
    if (entity.is(EntityTypes.END_CRYSTAL))
      return false; 
    return super.canHitEntity(entity);
  }
  
  protected void onHitEntity(EntityHitResult hitResult) {
    ServerLevel serverLevel;
    super.onHitEntity(hitResult);
    Level level = level();
    if (level instanceof ServerLevel) {
      serverLevel = (ServerLevel)level;
    } else {
      return;
    } 
    Entity entity1 = getOwner();
    LivingEntity livingEntity1 = (LivingEntity)entity1, owner = (entity1 instanceof LivingEntity) ? livingEntity1 : null;
    Entity entity = hitResult.getEntity();
    if (owner != null)
      owner.setLastHurtMob(entity); 
    DamageSource source = damageSources().windCharge(this, owner);
    if (entity.hurtServer(serverLevel, source, 1.0F) && 
      entity instanceof LivingEntity) {
      LivingEntity mob = (LivingEntity)entity;
      EnchantmentHelper.doPostAttackEffects(serverLevel, mob, source);
    } 
    explode(position());
  }
  
  public void push(double xa, double ya, double za) {}
  
  protected abstract void explode(Vec3 paramVec3);
  
  protected void onHitBlock(BlockHitResult hitResult) {
    super.onHitBlock(hitResult);
    if (!level().isClientSide()) {
      Vec3i collisionNormal = hitResult.getDirection().getUnitVec3i();
      Vec3 scaledNormal = Vec3.atLowerCornerOf(collisionNormal).multiply(0.25D, 0.25D, 0.25D);
      Vec3 explosionPos = hitResult.getLocation().add(scaledNormal);
      explode(explosionPos);
      discard();
    } 
  }
  
  protected void onHit(HitResult hitResult) {
    super.onHit(hitResult);
    if (!level().isClientSide())
      discard(); 
  }
  
  protected boolean shouldBurn() {
    return false;
  }
  
  public ItemStack getItem() {
    return ItemStack.EMPTY;
  }
  
  protected float getInertia() {
    return 1.0F;
  }
  
  protected float getLiquidInertia() {
    return getInertia();
  }
  
  protected ParticleOptions getTrailParticle() {
    return null;
  }
  
  public void tick() {
    if (!level().isClientSide() && getBlockY() > level().getMaxY() + 30) {
      explode(position());
      discard();
    } else {
      super.tick();
    } 
  }
}
