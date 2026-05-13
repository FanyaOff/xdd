package net.minecraft.world.entity.projectile.hurtingprojectile;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class LargeFireball extends Fireball {
  private static final byte DEFAULT_EXPLOSION_POWER = 1;
  
  private int explosionPower = 1;
  
  public LargeFireball(EntityType<? extends LargeFireball> type, Level level) {
    super((EntityType)type, level);
  }
  
  public LargeFireball(Level level, LivingEntity mob, Vec3 direction, int explosionPower) {
    super(EntityTypes.FIREBALL, mob, direction, level);
    this.explosionPower = explosionPower;
  }
  
  protected void onHit(HitResult hitResult) {
    super.onHit(hitResult);
    Level level = level();
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      boolean grief = serverLevel.getGameRules().get(GameRules.MOB_GRIEFING);
      level().explode(this, getX(), getY(), getZ(), (float)this.explosionPower, grief, Level.ExplosionInteraction.MOB);
      discard();
    } 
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
    Entity entity = hitResult.getEntity();
    Entity owner = getOwner();
    DamageSource damageSource = damageSources().fireball(this, owner);
    entity.hurtServer(serverLevel, damageSource, 6.0F);
    EnchantmentHelper.doPostAttackEffects(serverLevel, entity, damageSource);
  }
  
  protected void addAdditionalSaveData(ValueOutput output) {
    super.addAdditionalSaveData(output);
    output.putByte("ExplosionPower", (byte)this.explosionPower);
  }
  
  protected void readAdditionalSaveData(ValueInput input) {
    super.readAdditionalSaveData(input);
    this.explosionPower = input.getByteOr("ExplosionPower", (byte)1);
  }
}
